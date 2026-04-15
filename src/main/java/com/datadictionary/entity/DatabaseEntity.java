package com.datadictionary.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@jakarta.persistence.Table(name = "databases",
        uniqueConstraints = @UniqueConstraint(columnNames = {"name", "host"}))
public class DatabaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String engine;

    @Column(nullable = false)
    private String host;

    @Column(name = "last_synced")
    private LocalDateTime lastSynced;

    @Column(name = "notes_health", columnDefinition = "CLOB")
    private String notesHealth = "";

    @Column(name = "notes_issues", columnDefinition = "CLOB")
    private String notesIssues = "";

    @Column(name = "notes_improvements", columnDefinition = "CLOB")
    private String notesImprovements = "";

    @Column(name = "notes_maintenance", columnDefinition = "CLOB")
    private String notesMaintenance = "";

    @Column(name = "glossary_version")
    private String glossaryVersion = "";

    @Column(name = "glossary_owner")
    private String glossaryOwner = "";

    @Column(name = "glossary_approval")
    private String glossaryApproval = "";

    @Column(name = "glossary_classification")
    private String glossaryClassification = "";

    @Column(name = "glossary_last_reviewed")
    private String glossaryLastReviewed = "";

    @Column(name = "glossary_terms", columnDefinition = "CLOB")
    private String glossaryTerms = "";

    @Column(name = "glossary_naming", columnDefinition = "CLOB")
    private String glossaryNaming = "";

    @Column(name = "glossary_status_codes", columnDefinition = "CLOB")
    private String glossaryStatusCodes = "";

    @Column(name = "glossary_classification_notes", columnDefinition = "CLOB")
    private String glossaryClassificationNotes = "";

    @Column(name = "glossary_datatype_notes", columnDefinition = "CLOB")
    private String glossaryDatatypeNotes = "";

    @Column(name = "glossary_additional_notes", columnDefinition = "CLOB")
    private String glossaryAdditionalNotes = "";

    // Getters and setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getEngine() { return engine; }
    public void setEngine(String engine) { this.engine = engine; }

    public String getHost() { return host; }
    public void setHost(String host) { this.host = host; }

    public LocalDateTime getLastSynced() { return lastSynced; }
    public void setLastSynced(LocalDateTime lastSynced) { this.lastSynced = lastSynced; }

    public String getNotesHealth() { return notesHealth; }
    public void setNotesHealth(String notesHealth) { this.notesHealth = notesHealth; }

    public String getNotesIssues() { return notesIssues; }
    public void setNotesIssues(String notesIssues) { this.notesIssues = notesIssues; }

    public String getNotesImprovements() { return notesImprovements; }
    public void setNotesImprovements(String notesImprovements) { this.notesImprovements = notesImprovements; }

    public String getNotesMaintenance() { return notesMaintenance; }
    public void setNotesMaintenance(String notesMaintenance) { this.notesMaintenance = notesMaintenance; }

    public String getGlossaryVersion() { return glossaryVersion; }
    public void setGlossaryVersion(String v) { this.glossaryVersion = v; }

    public String getGlossaryOwner() { return glossaryOwner; }
    public void setGlossaryOwner(String v) { this.glossaryOwner = v; }

    public String getGlossaryApproval() { return glossaryApproval; }
    public void setGlossaryApproval(String v) { this.glossaryApproval = v; }

    public String getGlossaryClassification() { return glossaryClassification; }
    public void setGlossaryClassification(String v) { this.glossaryClassification = v; }

    public String getGlossaryLastReviewed() { return glossaryLastReviewed; }
    public void setGlossaryLastReviewed(String v) { this.glossaryLastReviewed = v; }

    public String getGlossaryTerms() { return glossaryTerms; }
    public void setGlossaryTerms(String v) { this.glossaryTerms = v; }

    public String getGlossaryNaming() { return glossaryNaming; }
    public void setGlossaryNaming(String v) { this.glossaryNaming = v; }

    public String getGlossaryStatusCodes() { return glossaryStatusCodes; }
    public void setGlossaryStatusCodes(String v) { this.glossaryStatusCodes = v; }

    public String getGlossaryClassificationNotes() { return glossaryClassificationNotes; }
    public void setGlossaryClassificationNotes(String v) { this.glossaryClassificationNotes = v; }

    public String getGlossaryDatatypeNotes() { return glossaryDatatypeNotes; }
    public void setGlossaryDatatypeNotes(String v) { this.glossaryDatatypeNotes = v; }

    public String getGlossaryAdditionalNotes() { return glossaryAdditionalNotes; }
    public void setGlossaryAdditionalNotes(String v) { this.glossaryAdditionalNotes = v; }
}
