package com.datadictionary.config;

import java.util.ArrayList;
import java.util.List;

import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

/**
 * Parses numbered DB_ENGINE_N / DB_HOST_N / ... environment variables
 * into connection descriptors, mirroring the Node.js config/index.js logic.
 */
@Component
public class DatabaseConnectionConfig {

    private final List<DbConnectionDescriptor> databases;

    public DatabaseConnectionConfig(Environment env) {
        this.databases = parseDatabases(env);
    }

    public List<DbConnectionDescriptor> getDatabases() {
        return databases;
    }

    private List<DbConnectionDescriptor> parseDatabases(Environment env) {
        List<DbConnectionDescriptor> dbs = new ArrayList<>();
        for (int i = 1; ; i++) {
            String engine = env.getProperty("DB_ENGINE_" + i);
            if (engine == null || engine.isBlank()) break;

            String authType = env.getProperty("DB_AUTH_" + i, "sql").toLowerCase();
            boolean isWinAuth = "mssql".equals(engine) && "windows".equals(authType);

            String host = env.getProperty("DB_HOST_" + i, "localhost");
            int port = Integer.parseInt(env.getProperty("DB_PORT_" + i,
                    "mssql".equals(engine) ? "1433" : "5432"));
            String database = env.getProperty("DB_NAME_" + i, "");
            String user = isWinAuth ? "" : env.getProperty("DB_USER_" + i, "");
            String password = isWinAuth ? "" : env.getProperty("DB_PASS_" + i, "");

            dbs.add(new DbConnectionDescriptor(engine, host, port, database, user, password,
                    isWinAuth ? "windows" : "sql"));
        }
        return dbs;
    }

    public record DbConnectionDescriptor(
            String engine,
            String host,
            int port,
            String database,
            String user,
            String password,
            String authType
    ) {}
}
