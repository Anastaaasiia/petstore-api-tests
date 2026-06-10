package com.veeam.petstore.config;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

public class EnvConfig {

    private static EnvConfig instance;
    private final Properties props;

    private EnvConfig() {
        String env = System.getProperty("env", "dev");
        String fileName = "config-" + env + ".properties";
        props = new Properties();
        try (InputStream is = getClass().getClassLoader().getResourceAsStream(fileName)) {
            if (is == null) {
                throw new RuntimeException("Config file not found on classpath: " + fileName);
            }
            props.load(is);
        } catch (IOException e) {
            throw new RuntimeException("Failed to load config: " + fileName, e);
        }
    }

    public static synchronized EnvConfig getInstance() {
        if (instance == null) {
            instance = new EnvConfig();
        }
        return instance;
    }

    public String getBaseUrl() {
        String envVar = System.getenv("BASE_URL");
        return envVar != null ? envVar : props.getProperty("base.url");
    }

    public String getApiKey() {
        String envVar = System.getenv("API_KEY");
        return envVar != null ? envVar : props.getProperty("api.key");
    }
}
