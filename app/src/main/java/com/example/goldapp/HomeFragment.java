package com.example.goldapp;

import android.graphics.Color;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;

import org.json.JSONArray;
import org.json.JSONObject;
import org.jspecify.annotations.NonNull;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

public class HomeFragment extends Fragment {

    private LineChart lineChart;
    private RecyclerView rvGoldPrices;
    private GoldAdapter adapter;
    private TextView currentPrices;
    private final OkHttpClient client = new OkHttpClient();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_home, container, false);

        lineChart = view.findViewById(R.id.lineChart);
        rvGoldPrices = view.findViewById(R.id.rvGoldPrices);
        currentPrices = view.findViewById(R.id.tvMainPrice);
        // DÒNG QUAN TRỌNG ĐANG THIẾU ĐÂY:
        rvGoldPrices.setLayoutManager(new LinearLayoutManager(getContext()));

        // 1. Lấy giá hiện tại (VND) từ MetalpriceAPI
        fetchCurrentPriceFromMetal();

        // 2. Lấy biểu đồ lịch sử (USD) từ Giavang.now
        fetchChartHistory();
        // 3. Đổ danh sách giá vàng các hãng (VND)
        fetchDashboardData();

        return view;
    }

    // HÀM 1: Lấy giá Real-time từ MetalPriceAPI (Hiện số VND)
    private void fetchCurrentPriceFromMetal() {
        String apiKey = "bdd30eab660b260c5ce60366a79c531a";
        String url = "https://api.metalpriceapi.com/v1/latest?api_key=" + apiKey + "&base=VND&currencies=XAU";

        Request request = new Request.Builder().url(url).build();
        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                Log.e("METAL_API_ERROR", e.getMessage());
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                if (response.isSuccessful()) {
                    try {
                        String json = response.body().string();
                        JSONObject rates = new JSONObject(json).getJSONObject("rates");
                        double xauRate = rates.getDouble("XAU");

                        // Tính giá 1 Lượng VND
                        double finalPriceVND = (1 / xauRate) * 1.2057;

                        if (getActivity() != null) {
                            getActivity().runOnUiThread(() -> {
                                currentPrices.setText(String.format("%,.0f đ", finalPriceVND));
                            });
                        }
                    } catch (Exception e) { e.printStackTrace(); }
                }
            }
        });
    }

    // HÀM 2: Lấy lịch sử 7 ngày từ giavang.now (Vẽ biểu đồ USD)
    private void fetchChartHistory() {
        String url = "https://giavang.now/api/prices?type=XAUUSD&days=7";

        Request request = new Request.Builder().url(url).build();
        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                Log.e("CHART_API_ERROR", e.getMessage());
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                if (response.isSuccessful()) {
                    try {
                        String json = response.body().string();
                        JSONArray history = new JSONObject(json).getJSONArray("history");
                        List<Entry> chartEntries = new ArrayList<>();

                        // Duyệt ngược để biểu đồ chạy từ trái (cũ) sang phải (mới)
                        int xIndex = 0;
                        for (int i = history.length() - 1; i >= 0; i--) {
                            double usdPrice = history.getJSONObject(i)
                                    .getJSONObject("prices")
                                    .getJSONObject("XAUUSD")
                                    .getDouble("buy");
                            chartEntries.add(new Entry(xIndex++, (float) usdPrice));
                        }

                        if (getActivity() != null) {
                            getActivity().runOnUiThread(() -> updateChart(chartEntries));
                        }
                    } catch (Exception e) { e.printStackTrace(); }
                }
            }
        });
    }

    private void updateChart(List<Entry> entries) {
        LineDataSet dataSet = new LineDataSet(entries, "Giá vàng Thế giới (USD)");

        // Custom Style
        dataSet.setColor(Color.parseColor("#FFD700"));
        dataSet.setLineWidth(3f);
        dataSet.setCircleColor(Color.parseColor("#FFD700"));
        dataSet.setDrawValues(false);
        dataSet.setMode(LineDataSet.Mode.CUBIC_BEZIER);
        dataSet.setDrawFilled(true);
        dataSet.setFillColor(Color.parseColor("#FFD700"));
        dataSet.setFillAlpha(30);

        lineChart.setData(new LineData(dataSet));
        lineChart.getDescription().setEnabled(false);
        lineChart.getAxisRight().setEnabled(false);
        lineChart.getXAxis().setDrawGridLines(false);
        lineChart.getAxisLeft().setTextColor(Color.WHITE);
        lineChart.getXAxis().setTextColor(Color.WHITE);
        lineChart.animateX(800);
        lineChart.invalidate();
    }
    private void fetchDashboardData() {
        String url = "https://giavang.now/api/prices";

        Request request = new Request.Builder().url(url).build();
        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                Log.e("DASHBOARD_API_ERROR", e.getMessage());
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                if (response.isSuccessful()) {
                    try {
                        String json = response.body().string();
                        JSONObject jsonObject = new JSONObject(json);
                        JSONObject pricesObj = jsonObject.getJSONObject("prices");

                        List<GoldModel> newList = new ArrayList<>();

                        // Duyệt qua tất cả các key trong object "prices"
                        java.util.Iterator<String> keys = pricesObj.keys();
                        while (keys.hasNext()) {

                            String key = keys.next();
                            JSONObject item = pricesObj.getJSONObject(key);

                            String name = item.getString("name");
                            Log.d("API_CHECK", "Đã lấy được: " + name);
                            long buy = item.getLong("buy");
                            long sell = item.getLong("sell");
                            double change = item.getDouble("change_buy");

                            // Định dạng phần trăm thay đổi (ví dụ: +0.5 hoặc -0.2)
                            String changeStr = (change >= 0 ? "+" : "") + change;

                            // Thêm vào danh sách model (Đảm bảo GoldModel của bạn có constructor tương ứng)
                            newList.add(new GoldModel(name, buy, sell, changeStr));
                        }

                        // Cập nhật giao diện
                        if (getActivity() != null) {
                            getActivity().runOnUiThread(() -> {
                                adapter = new GoldAdapter(newList);
                                rvGoldPrices.setAdapter(adapter);
                            });
                        }

                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                }
            }
        });
    }
}