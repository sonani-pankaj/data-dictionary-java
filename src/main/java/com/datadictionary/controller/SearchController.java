package com.datadictionary.controller;

import java.util.List;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.datadictionary.service.SearchService;
import com.datadictionary.service.SearchService.SearchResult;

@Controller
public class SearchController {

    private final SearchService searchService;

    public SearchController(SearchService searchService) {
        this.searchService = searchService;
    }

    @GetMapping("/search")
    public String search(@RequestParam(defaultValue = "") String q,
                         @RequestParam(defaultValue = "1") int page, Model model) {
        int limit = 50;
        page = Math.max(1, page);
        String query = q.trim();

        long total = 0;
        List<SearchResult> results = List.of();
        int totalPages = 0;

        if (!query.isEmpty()) {
            total = searchService.count(query);
            results = searchService.search(query, limit, (page - 1) * limit);
            totalPages = (int) Math.ceil((double) total / limit);
        }

        model.addAttribute("q", q);
        model.addAttribute("results", results);
        model.addAttribute("page", page);
        model.addAttribute("totalPages", totalPages);
        model.addAttribute("total", total);
        return "search";
    }
}
