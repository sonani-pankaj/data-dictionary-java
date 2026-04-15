package com.datadictionary.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@jakarta.persistence.Table(name = "columns",
        uniqueConstraints = @UniqueConstraint(columnNames = {"table_id", "name"}))
public class ColumnEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "table_id", nullable = false)
    private Long tableId;

    @Column(nullable = false)
    private String name;

    @Column(name = "data_type")
    private String dataType;

    @Column(name = "max_length")
    private Integer maxLength;

    @Column(name = "is_nullable")
    private Integer isNullable = 1;

    @Column(name = "default_value")
    private String defaultValue;

    @Column(name = "is_primary_key")
    private Integer isPrimaryKey = 0;

    @Column(name = "ordinal_position")
    private Integer ordinalPosition = 0;

    @Column(name = "description_auto", columnDefinition = "CLOB")
    private String descriptionAuto;

    @Column(name = "description_admin", columnDefinition = "CLOB")
    private String descriptionAdmin;

    @Column(name = "pci_pii_auto")
    private String pciPiiAuto;

    @Column(name = "pci_pii_manual")
    private String pciPiiManual;

    @Column(name = "pci_pii_category")
    private String pciPiiCategory;

    @Column(name = "is_deleted")
    private Integer isDeleted = 0;

    @Column(name = "created_at")
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "updated_at")
    private LocalDateTime updatedAt = LocalDateTime.now();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getTableId() { return tableId; }
    public void setTableId(Long tableId) { this.tableId = tableId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getDataType() { return dataType; }
    public void setDataType(String dataType) { this.dataType = dataType; }

    public Integer getMaxLength() { return maxLength; }
    public void setMaxLength(Integer maxLength) { this.maxLength = maxLength; }

    public Integer getIsNullable() { return isNullable; }
    public void setIsNullable(Integer isNullable) { this.isNullable = isNullable; }

    public String getDefaultValue() { return defaultValue; }
    public void setDefaultValue(String defaultValue) { this.defaultValue = defaultValue; }

    public Integer getIsPrimaryKey() { return isPrimaryKey; }
    public void setIsPrimaryKey(Integer isPrimaryKey) { this.isPrimaryKey = isPrimaryKey; }

    public Integer getOrdinalPosition() { return ordinalPosition; }
    public void setOrdinalPosition(Integer ordinalPosition) { this.ordinalPosition = ordinalPosition; }

    public String getDescriptionAuto() { return descriptionAuto; }
    public void setDescriptionAuto(String descriptionAuto) { this.descriptionAuto = descriptionAuto; }

    public String getDescriptionAdmin() { return descriptionAdmin; }
    public void setDescriptionAdmin(String descriptionAdmin) { this.descriptionAdmin = descriptionAdmin; }

    public String getPciPiiAuto() { return pciPiiAuto; }
    public void setPciPiiAuto(String pciPiiAuto) { this.pciPiiAuto = pciPiiAuto; }

    public String getPciPiiManual() { return pciPiiManual; }
    public void setPciPiiManual(String pciPiiManual) { this.pciPiiManual = pciPiiManual; }

    public String getPciPiiCategory() { return pciPiiCategory; }
    public void setPciPiiCategory(String pciPiiCategory) { this.pciPiiCategory = pciPiiCategory; }

    public Integer getIsDeleted() { return isDeleted; }
    public void setIsDeleted(Integer isDeleted) { this.isDeleted = isDeleted; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
