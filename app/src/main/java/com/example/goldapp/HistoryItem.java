package com.example.goldapp;

public class HistoryItem {
    private int id;
    private String type;
    private double amount;
    private String unit;
    private double total;
    private String date;

    public HistoryItem(int id, String type, double amount, String unit, double total, String date) {
        this.id = id;
        this.type = type;
        this.amount = amount;
        this.unit = unit;
        this.total = total;
        this.date = date;
    }

    // Getter cho các biến
    public String getType() { return type; }
    public double getAmount() { return amount; }
    public String getUnit() { return unit; }
    public double getTotal() { return total; }
    public String getDate() { return date; }
}
