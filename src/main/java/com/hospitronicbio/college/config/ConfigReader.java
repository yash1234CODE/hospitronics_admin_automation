package com.hospitronicbio.college.config;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

public final class ConfigReader {

    private static final Properties PROPERTIES = new Properties();

    static {
        try (InputStream is = ConfigReader.class.getClassLoader().getResourceAsStream("config.properties")) {
            if (is == null) {
                throw new IllegalStateException("config.properties not found on classpath");
            }
            PROPERTIES.load(is);
        } catch (IOException e) {
            throw new RuntimeException("Failed to load config.properties", e);
        }
    }

    private ConfigReader() {
    }

    public static String get(String key) {
        String sysProp = System.getProperty(key);
        if (sysProp != null && !sysProp.isBlank()) {
            return sysProp.trim();
        }
        String val = PROPERTIES.getProperty(key);
        return val == null ? "" : val.trim();
    }

    public static boolean getBoolean(String key, boolean defaultVal) {
        String val = get(key);
        if (val.isEmpty()) {
            return defaultVal;
        }
        return Boolean.parseBoolean(val);
    }

    public static int getInt(String key, int defaultVal) {
        String val = get(key);
        if (val.isEmpty()) {
            return defaultVal;
        }
        return Integer.parseInt(val);
    }
}
