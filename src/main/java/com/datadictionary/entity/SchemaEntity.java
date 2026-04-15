package com.datadictionary.entity;

import jakarta.persistence.*;

@Entity
@jakarta.persistence.Table(name = "schemas",
        uniqueConstraints = @UniqueConstraint(columnNames = {"database_id", "name"}))
public class SchemaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "database_id", nullable = false)
    private Long databaseId;

    @Column(nullable = false)
    private String name;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getDatabaseId() { return databaseId; }
    public void setDatabaseId(Long databaseId) { this.databaseId = databaseId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
}
