package com.datadictionary.entity;

import jakarta.persistence.*;

@Entity
@jakarta.persistence.Table(name = "constraints",
        uniqueConstraints = @UniqueConstraint(columnNames = {"table_id", "name"}))
public class ConstraintEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "table_id", nullable = false)
    private Long tableId;

    private String name;

    private String type;

    @Column(columnDefinition = "CLOB")
    private String definition;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getTableId() { return tableId; }
    public void setTableId(Long tableId) { this.tableId = tableId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public String getDefinition() { return definition; }
    public void setDefinition(String definition) { this.definition = definition; }
}
