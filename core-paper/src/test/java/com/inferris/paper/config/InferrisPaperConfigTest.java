package com.inferris.paper.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InferrisPaperConfigTest {

    @TempDir
    Path tempDir;

    @Test
    void loadPersistsGeneratedServerNameWhenBlank() throws Exception {
        Path configFile = tempDir.resolve("inferris.properties");
        writeServerName(configFile, "");

        InferrisPaperConfig config = InferrisPaperConfig.load(tempDir);

        assertTrue(config.serverName().matches("paper-[0-9a-f]{8}"));
        assertEquals(config.serverName(), readServerName(configFile));
        assertEquals(config.serverName(), InferrisPaperConfig.load(tempDir).serverName());
    }

    @Test
    void loadPreservesExactConfiguredServerName() throws Exception {
        Path configFile = tempDir.resolve("inferris.properties");
        writeServerName(configFile, "Lobby-Beta");

        InferrisPaperConfig config = InferrisPaperConfig.load(tempDir);

        assertEquals("Lobby-Beta", config.serverName());
        assertEquals("Lobby-Beta", readServerName(configFile));
    }

    private static void writeServerName(Path configFile, String serverName) throws Exception {
        Properties properties = new Properties();
        properties.setProperty("server.name", serverName);
        try (Writer writer = Files.newBufferedWriter(configFile)) {
            properties.store(writer, "test");
        }
    }

    private static String readServerName(Path configFile) throws Exception {
        Properties properties = new Properties();
        try (Reader reader = Files.newBufferedReader(configFile)) {
            properties.load(reader);
        }
        return properties.getProperty("server.name");
    }
}
