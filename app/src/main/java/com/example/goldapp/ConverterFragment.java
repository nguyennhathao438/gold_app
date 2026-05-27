package com.example.goldapp;

import android.os.Bundle;
import android.os.Handler;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import org.json.JSONObject;

import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

public class ConverterFragment extends Fragment {

    private EditText etAmount;
    private TextView tvResultVND;
    private Spinner spinnerGoldType, spinnerUnit;
    private Button btnSave;

    private DatabaseHelper myDb;
    private final OkHttpClient client = new OkHttpClient();
    private double usdToVndRate = 0;
    // Map để lưu trữ giá vàng của từng thương hiệu lấy từ API
    private Map<String, Double> goldPriceMap = new HashMap<>();
    @Nullable
    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_converter, container, false);

        // Ánh xạ View
        etAmount = view.findViewById(R.id.etAmount);
        tvResultVND = view.findViewById(R.id.tvResultVND);
        spinnerGoldType = view.findViewById(R.id.spinnerGoldType);
        spinnerUnit = view.findViewById(R.id.spinnerUnit);
        btnSave = view.findViewById(R.id.btnSave);

        myDb = new DatabaseHelper(getContext());

        // 1. Lấy dữ liệu giá vàng thực tế
        fetchExchangeRate();
        //fetchExchangeRate();

        // 2. Thiết lập lắng nghe sự kiện
        setupListeners();

        // 3. Nút Lưu
        btnSave.setOnClickListener(v -> saveDataToDb());

        return view;
    }

    private void fetchRealGoldPrices() {
        String url = "https://giavang.now/api/prices";
        Request request = new Request.Builder().url(url).build();
        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onResponse(Call call, Response response) throws IOException {
                if (response.isSuccessful()) {
                    try {
                        String json = response.body().string();
                        JSONObject pricesObj = new JSONObject(json).getJSONObject("prices");

                        // 11 loại vàng Việt Nam (đơn vị Lượng)
                        goldPriceMap.put("SJC 9999 (Miếng)", pricesObj.getJSONObject("SJL1L10").getDouble("buy"));
                        goldPriceMap.put("SJC Nhẫn 9999", pricesObj.getJSONObject("SJ9999").getDouble("buy"));
                        goldPriceMap.put("DOJI Hà Nội", pricesObj.getJSONObject("DOHNL").getDouble("buy"));
                        goldPriceMap.put("DOJI HCM", pricesObj.getJSONObject("DOHCML").getDouble("buy"));
                        goldPriceMap.put("DOJI Trang sức", pricesObj.getJSONObject("DOJINHTV").getDouble("buy"));
                        goldPriceMap.put("PNJ Hà Nội", pricesObj.getJSONObject("PQHNVM").getDouble("buy"));
                        goldPriceMap.put("PNJ 24K", pricesObj.getJSONObject("PQHN24NTT").getDouble("buy"));
                        goldPriceMap.put("Bảo Tín SJC", pricesObj.getJSONObject("BTSJC").getDouble("buy"));
                        goldPriceMap.put("Bảo Tín 9999", pricesObj.getJSONObject("BT9999NTT").getDouble("buy"));
                        goldPriceMap.put("VN Gold SJC", pricesObj.getJSONObject("VNGSJC").getDouble("buy"));
                        goldPriceMap.put("Viettin SJC", pricesObj.getJSONObject("VIETTINMSJC").getDouble("buy"));

                        // 12. Vàng Thế Giới (XAUUSD): Quy đổi từ Ounce/USD sang Lượng/VND
                        double priceOunceUSD = pricesObj.getJSONObject("XAUUSD").getDouble("buy");

                        // CÔNG THỨC: (Giá Ounce * 1.2057) * Tỷ giá USD/VND
                        double worldGoldVNDPerLuong = (priceOunceUSD * 1.2057) * usdToVndRate;

                        goldPriceMap.put("Vàng Thế Giới (XAU/USD)", worldGoldVNDPerLuong);

                        if (getActivity() != null) {
                            getActivity().runOnUiThread(() -> calculateValue());
                        }
                    } catch (Exception e) { e.printStackTrace(); }
                }
            }
            @Override public void onFailure(Call call, IOException e) {}
        });
    }
    private void fetchExchangeRate() {
        String url = "https://v6.exchangerate-api.com/v6/db1ed05011884cbf8d53e873/latest/USD";
        Request request = new Request.Builder().url(url).build();
        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onResponse(Call call, Response response) throws IOException {
                if (response.isSuccessful()) {
                    try {
                        String json = response.body().string();
                        JSONObject jsonObject = new JSONObject(json);
                        usdToVndRate = jsonObject.getJSONObject("conversion_rates").getDouble("VND");
                        Log.d("EXCHANGE_RATE", "Tỷ giá USD/VND: " + usdToVndRate);
                        // Sau khi có tỷ giá, cập nhật lại giá vàng thế giới trong Map
                        fetchRealGoldPrices();
                    } catch (Exception e) { e.printStackTrace(); }
                }
            }
            @Override
            public void onFailure(Call call, IOException e) {
                Log.e("EXCHANGE_RATE_ERROR", e.getMessage());
            }
        });
    }

    private void calculateValue() {
        String input = etAmount.getText().toString();
        if (input.isEmpty() || goldPriceMap.isEmpty()) {
            tvResultVND.setText("0 VND");
            return;
        }

        try {
            double amount = Double.parseDouble(input);
            String selectedName = spinnerGoldType.getSelectedItem().toString();
            String unit = spinnerUnit.getSelectedItem().toString();

            double priceBase = goldPriceMap.getOrDefault(selectedName, 0.0);
            double totalValueVND = 0;

            if (selectedName.equals("Vàng Thế Giới (XAU/USD)")) {
                // NẾU CHỌN VÀNG THẾ GIỚI: Đơn vị gốc là Ounce
                if (unit.equals("Ounce")) totalValueVND = amount * (priceBase / 1.2057);
                else if (unit.contains("Lượng") || unit.contains("Cây")) totalValueVND = amount * priceBase;
                else if (unit.equals("Gram")) totalValueVND = amount * (priceBase / 31.1035);
                else if (unit.equals("Chỉ")) totalValueVND = amount * (priceBase * 0.12057);
            } else {
                // NẾU CHỌN CÁC LOẠI VÀNG VN: Đơn vị gốc là Lượng (Cây)
                double factor = 1.0;
                if (unit.equals("Chỉ")) factor = 0.1;
                else if (unit.equals("Gram")) factor = 1.0 / 37.5;
                else if (unit.equals("Ounce")) factor = 0.829;

                totalValueVND = amount * factor * priceBase;
            }

            tvResultVND.setText(String.format("%,.0f VND", totalValueVND));
        } catch (Exception e) { }
    }

    private void setupListeners() {
        etAmount.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                calculateValue();
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        AdapterView.OnItemSelectedListener itemSelectedListener = new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                calculateValue();
            }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        };

        spinnerGoldType.setOnItemSelectedListener(itemSelectedListener);
        spinnerUnit.setOnItemSelectedListener(itemSelectedListener);
    }

    private void saveDataToDb() {
        String amountStr = etAmount.getText().toString();
        if (amountStr.isEmpty() || goldPriceMap.isEmpty()) {
            Toast.makeText(getContext(), "Vui lòng nhập số liệu!", Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            String type = spinnerGoldType.getSelectedItem().toString();
            double amount = Double.parseDouble(amountStr);
            String unit = spinnerUnit.getSelectedItem().toString();

            String resultStr = tvResultVND.getText().toString()
                    .replace(" VND", "")
                    .replace(",", "");
            double total = Double.parseDouble(resultStr);

            String currentTime = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(new Date());

            // Lưu vào DB với đầy đủ TYPE
            boolean isInserted = myDb.insertData(type, amount, unit, total, currentTime);
            if (isInserted) {
                Toast.makeText(getContext(), "Đã lưu lịch sử!", Toast.LENGTH_SHORT).show();
            }
        } catch (Exception e) {
            Toast.makeText(getContext(), "Lỗi khi lưu dữ liệu!", Toast.LENGTH_SHORT).show();
        }
    }
}