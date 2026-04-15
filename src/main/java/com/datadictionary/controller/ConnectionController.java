package com.datadictionary.controller;

import java.sql.Connection;
import java.sql.DriverManager;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseBody;

import com.datadictionary.entity.DbConnectionEntity;
import com.datadictionary.repository.DbConnectionRepository;
import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.servlet.http.HttpSession;

@Controller
public class ConnectionController {

    private final DbConnectionRepository connectionRepo;
    private final ObjectMapper objectMapper;

    public ConnectionController(DbConnectionRepository connectionRepo, ObjectMapper objectMapper) {
        this.connectionRepo = connectionRepo;
        this.objectMapper = objectMapper;
    }

    @GetMapping("/admin/connections")
    public String connectionsPage(Model model, HttpSession session) {
        if (!isAdmin(session)) return "redirect:/admin/login";
        List<DbConnectionEntity> connections = connectionRepo.findAllByOrderByNameAsc();
        model.addAttribute("connections", connections);
        try {
            model.addAttribute("connectionsJson", objectMapper.writeValueAsString(connections));
        } catch (Exception e) {
            model.addAttribute("connectionsJson", "[]");
        }
        return "connections";
    }

    @PostMapping("/admin/api/connections")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> addConnection(@RequestBody Map<String, String> body, HttpSession session) {
        if (!isAdmin(session)) return ResponseEntity.status(403).body(Map.of("error", "Unauthorized"));
        DbConnectionEntity conn = new DbConnectionEntity();
        populateConnection(conn, body);
        conn.setIsActive(1);
        connectionRepo.save(conn);
        return ResponseEntity.ok(Map.of("ok", true, "id", conn.getId()));
    }

    @PutMapping("/admin/api/connections/{id}")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> updateConnection(@PathVariable Long id,
            @RequestBody Map<String, String> body, HttpSession session) {
        if (!isAdmin(session)) return ResponseEntity.status(403).body(Map.of("error", "Unauthorized"));
        Optional<DbConnectionEntity> opt = connectionRepo.findById(id);
        if (opt.isEmpty()) return ResponseEntity.notFound().build();
        DbConnectionEntity conn = opt.get();
        if (body.containsKey("isActive") && body.size() == 1) {
            conn.setIsActive(Integer.parseInt(body.get("isActive")));
        } else {
            populateConnection(conn, body);
        }
        connectionRepo.save(conn);
        return ResponseEntity.ok(Map.of("ok", true));
    }

    @PutMapping("/admin/api/connections/{id}/toggle")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> toggleConnection(@PathVariable Long id, HttpSession session) {
        if (!isAdmin(session)) return ResponseEntity.status(403).body(Map.of("error", "Unauthorized"));
        Optional<DbConnectionEntity> opt = connectionRepo.findById(id);
        if (opt.isEmpty()) return ResponseEntity.notFound().build();
        DbConnectionEntity conn = opt.get();
        conn.setIsActive(conn.getIsActive() == 1 ? 0 : 1);
        connectionRepo.save(conn);
        return ResponseEntity.ok(Map.of("ok", true, "isActive", conn.getIsActive()));
    }

    @DeleteMapping("/admin/api/connections/{id}")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> deleteConnection(@PathVariable Long id, HttpSession session) {
        if (!isAdmin(session)) return ResponseEntity.status(403).body(Map.of("error", "Unauthorized"));
        connectionRepo.deleteById(id);
        return ResponseEntity.ok(Map.of("ok", true));
    }

    @PostMapping("/admin/api/connections/test")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> testConnection(@RequestBody Map<String, String> body, HttpSession session) {
        if (!isAdmin(session)) return ResponseEntity.status(403).body(Map.of("error", "Unauthorized"));
        String engine = body.getOrDefault("engine", "");
        String host = body.getOrDefault("host", "");
        int port = Integer.parseInt(body.getOrDefault("port", "0"));
        String database = body.getOrDefault("database", "");
        String username = body.getOrDefault("username", "");
        String password = body.getOrDefault("password", "");
        String authType = body.getOrDefault("auth_type", "sql");

        String url;
        if ("mssql".equals(engine)) {
            if ("windows".equals(authType)) {
                url = String.format("jdbc:sqlserver://%s:%d;databaseName=%s;integratedSecurity=true;authenticationScheme=NTLM;encrypt=true;trustServerCertificate=true",
                        host, port, database);
            } else {
                url = String.format("jdbc:sqlserver://%s:%d;databaseName=%s;encrypt=true;trustServerCertificate=true",
                        host, port, database);
            }
        } else {
            url = String.format("jdbc:postgresql://%s:%d/%s", host, port, database);
        }

        try (Connection conn = "windows".equals(authType)
                ? DriverManager.getConnection(url)
                : DriverManager.getConnection(url, username, password)) {
            return ResponseEntity.ok(Map.of("ok", true, "message", "Connection successful"));
        } catch (Exception e) {
            return ResponseEntity.ok(Map.of("ok", false, "message", e.getMessage()));
        }
    }

    private void populateConnection(DbConnectionEntity conn, Map<String, String> body) {
        conn.setName(body.getOrDefault("name", ""));
        conn.setEngine(body.getOrDefault("engine", ""));
        conn.setHost(body.getOrDefault("host", ""));
        conn.setPort(Integer.parseInt(body.getOrDefault("port", "0")));
        conn.setUsername(body.getOrDefault("username", ""));
        conn.setPassword(body.getOrDefault("password", ""));
        conn.setAuthType(body.getOrDefault("authType", "sql"));
    }

    private boolean isAdmin(HttpSession session) {
        return Boolean.TRUE.equals(session.getAttribute("isAdmin"));
    }
}
