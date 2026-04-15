package com.datadictionary.introspect;

import java.util.List;

public interface DatabaseIntrospector {

    IntrospectionResult introspect(ConnectionConfig connCfg, List<String> schemaInclude,
                                   List<String> schemaExclude) throws Exception;

    record ConnectionConfig(String engine, String host, int port, String database,
                            String user, String password, String authType) {}
}
