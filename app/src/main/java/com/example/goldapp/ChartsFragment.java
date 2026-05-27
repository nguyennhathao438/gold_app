package com.example.goldapp;

import android.graphics.Color;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

public class ChartsFragment extends Fragment {
    private LineChart lineChart;
    private Spinner spinnerGoldType, spinnerDays;
    private TextView tvHigh, tvLow, tvSubtitle;
    private final OkHttpClient client = new OkHttpClient();

    @Nullable
    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_charts, container, false);

        lineChart = view.findViewById(R.id.mainLineChart);
        spinnerGoldType = view.findViewById(R.id.spinnerChartGoldType);
        spinnerDays = view.findViewById(R.id.spinnerChartDays);
        tvHigh = view.findViewById(R.id.tvHigh);
        tvLow = view.findViewById(R.id.tvLow);
        tvSubtitle = view.findViewById(R.id.tvChartSubtitle);

        setupChartStyle();

        AdapterView.OnItemSelectedListener listener = new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                refreshData();
            }
            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        };

        spinnerGoldType.setOnItemSelectedListener(listener);
        spinnerDays.setOnItemSelectedListener(listener);

        return view;
    }

    private void refreshData() {
        String type = spinnerGoldType.getSelectedItem().toString();
        String selectedDayText = spinnerDays.getSelectedItem().toString();

        // Chuyển đổi "7 ngày", "3 tháng"... thành con số 7, 90...
        String days = convertTextToDays(selectedDayText);

        tvSubtitle.setText("DỮ LIỆU THỊ TRƯỜNG " + selectedDayText.toUpperCase());
        fetchHistoryData(type, days);
    }

    private String convertTextToDays(String text) {
        switch (text) {
            case "7 ngày": return "7";
            case "15 ngày": return "15";
            case "30 ngày": return "30";
            case "3 tháng": return "90";
            case "1 năm": return "365";
            default: return "7";
        }
    }

    private void fetchHistoryData(String goldType, String days) {
        String apiRef = mapTypeToApiRef(goldType);
        String url = "https://giavang.now/api/prices?type=" + apiRef + "&days=" + days;

        Request request = new Request.Builder().url(url).build();
        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onResponse(Call call, Response response) throws IOException {
                if (response.isSuccessful()) {
                    try {
                        String json = response.body().string();
                        JSONObject jsonObject = new JSONObject(json);
                        JSONArray history = jsonObject.getJSONArray("history");

                        List<Entry> buyEntries = new ArrayList<>();
                        List<Entry> sellEntries = new ArrayList<>();
                        List<Double> allBuyPrices = new ArrayList<>();

                        int count = 0;
                        // Duyệt từ cũ đến mới (để biểu đồ chạy từ trái sang phải)
                        for (int i = history.length() - 1; i >= 0; i--) {
                            JSONObject prices = history.getJSONObject(i).getJSONObject("prices");

                            if (prices.has(apiRef)) {
                                JSONObject goldObj = prices.getJSONObject(apiRef);
                                double buyRaw = goldObj.getDouble("buy");
                                double sellRaw = goldObj.getDouble("sell");

                                // Đơn vị Triệu VND
                                float buy = (float) (buyRaw / 1000000.0);
                                float sell = (float) (sellRaw / 1000000.0);

                                buyEntries.add(new Entry(count, buy));
                                sellEntries.add(new Entry(count, sell));
                                allBuyPrices.add(buyRaw);
                                count++;
                            }
                        }

                        if (getActivity() != null) {
                            getActivity().runOnUiThread(() -> {
                                updateChart(buyEntries, sellEntries, goldType);
                                updateMinMax(allBuyPrices);
                            });
                        }
                    } catch (Exception e) { e.printStackTrace(); }
                }
            }
            @Override public void onFailure(Call call, IOException e) {}
        });
    }

    private void updateMinMax(List<Double> prices) {
        if (prices.isEmpty()) return;
        double max = Collections.max(prices);
        double min = Collections.min(prices);
        tvHigh.setText(String.format("%,.1f", max / 1000000.0));
        tvLow.setText(String.format("%,.1f", min / 1000000.0));
    }

    private String mapTypeToApiRef(String type) {
        switch (type) {
            case "SJC 9999 (Miếng)": return "SJL1L10";
            case "SJC Nhẫn 9999": return "SJ9999";
            case "DOJI Hà Nội": return "DOHNL";
            case "DOJI HCM": return "DOHCML";
            case "PNJ Hà Nội": return "PQHNVM";
            case "Bảo Tín SJC": return "BTSJC";
            case "Bảo Tín 9999": return "BT9999NTT";
            case "VN Gold SJC": return "VNGSJC";
            case "Viettin SJC": return "VIETTINMSJC";
            case "Vàng Thế Giới (XAU/USD)": return "XAUUSD";
            default: return "SJL1L10";
        }
    }

    private void updateChart(List<Entry> buyEntries, List<Entry> sellEntries, String label) {
        LineDataSet buySet = createLineDataSet(buyEntries, "Mua (" + label + ")", "#00FFA3");
        LineDataSet sellSet = createLineDataSet(sellEntries, "Bán (" + label + ")", "#FF5252");
        sellSet.enableDashedLine(10f, 5f, 0f);

        LineData data = new LineData(buySet, sellSet);
        lineChart.setData(data);
        lineChart.animateX(500);
        lineChart.invalidate();
    }

    private LineDataSet createLineDataSet(List<Entry> entries, String label, String colorStr) {
        LineDataSet set = new LineDataSet(entries, label);
        int color = Color.parseColor(colorStr);
        set.setColor(color);
        set.setCircleColor(color);
        set.setLineWidth(2.5f);
        set.setCircleRadius(3f);
        set.setDrawValues(false);
        set.setMode(LineDataSet.Mode.CUBIC_BEZIER);
        set.setDrawFilled(true);
        set.setFillColor(color);
        set.setFillAlpha(30);
        return set;
    }

    private void setupChartStyle() {
        lineChart.getDescription().setEnabled(false);
        lineChart.getAxisRight().setEnabled(false);
        lineChart.getLegend().setTextColor(Color.WHITE);

        XAxis xAxis = lineChart.getXAxis();
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setTextColor(Color.GRAY);
        xAxis.setDrawGridLines(false);

        lineChart.getAxisLeft().setTextColor(Color.GRAY);
        lineChart.getAxisLeft().setGridColor(Color.parseColor("#333333"));
        lineChart.setBackgroundColor(Color.TRANSPARENT);
    }
}