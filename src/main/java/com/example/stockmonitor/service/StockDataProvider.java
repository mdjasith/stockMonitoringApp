package com.example.stockmonitor.service;

public interface StockDataProvider {
    StockQuote fetchQuote(String symbol) throws Exception;
    String getProviderName();
}
