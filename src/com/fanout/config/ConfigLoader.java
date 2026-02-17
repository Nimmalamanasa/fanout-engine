package com.fanout.config;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.File;
import java.io.IOException;

/**
 * Loads application configuration from JSON file.
 */
public class ConfigLoader {
    
    public static AppConfig load(String path) throws IOException {
        ObjectMapper mapper = new ObjectMapper();
        return mapper.readValue(new File(path), AppConfig.class);
    }
}
