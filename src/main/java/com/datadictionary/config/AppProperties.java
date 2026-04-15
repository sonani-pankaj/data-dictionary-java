package com.datadictionary.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "app")
public class AppProperties {

    private String adminPassword;
    private String sessionSecret;
    private String schemaInclude = "";
    private String schemaExclude = "";
    private String spOutputDir = "";

    public String getAdminPassword() { return adminPassword; }
    public void setAdminPassword(String adminPassword) { this.adminPassword = adminPassword; }

    public String getSessionSecret() { return sessionSecret; }
    public void setSessionSecret(String sessionSecret) { this.sessionSecret = sessionSecret; }

    public String getSchemaInclude() { return schemaInclude; }
    public void setSchemaInclude(String schemaInclude) { this.schemaInclude = schemaInclude; }

    public String getSchemaExclude() { return schemaExclude; }
    public void setSchemaExclude(String schemaExclude) { this.schemaExclude = schemaExclude; }

    public String getSpOutputDir() { return spOutputDir; }
    public void setSpOutputDir(String spOutputDir) { this.spOutputDir = spOutputDir; }

    public boolean isSpEnabled() {
        return spOutputDir != null && !spOutputDir.isBlank();
    }

    public java.util.List<String> getSchemaIncludeList() {
        return parseCsv(schemaInclude);
    }

    public java.util.List<String> getSchemaExcludeList() {
        return parseCsv(schemaExclude);
    }

    private java.util.List<String> parseCsv(String csv) {
        if (csv == null || csv.isBlank()) return java.util.List.of();
        return java.util.Arrays.stream(csv.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
    }
}
