package com.example.stockmonitor.service;

import com.example.stockmonitor.entity.StockMonitor;
import com.example.stockmonitor.repository.StockMonitorRepository;
import com.opencsv.CSVReader;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStreamReader;
import java.text.SimpleDateFormat;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TimeZone;

@Service
public class StockMonitorService {

    @Autowired private StockMonitorRepository repository;
    @Autowired private IndianApiProvider indianApiProvider;
    @Autowired private YahooFinanceProvider yahooFinanceProvider;

    @Scheduled(fixedRate = 60000)
    public void scheduledFetch() { fetchAndUpdateLivePrices(); }

    public void fetchAndUpdateLivePrices() {
        List<StockMonitor> stocks = repository.findAll();
        if (stocks.isEmpty()) return;

        for (StockMonitor stock : stocks) {
            double livePrice = 0.0;
            double prevClose = 0.0;
            String usedSource = "";
            String symbol = stock.getSymbol();

            // 1. Try IndianAPI for Live Price
            try {
                System.out.println("[Primary] Fetching " + symbol + " from IndianAPI...");
                StockQuote quote = indianApiProvider.fetchQuote(symbol);
                livePrice = quote.getLivePrice();
                usedSource = "IndianAPI";
            } catch (Exception e) {
                System.out.println("[Warning] IndianAPI failed: " + e.getMessage());
            }

            // 2. Always get PrevClose from Yahoo Finance for accurate percentage
            try {
                StockQuote yahooQuote = yahooFinanceProvider.fetchQuote(symbol);
                prevClose = yahooQuote.getPreviousClose();
                
                // If IndianAPI failed, use Yahoo's live price too
                if (livePrice == 0.0) {
                    livePrice = yahooQuote.getLivePrice();
                    usedSource = "Yahoo Finance";
                }
            } catch (Exception ex) {
                System.out.println("[Error] Yahoo Finance fallback failed for " + symbol);
                continue; // Skip if we can't get data at all
            }

            // 3. Update the database
            if (livePrice > 0.0 && prevClose > 0.0) {
                stock.setLivePrice(livePrice);
                stock.setPreviousClose(prevClose);
                
                // Calculate exact percentage change
                double percentChange = ((livePrice - prevClose) / prevClose) * 100;
                stock.setPercentChange(percentChange);
                
                stock.setStatus(calculateStatus(stock, livePrice));
                stock.setAction(calculateAction(stock, livePrice));
                stock.setDataSource(usedSource);
                stock.setLastUpdated(LocalDateTime.now());
                repository.save(stock);
                System.out.println("SUCCESS: Updated " + symbol + " via " + usedSource + " (Price: " + livePrice + ", %Chg: " + String.format("%.2f", percentChange) + "%)");
            }

            try { Thread.sleep(1500); } catch (InterruptedException e) {}
        }
    }

    private String calculateStatus(StockMonitor stock, double livePrice) {
        if (livePrice <= stock.getStopLoss()) return "Stop Loss Hit";
        if (stock.getTarget3() != null && livePrice >= stock.getTarget3()) return "Target 3 Hit";
        if (livePrice >= stock.getTarget2()) return "Target 2 Hit";
        if (livePrice >= stock.getTarget1()) return "Target 1 Hit";
        if (livePrice > stock.getEntry()) return "In Profit";
        double diffPercent = Math.abs(livePrice - stock.getEntry()) / stock.getEntry() * 100;
        if (diffPercent <= 1.0) return "Near Entry";
        return "Watch";
    }

    private String calculateAction(StockMonitor stock, double livePrice) {
        if (livePrice <= stock.getStopLoss()) return "SELL";
        if (livePrice >= stock.getTarget1()) return "SELL";
        double diffPercent = Math.abs(livePrice - stock.getEntry()) / stock.getEntry() * 100;
        if (diffPercent <= 1.5) return "BUY";
        return "HOLD";
    }

    public List<String> processCsv(MultipartFile file) throws Exception {
        List<String> duplicates = new ArrayList<>();
        try (CSVReader reader = new CSVReader(new InputStreamReader(file.getInputStream()))) {
            String[] line; boolean isFirstLine = true;
            while ((line = reader.readNext()) != null) {
                if (isFirstLine) { isFirstLine = false; continue; }
                if (line.length < 6) continue;
                String symbol = line[0].trim().toUpperCase();
                if (repository.existsBySymbol(symbol)) { duplicates.add(symbol); continue; }
                StockMonitor stock = new StockMonitor();
                stock.setSymbol(symbol);
                stock.setEntry(Double.parseDouble(line[1]));
                stock.setTarget1(Double.parseDouble(line[2]));
                stock.setTarget2(Double.parseDouble(line[3]));
                if (!line[4].trim().isEmpty()) stock.setTarget3(Double.parseDouble(line[4]));
                stock.setStopLoss(Double.parseDouble(line[5]));
                repository.save(stock);
            }
        }
        return duplicates;
    }

    // UPDATED: Fetch 1-Day Intraday Data (5-minute intervals)
    public Map<String, Object> getChartData(String symbol) {
        Map<String, Object> result = new HashMap<>();
        try {
            String url = "https://query1.finance.yahoo.com/v8/finance/chart/" + symbol + ".NS?range=1d&interval=5m";
            org.springframework.http.HttpHeaders headers = new org.springframework.http.HttpHeaders();
            headers.set("User-Agent", "Mozilla/5.0");
            org.springframework.http.HttpEntity<String> entity = new org.springframework.http.HttpEntity<>(headers);
            org.springframework.http.ResponseEntity<String> response = new org.springframework.web.client.RestTemplate().exchange(url, org.springframework.http.HttpMethod.GET, entity, String.class);
            
            com.fasterxml.jackson.databind.JsonNode root = new com.fasterxml.jackson.databind.ObjectMapper().readTree(response.getBody()).path("chart").path("result").get(0);
            com.fasterxml.jackson.databind.JsonNode timestamps = root.path("timestamp");
            com.fasterxml.jackson.databind.JsonNode closes = root.path("indicators").path("quote").get(0).path("close");

            List<String> dates = new ArrayList<>(); List<Double> prices = new ArrayList<>();
            SimpleDateFormat sdf = new SimpleDateFormat("HH:mm");
            sdf.setTimeZone(TimeZone.getTimeZone("Asia/Kolkata"));

            for (int i = 0; i < timestamps.size(); i++) {
                if (!closes.get(i).isNull()) {
                    dates.add(sdf.format(new Date(timestamps.get(i).asLong() * 1000L)));
                    prices.add(closes.get(i).asDouble());
                }
            }
            result.put("dates", dates); result.put("prices", prices);
        } catch (Exception e) {
            System.err.println("Chart fetch failed: " + e.getMessage());
        }
        return result;
    }
}
