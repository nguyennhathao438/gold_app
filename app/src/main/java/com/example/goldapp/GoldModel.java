package com.example.goldapp;

import com.google.gson.annotations.SerializedName;

public class GoldModel {

    @SerializedName("type") // Tên trường trong JSON trả về từ API
    private String type;

    @SerializedName("buy")
    private double buyPrice;

    @SerializedName("sell")
    private double sellPrice;

    @SerializedName("change")
    private String changePercent; // Ví dụ: "+0.8%" hoặc "-0.3%"

    // Constructor không đối số (Bắt buộc để GSON hoạt động)
    public GoldModel() {
    }

    // Constructor đầy đủ đối số (Dùng để tạo dữ liệu mẫu/Mock data)
    public GoldModel(String type, double buyPrice, double sellPrice, String changePercent) {
        this.type = type;
        this.buyPrice = buyPrice;
        this.sellPrice = sellPrice;
        this.changePercent = changePercent;
    }

    // --- Getter và Setter ---

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public double getBuyPrice() {
        return buyPrice;
    }

    public void setBuyPrice(double buyPrice) {
        this.buyPrice = buyPrice;
    }

    public double getSellPrice() {
        return sellPrice;
    }

    public void setSellPrice(double sellPrice) {
        this.sellPrice = sellPrice;
    }

    public String getChangePercent() {
        return changePercent;
    }

    public void setChangePercent(String changePercent) {
        this.changePercent = changePercent;
    }

    /**
     * Hàm tiện ích để định dạng giá tiền đẹp mắt (Ví dụ: 80,500,000)
     */
    public String getFormattedBuyPrice() {
        return String.format("%,.0f", buyPrice);
    }

    public String getFormattedSellPrice() {
        return String.format("%,.0f", sellPrice);
    }
}
