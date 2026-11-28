package com.example.stockmonitor.controller;

import com.example.stockmonitor.entity.StockMonitor;
import com.example.stockmonitor.repository.StockMonitorRepository;
import com.example.stockmonitor.service.StockMonitorService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Map;

@Controller
public class StockController {

    @Autowired
    private StockMonitorRepository repository;

    @Autowired
    private StockMonitorService service;

    @GetMapping("/")
    public String viewHomePage(Model model) {
        model.addAttribute("stocks", repository.findAll());
        return "index"; 
    }

    @GetMapping("/charts")
    public String viewChartsPage(Model model) {
        model.addAttribute("stocks", repository.findAll());
        return "charts";
    }

    @PostMapping("/add-stock")
    public String addStock(@ModelAttribute StockMonitor stock, RedirectAttributes redirectAttributes) {
        stock.setSymbol(stock.getSymbol().toUpperCase());
        if (repository.existsBySymbol(stock.getSymbol())) {
            redirectAttributes.addFlashAttribute("error", "Stock " + stock.getSymbol() + " is already in the dashboard!");
        } else {
            repository.save(stock);
            redirectAttributes.addFlashAttribute("success", "Stock " + stock.getSymbol() + " added successfully!");
        }
        return "redirect:/";
    }

    @PostMapping("/upload-csv")
    public String uploadCsv(@RequestParam("file") MultipartFile file, RedirectAttributes redirectAttributes) {
        try {
            List<String> duplicates = service.processCsv(file);
            if (duplicates.isEmpty()) {
                redirectAttributes.addFlashAttribute("success", "CSV Uploaded successfully!");
            } else {
                redirectAttributes.addFlashAttribute("error", "Uploaded, but skipped duplicates: " + String.join(", ", duplicates));
            }
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Error parsing CSV: " + e.getMessage());
        }
        return "redirect:/";
    }

    @GetMapping("/api/stocks")
    @ResponseBody
    public List<StockMonitor> getStocksJson() { return repository.findAll(); }

    @GetMapping("/api/chart/{symbol}")
    @ResponseBody
    public Map<String, Object> getChartData(@PathVariable String symbol) {
        return service.getChartData(symbol);
    }

    @GetMapping("/api/fetch-now")
    @ResponseBody
    public String forceFetch() {
        service.fetchAndUpdateLivePrices();
        return "Fetch triggered! Check terminal. <a href='/'>Go back</a>";
    }
}
