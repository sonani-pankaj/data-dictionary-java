package com.datadictionary.controller;

import java.util.Map;
import java.util.Optional;

import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import com.datadictionary.config.AppProperties;
import com.datadictionary.entity.DatabaseEntity;
import com.datadictionary.repository.ColumnRepository;
import com.datadictionary.repository.DatabaseRepository;
import com.datadictionary.repository.TableRepository;

import jakarta.servlet.http.HttpSession;

@Controller
public class AdminController {

    private final AppProperties appProperties;
    private final DatabaseRepository databaseRepo;
    private final TableRepository tableRepo;
    private final ColumnRepository columnRepo;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public AdminController(AppProperties appProperties, DatabaseRepository databaseRepo,
                           TableRepository tableRepo, ColumnRepository columnRepo) {
        this.appProperties = appProperties;
        this.databaseRepo = databaseRepo;
        this.tableRepo = tableRepo;
        this.columnRepo = columnRepo;
    }

    @GetMapping("/admin/login")
    public String loginPage(Model model) {
        return "login";
    }

    @PostMapping("/admin/login")
    public String login(@RequestParam String password, HttpSession session, Model model) {
        String storedHash = appProperties.getAdminPassword();
        boolean valid;
        if (storedHash != null && storedHash.startsWith("$2")) {
            valid = passwordEncoder.matches(password, storedHash);
        } else {
            valid = password.equals(storedHash);
        }
        if (valid) {
            session.setAttribute("isAdmin", true);
            return "redirect:/";
        }
        model.addAttribute("error", "Invalid password.");
        return "login";
    }

    @GetMapping("/admin/logout")
    public String logout(HttpSession session) {
        session.invalidate();
        return "redirect:/";
    }

    @PutMapping("/admin/api/column/{id}/description")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> updateColumnDescription(
            @PathVariable Long id, @RequestBody Map<String, String> body, HttpSession session) {
        if (!isAdmin(session)) return ResponseEntity.status(403).body(Map.of("error", "Unauthorized"));
        String description = body.getOrDefault("description", "");
        columnRepo.updateDescription(id, description);
        return ResponseEntity.ok(Map.of("ok", true));
    }

    @PutMapping("/admin/api/column/{id}/pci-pii")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> updateColumnPciPii(
            @PathVariable Long id, @RequestBody Map<String, String> body, HttpSession session) {
        if (!isAdmin(session)) return ResponseEntity.status(403).body(Map.of("error", "Unauthorized"));
        String value = body.getOrDefault("value", "");
        columnRepo.updatePciPiiManual(id, value.isEmpty() ? "NONE" : value);
        return ResponseEntity.ok(Map.of("ok", true));
    }

    @PutMapping("/admin/api/table/{id}/description")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> updateTableDescription(
            @PathVariable Long id, @RequestBody Map<String, String> body, HttpSession session) {
        if (!isAdmin(session)) return ResponseEntity.status(403).body(Map.of("error", "Unauthorized"));
        String description = body.getOrDefault("description", "");
        tableRepo.updateDescription(id, description);
        return ResponseEntity.ok(Map.of("ok", true));
    }

    @PutMapping("/admin/api/database/{id}/notes")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> updateDatabaseNotes(
            @PathVariable Long id, @RequestBody Map<String, String> body, HttpSession session) {
        if (!isAdmin(session)) return ResponseEntity.status(403).body(Map.of("error", "Unauthorized"));
        databaseRepo.updateNotes(id,
                body.getOrDefault("notes_health", ""),
                body.getOrDefault("notes_issues", ""),
                body.getOrDefault("notes_improvements", ""),
                body.getOrDefault("notes_maintenance", ""));
        return ResponseEntity.ok(Map.of("ok", true));
    }

    @PutMapping("/admin/api/database/{id}/glossary")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> updateDatabaseGlossary(
            @PathVariable Long id, @RequestBody Map<String, String> body, HttpSession session) {
        if (!isAdmin(session)) return ResponseEntity.status(403).body(Map.of("error", "Unauthorized"));
        Optional<DatabaseEntity> opt = databaseRepo.findById(id);
        if (opt.isEmpty()) return ResponseEntity.notFound().build();
        databaseRepo.updateGlossary(id,
                body.getOrDefault("purpose", ""),
                body.getOrDefault("owners", ""),
                body.getOrDefault("sla", ""),
                body.getOrDefault("retention_policy", ""),
                body.getOrDefault("classification_level", ""),
                body.getOrDefault("custom_terms", ""),
                body.getOrDefault("custom_naming_conventions", ""),
                body.getOrDefault("custom_status_codes", ""),
                body.getOrDefault("integration_notes", ""),
                body.getOrDefault("change_management_notes", ""),
                body.getOrDefault("data_quality_notes", "")
        );
        return ResponseEntity.ok(Map.of("ok", true));
    }

    private boolean isAdmin(HttpSession session) {
        return Boolean.TRUE.equals(session.getAttribute("isAdmin"));
    }
}
