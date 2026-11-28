package com.example.stockmonitor.service;

public class StockQuote {
    private double livePrice;
    private double previousClose;

    public StockQuote(double livePrice, double previousClose) {
        this.livePrice = livePrice;
        this.previousClose = previousClose;
    }
    public double getLivePrice() { return livePrice; }
    public double getPreviousClose() { return previousClose; }
}
