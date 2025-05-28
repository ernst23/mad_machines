package mm.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import mm.model.Level;

import java.io.InputStream;

public class LevelService {
    public Level loadLevel(String levelName) {
        try {
            ObjectMapper mapper = new ObjectMapper();
            InputStream inputStream = getClass().getResourceAsStream("/level/" + levelName + ".json");
            return mapper.readValue(inputStream, Level.class);
        } catch (Exception e) {
            throw new RuntimeException("Failed to load level: " + levelName, e);
        }
    }
}