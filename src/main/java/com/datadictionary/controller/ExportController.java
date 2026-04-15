package com.datadictionary.controller;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import com.datadictionary.entity.DatabaseEntity;
import com.datadictionary.entity.TableEntity;
import com.datadictionary.repository.DatabaseRepository;
import com.datadictionary.repository.SchemaRepository;
import com.datadictionary.repository.TableRepository;
import com.datadictionary.service.ExportService;

@Controller
public class ExportController {

    private final ExportService exportService;
    private final DatabaseRepository databaseRepo;
    private final TableRepository tableRepo;
    private final SchemaRepository schemaRepo;

    public ExportController(ExportService exportService, DatabaseRepository databaseRepo,
                            TableRepository tableRepo, SchemaRepository schemaRepo) {
        this.exportService = exportService;
        this.databaseRepo = databaseRepo;
        this.tableRepo = tableRepo;
        this.schemaRepo = schemaRepo;
    }

    @GetMapping("/export/md/{dbId}")
    public ResponseEntity<byte[]> exportDatabase(@PathVariable Long dbId) {
        DatabaseEntity db = databaseRepo.findById(dbId).orElse(null);
        if (db == null) return ResponseEntity.notFound().build();
        String markdown = exportService.generateFullMarkdown(db);
        String filename = db.getName().replaceAll("[^a-zA-Z0-9_-]", "_") + "_data_dictionary.md";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.TEXT_MARKDOWN)
                .body(markdown.getBytes());
    }

    @GetMapping("/export/md/table/{tableId}")
    public ResponseEntity<byte[]> exportTable(@PathVariable Long tableId) {
        TableEntity table = tableRepo.findById(tableId).orElse(null);
        if (table == null) return ResponseEntity.notFound().build();
        String markdown = exportService.generateTableMarkdown(table);
        String filename = table.getName().replaceAll("[^a-zA-Z0-9_-]", "_") + "_table.md";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.TEXT_MARKDOWN)
                .body(markdown.getBytes());
    }
}
