package com.datadictionary.entity;

import jakarta.persistence.*;

@Entity
@jakarta.persistence.Table(name = "indexes",
        uniqueConstraints = @UniqueConstraint(columnNames = {"table_id", "name"}))
public class IndexEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "table_id", nullable = false)
    private Long tableId;

    private String name;

    @Column(name = "columns_json", columnDefinition = "CLOB")
    private String columnsJson;

    @Column(name = "is_unique")
    private Integer isUnique = 0;

    @Column(name = "is_clustered")
    private Integer isClustered = 0;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getTableId() { return tableId; }
    public void setTableId(Long tableId) { this.tableId = tableId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getColumnsJson() { return columnsJson; }
    public void setColumnsJson(String columnsJson) { this.columnsJson = columnsJson; }

    public Integer getIsUnique() { return isUnique; }
    public void setIsUnique(Integer isUnique) { this.isUnique = isUnique; }

    public Integer getIsClustered() { return isClustered; }
    public void setIsClustered(Integer isClustered) { this.isClustered = isClustered; }
}
