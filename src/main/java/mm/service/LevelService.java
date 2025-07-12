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
 * The LevelService class provides functionality to handle serialization and
 * deserialization of game levels. It allows creation, reading, and storing of
 * level data using JSON files. This class supports reading levels from both
 * the exploded classpath and a legacy file directory.
 */
public class LevelService {


    /**
     * Defines the file path to the legacy directory containing level data.
     * This constant holds the location of legacy level files, typically used
     * as a fallback or compatibility layer for older versions of level resources.
     * The folder is located within the project's resources structure.
     */
    private static final String LEGACY_LEVEL_FOLDER = "src/main/resources/level";

    /**
     * An instance of ObjectMapper used to handle serialization and deserialization
     * of JSON data within the LevelService class.
     * <p>
     * The mapper provides functionality for converting Java objects to JSON and
     * vice versa, facilitating JSON-based storage and retrieval of level data.
     */
    private final ObjectMapper mapper;

    /**
     * Default constructor for the LevelService class. Initializes an instance of ObjectMapper
     * with certain configurations to handle JSON serialization and deserialization.
     * <p>
     * The configurations for the ObjectMapper include:
     * - Disabling the failure on unknown properties during deserialization.
     * - Enabling visibility for all fields, regardless of their access modifiers.
     * - Enabling output indentation for serialized JSON for better readability.
     * - Configuring enums to be serialized as their string representation.
     */
    public LevelService() {
        this.mapper = new ObjectMapper()
                .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false)
                .setVisibility(PropertyAccessor.FIELD, JsonAutoDetect.Visibility.ANY)
                .enable(SerializationFeature.INDENT_OUTPUT)
                .enable(SerializationFeature.WRITE_ENUMS_USING_TO_STRING);
    }


    /**
     * Loads a game level from a JSON file located in the "/level" directory within the classpath.
     * The method reads the file, parses the JSON content, and creates a {@code Level} object.
     * If the file is not found or an error occurs during reading, a {@code RuntimeException} is thrown.
     *
     * @param levelName the name of the level to be loaded, without the ".json" extension
     * @return the {@code Level} object representing the loaded level
     * @throws RuntimeException if the level file cannot be found or loaded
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
     * Saves the specified level by serializing it to a JSON file in the appropriate output directory.
     * The method performs validation to ensure the level has a valid name and creates necessary directories
     * if they do not exist. If any error occurs during the saving process, a runtime exception is thrown.
     *
     * @param level the Level object to be saved. It must have a non-null, non-blank name.
     *              The method will serialize this level and store it as a JSON file.
     * @throws IllegalArgumentException if the level name is null or blank.
     * @throws RuntimeException         if an I/O error occurs during the saving process.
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
