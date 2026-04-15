package com.datadictionary.controller;

import com.datadictionary.repository.DatabaseRepository;
import com.datadictionary.repository.SyncRunRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.*;

@Controller
public class DashboardController {

    private final DatabaseRepository databaseRepo;
    private final SyncRunRepository syncRunRepo;

    public DashboardController(DatabaseRepository databaseRepo, SyncRunRepository syncRunRepo) {
        this.databaseRepo = databaseRepo;
        this.syncRunRepo = syncRunRepo;
    }

    @GetMapping("/")
    public String dashboard(Model model) {
        List<Object[]> rawDbs = databaseRepo.findAllWithStats();
        List<Map<String, Object>> databases = new ArrayList<>();
        for (Object[] r : rawDbs) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", r[0]);
            m.put("name", r[1]);
            m.put("engine", r[2]);
            m.put("host", r[3]);
            m.put("lastSynced", r[4]);
            m.put("schemaCount", r[20]);
            m.put("tableCount", r[21]);
            m.put("columnCount", r[22]);
            databases.add(m);
        }
        model.addAttribute("databases", databases);
        model.addAttribute("recentChanges", syncRunRepo.findTop5ByOrderByStartedAtDesc());
        return "dashboard";
    }
}
