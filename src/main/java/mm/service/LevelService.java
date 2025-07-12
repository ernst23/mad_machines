package mm.service;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.PropertyAccessor;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import mm.model.Level;

import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * LevelService mit Dev-Mode–Speicherung in exploded classpath
 * und Fallback in src/main/resources/level.
 */
public class LevelService {

    /**
     * Fallback-Pfad, wenn wir nicht in exploded classpath schreiben können
     */
    private static final String LEGACY_LEVEL_FOLDER = "src/main/resources/level";

    private final ObjectMapper mapper;

    public LevelService() {
        this.mapper = new ObjectMapper()
                .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false)
                .setVisibility(PropertyAccessor.FIELD, JsonAutoDetect.Visibility.ANY)
                .enable(SerializationFeature.INDENT_OUTPUT)
                .enable(SerializationFeature.WRITE_ENUMS_USING_TO_STRING);
    }

    /**
     * Lädt ein Level aus /level/{levelName}.json auf dem Classpath.
     */
    public Level loadLevel(String levelName) {
        try (var is = getClass().getResourceAsStream("/level/" + levelName + ".json")) {
            if (is == null) {
                throw new IOException("Level-Datei nicht gefunden: " + levelName + ".json");
            }
            return mapper.readValue(is, Level.class);
        } catch (IOException e) {
            throw new RuntimeException("Failed to load level: " + levelName, e);
        }
    }

    /**
     * Speichert das komplette Level-Objekt (inkl. allowedItems!) im Dev-Mode:
     * • Exploded-Classpath (z.B. target/classes/level/) wenn verfügbar
     * • Sonst src/main/resources/level/
     */
    public void saveLevel(Level level) {
        if (level.getLevelName() == null || level.getLevelName().isBlank()) {
            throw new IllegalArgumentException("Level braucht einen Namen");
        }

        // ### Debug ###
        System.out.println("[DEBUG] allowedItems vor save: ");
        level.getAllowedItems().forEach(i ->
                System.out.println("   " + i.getType() + " : " + i.getAmount())
        );
        // #############

        // 1) Ziel‐Verzeichnis herausfinden
        Path outDir;
        try {
            URL res = getClass().getResource("/level");
            if (res != null && "file".equals(res.getProtocol())) {
                outDir = Paths.get(res.toURI());
            } else {
                outDir = Paths.get(LEGACY_LEVEL_FOLDER);
            }
        } catch (Exception e) {
            outDir = Paths.get(LEGACY_LEVEL_FOLDER);
        }

        // 2) schreiben
        try {
            Files.createDirectories(outDir);
            Path target = outDir.resolve(level.getLevelName() + ".json");
            mapper.writeValue(target.toFile(), level);
            System.out.println("[LevelService] Level gespeichert nach " + target.toAbsolutePath());
        } catch (IOException e) {
            throw new RuntimeException("Fehler beim Speichern des Levels: " + level.getLevelName(), e);
        }
    }

    /**
     * Listet alle .json-Levelnamen im exploded classpath oder im Legacy-Ordner auf.
     */
    public List<String> getAvailableLevels() {
        List<String> result = new ArrayList<>();

        // Dev-Mode: exploded classpath
        try {
            URL res = getClass().getResource("/level");
            if (res != null && "file".equals(res.getProtocol())) {
                Path dir = Paths.get(res.toURI());
                try (DirectoryStream<Path> ds = Files.newDirectoryStream(dir, "*.json")) {
                    for (Path f : ds) {
                        result.add(f.getFileName().toString().replace(".json", ""));
                    }
                }
                return result;
            }
        } catch (Exception ignored) {
        }

        // Fallback: src/main/resources/level
        File folder = new File(LEGACY_LEVEL_FOLDER);
        if (folder.isDirectory()) {
            for (File f : Objects.requireNonNull(folder.listFiles((d, n) -> n.endsWith(".json")))) {
                result.add(f.getName().replace(".json", ""));
            }
        }
        return result;
    }
}
