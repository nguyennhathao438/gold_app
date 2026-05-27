package com.example.goldapp;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class GoldAdapter extends RecyclerView.Adapter<GoldAdapter.ViewHolder> {
    private List<GoldModel> goldList;

    public GoldAdapter(List<GoldModel> goldList) {
        this.goldList = goldList;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_gold_card, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        GoldModel item = goldList.get(position);
        holder.tvType.setText(item.getType());
        holder.tvBuy.setText(String.format("%,.0f", item.getBuyPrice()));
        holder.tvSell.setText(String.format("%,.0f", item.getSellPrice()));
        holder.tvChange.setText(item.getChangePercent());
    }

    @Override
    public int getItemCount() { return goldList.size(); }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvType, tvBuy, tvSell,tvChange;
        // Sửa thành:
        public ViewHolder(View view) {
            super(view);
            tvType = view.findViewById(R.id.tvGoldType);
            tvBuy = view.findViewById(R.id.tvBuyPrice);
            tvSell = view.findViewById(R.id.tvSellPrice);
            tvChange =view.findViewById(R.id.tvChangePercent);
        }
    }
}