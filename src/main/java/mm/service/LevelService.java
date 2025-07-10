package mm.service;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.PropertyAccessor;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import mm.model.Item;
import mm.model.ItemType;
import mm.model.Level;
import org.jbox2d.dynamics.Body;
import org.jbox2d.dynamics.World;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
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

    /**
     * Constructs a new LevelService instance.
     * <p>
     * This constructor initializes the Jackson {@code ObjectMapper} with custom configurations
     * to handle JSON serialization and deserialization. The following configurations are applied:
     * <p>
     * - {@code FAIL_ON_UNKNOWN_PROPERTIES}: Disabled to allow deserialization of objects even when unknown properties are encountered in JSON.
     * - {@code FIELD} visibility: Configures the visibility rules to include all fields during serialization and deserialization.
     * - {@code INDENT_OUTPUT}: Enables pretty printing of JSON output for improved readability.
     * - {@code WRITE_ENUMS_USING_TO_STRING}: Ensures that enums are serialized using their {@code toString()} values.
     */
    public LevelService() {
        this.mapper = new ObjectMapper();
        mapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
        mapper.setVisibility(PropertyAccessor.FIELD, JsonAutoDetect.Visibility.ANY);
        mapper.enable(SerializationFeature.INDENT_OUTPUT);
        mapper.enable(SerializationFeature.WRITE_ENUMS_USING_TO_STRING);
    }

    /**
     * Loads a game level from a JSON file, deserializes its contents, and returns
     * the corresponding Level object. The level JSON file is retrieved from the
     * predefined resource path "/level/{levelName}.json".
     *
     * @param levelName the name of the level to be loaded, without the ".json" extension
     * @return the Level object representing the deserialized content of the level file
     * @throws RuntimeException if the level file cannot be found or loaded
     */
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

    /**
     * Saves a game level to a JSON file. This method collects all relevant data from the provided
     * world, such as items and their positions, and converts this data into JSON format for storage.
     *
     * @param levelName the name of the level to be saved
     * @param world     the physics world object containing level data, including items and their states
     * @throws RuntimeException if an error occurs during the save process or if the file cannot be created
     */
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
                boolean result = levelDir.mkdirs();
                if (!result) {
                    throw new RuntimeException("Level-Ordner konnte nicht erstellt werden: " + levelDir.getAbsolutePath());
                }
                System.out.println("Level-Ordner erstellt: " + levelDir.getAbsolutePath());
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
            throw new RuntimeException("Fehler beim Speichern des Levels: " + levelName, e);
        }
    }

    /**
     * Retrieves the list of available level names present in the specified levels folder.
     * The method scans the folder, filters files with a .json extension, and collects their names
     * without the .json extension into a list.
     *
     * @return a list of strings representing the names of available levels, or an empty list
     * if no levels are found or if the folder is invalid.
     */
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

    public void saveLevel(Level level) throws IOException {
        if (level == null) {
            throw new IllegalArgumentException("Level darf nicht null sein");
        }

        // Stelle sicher, dass ein Name gesetzt ist
        if (level.getLevelName() == null || level.getLevelName().isEmpty()) {
            throw new IllegalArgumentException("Level muss einen Namen haben");
        }

        // Überprüfe, ob alle Items gültige IDs haben
        if (level.getItems() != null) {
            for (Item item : level.getItems()) {
                // Wenn keine ID vorhanden ist, generiere eine
                if (item.getId() == null || item.getId().isEmpty()) {
                    String newId = "item_" + System.currentTimeMillis() + "_" + Math.random();
                    item.setId(newId);
                    System.out.println("ID für " + item.getType() + " generiert: " + newId);
                }
            }

            // Finde WinZones ohne targetId und setze diese
            for (Item winZone : level.getItems()) {
                if (winZone.getType() == ItemType.WIN_ZONE &&
                        (winZone.getTargetId() == null || winZone.getTargetId().isEmpty())) {

                    // Suche nach einem passenden Ball-Objekt
                    for (Item potentialTarget : level.getItems()) {
                        ItemType type = potentialTarget.getType();
                        if ((type == ItemType.BOWLING_BALL ||
                                type == ItemType.SOCCER_BALL ||
                                type == ItemType.TENNIS_BALL) &&
                                !potentialTarget.getId().isEmpty()) {

                            winZone.setTargetId(potentialTarget.getId());
                            System.out.println("targetId für WIN_ZONE gesetzt: " + potentialTarget.getId());
                            break;
                        }
                    }
                }
            }
        }


        // Speicherverzeichnis erstellen, falls es nicht existiert
        File levelDir = new File(LEVEL_FOLDER);
        if (!levelDir.exists()) {
            boolean result = levelDir.mkdirs();
            if (!result) {
                throw new IOException("Level-Ordner konnte nicht erstellt werden: " + levelDir.getAbsolutePath());
            }
            System.out.println("Level-Ordner erstellt: " + levelDir.getAbsolutePath());
        }

        // Konfiguriere den ObjectMapper, um das Level als JSON zu speichern
        mapper.enable(SerializationFeature.INDENT_OUTPUT);
        mapper.enable(SerializationFeature.WRITE_ENUMS_USING_TO_STRING);

        // Speichere die Datei
        File outputFile = new File(LEVEL_FOLDER + "/" + level.getLevelName() + ".json");
        mapper.writeValue(outputFile, level);

        // Überprüfe das Ergebnis
        if (outputFile.exists() && outputFile.length() > 0) {
            System.out.println("Level erfolgreich gespeichert unter " + outputFile.getAbsolutePath());
            System.out.println("Dateigröße: " + outputFile.length() + " Bytes");
        } else {
            throw new IOException("Datei wurde nicht erstellt oder ist leer");
        }
    }


}

