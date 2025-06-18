package mm.service;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.PropertyAccessor;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import mm.model.Item;
import mm.model.ItemType;
import mm.model.Level;
import mm.model.physics.PhysicsFactory;
import org.jbox2d.dynamics.Body;
import org.jbox2d.dynamics.World;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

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

    private static final String LEVEL_FOLDER = "src/main/resources/level";
    private final ObjectMapper mapper;

    public LevelService() {
        this.mapper = new ObjectMapper();
        mapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
        mapper.setVisibility(PropertyAccessor.FIELD, JsonAutoDetect.Visibility.ANY);
        mapper.enable(SerializationFeature.INDENT_OUTPUT);
        mapper.enable(SerializationFeature.WRITE_ENUMS_USING_TO_STRING);
    }

    public Level loadLevel(String levelName) {
        try {
            InputStream inputStream = getClass().getResourceAsStream("/level/" + levelName + ".json");

            if (inputStream == null) {
                throw new FileNotFoundException("Level-Datei nicht gefunden: " + levelName + ".json");
            }

            Level level = mapper.readValue(inputStream, Level.class);
            System.out.println("Geladenes Level: " + mapper.writeValueAsString(level));

            return level;

        } catch (Exception e) {
            throw new RuntimeException("Failed to load level: " + levelName, e);
        }
    }


    public void saveLevel(String levelName, World world) {
        try {
            // Debug: Überprüfe die World
            Body currentBody = world.getBodyList();
            System.out.println("Checking bodies in world...");
            int bodyCount = 0;
            while (currentBody != null) {
                bodyCount++;
                System.out.println("Found body: " + currentBody);
                currentBody = currentBody.getNext();
            }
            System.out.println("Total bodies found: " + bodyCount);

            // Erstelle ein neues Level-Objekt
            Level level = new Level(levelName);
            level.setLevelName(levelName);
            level.setLevelId(-1);

            // Sammle alle Items
            List<Item> items = new ArrayList<>();
            currentBody = world.getBodyList();
            while (currentBody != null) {
                ItemType type = PhysicsFactory.getItemType(currentBody);
                if (type != null) {
                    Item item = new Item(
                            type,
                            currentBody.getPosition().x,
                            currentBody.getPosition().y,
                            Math.toDegrees(currentBody.getAngle()),
                            "item_" + System.currentTimeMillis() + "_" + Math.random()
                    );
                    item.setIsMutable(false); // beim Abspeichern machen wir alle Items nicht veränderbar
                    items.add(item);
                    System.out.println("Adding item: " + type + " at " + currentBody.getPosition().x + "," + currentBody.getPosition().y);
                }
                currentBody = currentBody.getNext();
            }

            // Debug: Überprüfe die gesammelten Items
            System.out.println("Collected " + items.size() + " items");

            level.setItems(items);  // Verwende die setter Methode

            // Konfiguriere den ObjectMapper
            mapper.enable(SerializationFeature.INDENT_OUTPUT);
            mapper.enable(SerializationFeature.WRITE_ENUMS_USING_TO_STRING);

            // Speichere die Datei
            File levelDir = new File(LEVEL_FOLDER);
            if (!levelDir.exists()) {
                levelDir.mkdirs();
            }

            File outputFile = new File(LEVEL_FOLDER + "/" + levelName + ".json");
            String json = mapper.writeValueAsString(level);  // Konvertiere zuerst zu String
            System.out.println("Generated JSON: " + json);   // Debug: Zeige das generierte JSON

            mapper.writeValue(outputFile, level);

            // Überprüfe das Ergebnis
            if (outputFile.exists() && outputFile.length() > 0) {
                System.out.println("Level successfully saved to " + outputFile.getAbsolutePath());
                System.out.println("File size: " + outputFile.length() + " bytes");
            } else {
                throw new RuntimeException("File was not created or is empty");
            }

        } catch (Exception e) {
            System.err.println("Detailed error while saving level: " + e.getMessage());
            e.printStackTrace();
            throw new RuntimeException("Fehler beim Speichern des Levels: " + levelName, e);
        }
    }


    public List<String> getAvailableLevels() {
        List<String> levelNames = new ArrayList<>();
        File folder = new File(LEVEL_FOLDER);

        if (folder.exists() && folder.isDirectory()) {
            File[] levelFiles = folder.listFiles((dir, name) -> name.endsWith(".json"));
            if (levelFiles != null) {
                for (File file : levelFiles) {
                    levelNames.add(file.getName().replace(".json", ""));
                }
            }
        }

        return levelNames;
    }
}

