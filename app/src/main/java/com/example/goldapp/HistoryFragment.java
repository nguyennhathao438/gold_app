package com.example.goldapp;

import android.database.Cursor;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;

public class HistoryFragment extends Fragment {
    private RecyclerView rvHistory;
    private DatabaseHelper myDb;
    private TextView tvMaxTotal, tvLastUpdate;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_history, container, false);

        // Ánh xạ View
        rvHistory = view.findViewById(R.id.rvHistory);
        tvMaxTotal = view.findViewById(R.id.tvMaxTotal);
        tvLastUpdate = view.findViewById(R.id.tvLastUpdate);

        myDb = new DatabaseHelper(getContext());

        // Thiết lập LayoutManager cố định cho RecyclerView
        rvHistory.setLayoutManager(new LinearLayoutManager(getContext()));

        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        // Gọi hàm hiển thị mỗi khi Fragment hiện ra trước mắt người dùng
        displayHistory();
    }

    private void displayHistory() {
        ArrayList<HistoryItem> list = new ArrayList<>();
        Cursor res = myDb.getAllHistory();
        double sumTotal = 0;

        // Nếu không có dữ liệu, xóa sạch list và reset UI
        if (res == null || res.getCount() == 0) {
            tvMaxTotal.setText("0đ");
            tvLastUpdate.setText("--/--");
            rvHistory.setAdapter(new HistoryAdapter(new ArrayList<>()));
            return;
        }

        while (res.moveToNext()) {
            HistoryItem item = new HistoryItem(
                    res.getInt(0), // ID
                    res.getString(1), // Type
                    res.getDouble(2), // Amount
                    res.getString(3), // Unit
                    res.getDouble(4), // Total
                    res.getString(5)  // Date
            );
            list.add(item);
            sumTotal += res.getDouble(4);

            // Lấy ngày của mục đầu tiên (mới nhất)
            if (res.isFirst()) {
                tvLastUpdate.setText(res.getString(5));
            }
        }

        // Cập nhật tổng tiền lên Card phía trên
        tvMaxTotal.setText(String.format("%,.0fđ", sumTotal));

        // Cập nhật Adapter với danh sách mới nhất
        HistoryAdapter adapter = new HistoryAdapter(list);
        rvHistory.setAdapter(adapter);
    }
}