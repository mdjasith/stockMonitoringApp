package com.example.stockmonitor.repository;

import com.example.stockmonitor.entity.StockMonitor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface StockMonitorRepository extends JpaRepository<StockMonitor, Long> {
    boolean existsBySymbol(String symbol);
}
