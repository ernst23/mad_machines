package mm.service;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import mm.model.Level;

import java.io.BufferedReader;
import java.io.FileNotFoundException;
import java.io.InputStream;
import java.io.InputStreamReader;

public class LevelService {
    public Level loadLevel(String levelName) {
        try {
            ObjectMapper mapper = new ObjectMapper();
            mapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
            InputStream inputStream = getClass().getResourceAsStream("/level/" + levelName + ".json");

            if (inputStream == null) {
                throw new FileNotFoundException("Level-Datei nicht gefunden: " + levelName + ".json");
            }
            // Debug: JSON-Inhalt ausgeben
            BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream));
            StringBuilder content = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                content.append(line);
            }
            System.out.println("JSON-Inhalt: " + content.toString());


            // Neuen InputStream erstellen, da der alte verbraucht wurde
            inputStream = getClass().getResourceAsStream("/level/" + levelName + ".json");
            Level level = mapper.readValue(inputStream, Level.class);
            System.out.println("Level geladen mit allowedItems: " + level.getAllowedItems());
            return level;

        } catch (Exception e) {
            System.err.println("Detaillierter Fehler beim Laden des Levels: " + e.getMessage());
            e.printStackTrace();

            throw new RuntimeException("Failed to load level: " + levelName, e);
        }
    }
}