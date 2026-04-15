package com.datadictionary;

import com.datadictionary.service.SyncService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ApplicationContext;

@SpringBootApplication
public class DataDictionaryApplication implements CommandLineRunner {

    private final ApplicationContext context;
    private final SyncService syncService;

    public DataDictionaryApplication(ApplicationContext context, SyncService syncService) {
        this.context = context;
        this.syncService = syncService;
    }

    public static void main(String[] args) {
        // If --sync flag is present, disable web server
        for (String arg : args) {
            if (arg.equals("--sync") || arg.startsWith("--sync=")) {
                System.setProperty("spring.main.web-application-type", "none");
                break;
            }
        }
        SpringApplication.run(DataDictionaryApplication.class, args);
    }

    @Override
    public void run(String... args) throws Exception {
        boolean syncMode = false;
        String targetDb = null;

        for (String arg : args) {
            if (arg.equals("--sync")) {
                syncMode = true;
            } else if (arg.startsWith("--sync=")) {
                syncMode = true;
                targetDb = arg.substring("--sync=".length());
            }
        }

        if (syncMode) {
            try {
                syncService.syncAll(targetDb);
            } finally {
                SpringApplication.exit(context);
            }
        }
    }
}
