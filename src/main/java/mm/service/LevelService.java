package mm.service;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import mm.model.Level;

import java.io.FileNotFoundException;
import java.io.InputStream;

/**
 * The LevelService class is responsible for loading game levels from JSON files
 * and deserializing them into Level objects. Each level file must be stored within
 * the designated directory and follow the expected JSON structure aligned with the
 * Level class's schema.
 * <p>
 * This service uses Jackson's ObjectMapper library for JSON deserialization,
 * and it suppresses errors for unknown JSON properties to allow better forward compatibility.
 * <p>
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

    /**
     * Entsperrt das nächste Level basierend auf der Level-ID des aktuellen Levels
     *
     * @param currentLevelId Die ID des aktuellen Levels
     */
    public void unlockNextLevel(int currentLevelId) {
        int nextLevelId = currentLevelId + 1;
        // TODO: Speichere den Fortschritt
        // Hier kommt später die Implementierung für das Speichern des Fortschritts
    }
}

