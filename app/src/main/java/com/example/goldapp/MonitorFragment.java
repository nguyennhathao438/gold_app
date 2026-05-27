package com.example.goldapp;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.fragment.app.Fragment;

import org.json.JSONObject;

import java.io.IOException;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

public class MonitorFragment extends Fragment {

    private TextView tvPrice, tvCountdown, tvStatus;
    private Spinner spinnerType;
    private Button btnToggle;

    private final OkHttpClient client = new OkHttpClient();
    private final Handler handler = new Handler();
    private Runnable monitorRunnable;

    private boolean isRunning = false;
    private int secondsLeft = 15;
    private String CHANNEL_ID = "gold_monitor_channel";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_monitor, container, false);

        tvPrice = view.findViewById(R.id.tvMonitorPrice);
        tvCountdown = view.findViewById(R.id.tvCountdown);
        tvStatus = view.findViewById(R.id.tvStatusMonitor);
        spinnerType = view.findViewById(R.id.spinnerMonitorType);
        btnToggle = view.findViewById(R.id.btnToggleMonitor);

        btnToggle.setOnClickListener(v -> {
            if (!isRunning) startMonitor();
            else stopMonitor();
        });

        return view;
    }

    private void startMonitor() {
        isRunning = true;
        btnToggle.setText("DỪNG THEO DÕI");
        btnToggle.setBackgroundColor(Color.parseColor("#FF5252"));
        tvStatus.setText("● ĐANG THEO DÕI BIẾN ĐỘNG");
        tvStatus.setTextColor(Color.parseColor("#00FFA3"));

        monitorRunnable = new Runnable() {
            @Override
            public void run() {
                if (!isRunning) return;

                if (secondsLeft == 15) {
                    fetchLatestPrice(); // Gọi API ngay khi bắt đầu chu kỳ 15s
                }

                tvCountdown.setText("F5 trong: " + secondsLeft + "s");
                secondsLeft--;

                if (secondsLeft < 0) secondsLeft = 15; // Reset

                handler.postDelayed(this, 1000); // Đếm ngược mỗi giây
            }
        };
        handler.post(monitorRunnable);
    }

    private void stopMonitor() {
        isRunning = false;
        handler.removeCallbacks(monitorRunnable);
        btnToggle.setText("BẮT ĐẦU THEO DÕI");
        btnToggle.setBackgroundColor(Color.parseColor("#00FFA3"));
        tvStatus.setText("● HỆ THỐNG ĐANG TẠM DỪNG");
        tvStatus.setTextColor(Color.GRAY);
        tvCountdown.setText("F5 trong: --s");
        secondsLeft = 15;
    }

    private void fetchLatestPrice() {
        String url = "https://giavang.now/api/prices";
        String selectedGold = spinnerType.getSelectedItem().toString();

        Request request = new Request.Builder().url(url).build();
        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onResponse(@NonNull Call call, @NonNull Response response) throws IOException {
                if (response.isSuccessful()) {
                    try {
                        String json = response.body().string();
                        JSONObject prices = new JSONObject(json).getJSONObject("prices");

                        // Demo đơn giản cho loại SJC hoặc Thế giới
                        double price = 0;
                        if (selectedGold.contains("Thế Giới")) {
                            price = prices.getJSONObject("XAUUSD").getDouble("buy") * 1.2057 * 26300;
                        } else {
                            price = prices.getJSONObject("SJL1L10").getDouble("buy");
                        }

                        double finalPrice = price;
                        if (getActivity() != null) {
                            getActivity().runOnUiThread(() -> {
                                tvPrice.setText(String.format("%,.0f VND", finalPrice));
                                pushNotification(selectedGold, finalPrice);
                            });
                        }
                    } catch (Exception e) { e.printStackTrace(); }
                }
            }
            @Override public void onFailure(@NonNull Call call, @NonNull IOException e) {}
        });
    }

    private void pushNotification(String type, double price) {
        NotificationManager nm = (NotificationManager) requireContext().getSystemService(Context.NOTIFICATION_SERVICE);
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(CHANNEL_ID, "Monitor", NotificationManager.IMPORTANCE_DEFAULT);
            nm.createNotificationChannel(channel);
        }

        NotificationCompat.Builder builder = new NotificationCompat.Builder(requireContext(), CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_popup_reminder)
                .setContentTitle("Cập nhật giá: " + type)
                .setContentText("Giá hiện tại: " + String.format("%,.0f", price) + " VND")
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true);

        nm.notify(2, builder.build());
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        stopMonitor(); // Tránh rò rỉ bộ nhớ khi đóng fragment
    }
}