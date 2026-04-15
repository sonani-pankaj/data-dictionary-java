package com.datadictionary.entity;

import jakarta.persistence.*;

@Entity
@jakarta.persistence.Table(name = "foreign_keys",
        uniqueConstraints = @UniqueConstraint(columnNames = {"table_id", "column_id", "ref_table_id", "ref_column_id"}))
public class ForeignKeyEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "table_id", nullable = false)
    private Long tableId;

    @Column(name = "column_id")
    private Long columnId;

    @Column(name = "ref_table_id")
    private Long refTableId;

    @Column(name = "ref_column_id")
    private Long refColumnId;

    @Column(name = "constraint_name")
    private String constraintName;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getTableId() { return tableId; }
    public void setTableId(Long tableId) { this.tableId = tableId; }

    public Long getColumnId() { return columnId; }
    public void setColumnId(Long columnId) { this.columnId = columnId; }

    public Long getRefTableId() { return refTableId; }
    public void setRefTableId(Long refTableId) { this.refTableId = refTableId; }

    public Long getRefColumnId() { return refColumnId; }
    public void setRefColumnId(Long refColumnId) { this.refColumnId = refColumnId; }

    public String getConstraintName() { return constraintName; }
    public void setConstraintName(String constraintName) { this.constraintName = constraintName; }
}
