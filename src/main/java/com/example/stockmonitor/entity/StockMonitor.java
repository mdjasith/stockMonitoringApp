package com.example.stockmonitor.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "stock_monitor")
public class StockMonitor {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String symbol;

    private Double entry;
    private Double target1;
    private Double target2;
    private Double target3;
    private Double stopLoss;

    private Double livePrice;
    private Double previousClose;
    private Double percentChange;
    private String status;
    private String action;
    private String dataSource; // Tracks which API provided the data
    private LocalDateTime lastUpdated;

    public StockMonitor() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getSymbol() { return symbol; }
    public void setSymbol(String symbol) { this.symbol = symbol; }
    public Double getEntry() { return entry; }
    public void setEntry(Double entry) { this.entry = entry; }
    public Double getTarget1() { return target1; }
    public void setTarget1(Double target1) { this.target1 = target1; }
    public Double getTarget2() { return target2; }
    public void setTarget2(Double target2) { this.target2 = target2; }
    public Double getTarget3() { return target3; }
    public void setTarget3(Double target3) { this.target3 = target3; }
    public Double getStopLoss() { return stopLoss; }
    public void setStopLoss(Double stopLoss) { this.stopLoss = stopLoss; }
    public Double getLivePrice() { return livePrice; }
    public void setLivePrice(Double livePrice) { this.livePrice = livePrice; }
    public Double getPreviousClose() { return previousClose; }
    public void setPreviousClose(Double previousClose) { this.previousClose = previousClose; }
    public Double getPercentChange() { return percentChange; }
    public void setPercentChange(Double percentChange) { this.percentChange = percentChange; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getAction() { return action; }
    public void setAction(String action) { this.action = action; }
    public String getDataSource() { return dataSource; }
    public void setDataSource(String dataSource) { this.dataSource = dataSource; }
    public LocalDateTime getLastUpdated() { return lastUpdated; }
    public void setLastUpdated(LocalDateTime lastUpdated) { this.lastUpdated = lastUpdated; }
}
