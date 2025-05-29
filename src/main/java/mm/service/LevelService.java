package mm.service;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import mm.model.Level;

import java.io.BufferedReader;
import java.io.FileNotFoundException;
import java.io.InputStream;
import java.io.InputStreamReader;

/**
 * The LevelService class is responsible for loading game levels from JSON files
 * and deserializing them into Level objects. Each level file must be stored within
 * the designated directory and follow the expected JSON structure aligned with the
 * Level class's schema.
 *
 * This service uses Jackson's ObjectMapper library for JSON deserialization,
 * and it suppresses errors for unknown JSON properties to allow better forward compatibility.
 *
 * The loadLevel method retrieves and deserializes the corresponding level file based on the
 * provided level name. If the level file cannot be located or deserialization fails,
 * an exception is thrown to signal the failure.
 */
public class LevelService {
    public Level loadLevel(String levelName) {
        try {
            ObjectMapper mapper = new ObjectMapper();
            mapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
            InputStream inputStream = getClass().getResourceAsStream("/level/" + levelName + ".json");

            if (inputStream == null) {
                throw new FileNotFoundException("Level-Datei nicht gefunden: " + levelName + ".json");
            }

            return mapper.readValue(inputStream, Level.class);

        } catch (Exception e) {
            throw new RuntimeException("Failed to load level: " + levelName, e);
        }

    }
}