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
import java.net.URL;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

/**
 * LevelService mit "Dev-Mode"-Speicherung in exploded Classpath.
 */
public class LevelService {

    /**
     * Altes Ressourcen-Verzeichnis im Source
     */
    private static final String LEGACY_LEVEL_FOLDER = "src/main/resources/level";

    /**
     * Jackson JSON-Mapper
     */
    private final ObjectMapper mapper;

    public LevelService() {
        this.mapper = new ObjectMapper();
        mapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
        mapper.setVisibility(PropertyAccessor.FIELD, JsonAutoDetect.Visibility.ANY);
        mapper.enable(SerializationFeature.INDENT_OUTPUT);
        mapper.enable(SerializationFeature.WRITE_ENUMS_USING_TO_STRING);
    }

    /**
     * Lädt ein Level aus /level/{name}.json im Classpath.
     */
    public Level loadLevel(String levelName) {
        try (InputStream is = getClass().getResourceAsStream("/level/" + levelName + ".json")) {
            if (is == null) {
                throw new FileNotFoundException("Level-Datei nicht gefunden: " + levelName + ".json");
            }
            Level lvl = mapper.readValue(is, Level.class);
            System.out.println("Geladenes Level: " + mapper.writeValueAsString(lvl));
            return lvl;
        } catch (IOException e) {
            throw new RuntimeException("Failed to load level: " + levelName, e);
        }
    }

    /**
     * Speichert ein Level (mit World) im Dev-Modus in target/classes/level/,
     * sonst in src/main/resources/level/.
     */
    public void saveLevel(String levelName, World world) {
        // 1) Baue Level-Objekt
        Level level = new Level(levelName);
        List<Item> items = new ArrayList<>();
        for (Body b = world.getBodyList(); b != null; b = b.getNext()) {
            ItemType type = PhysicsFactory.getItemType(b);
            if (type != null) {
                Item it = new Item(
                        type,
                        b.getPosition().x,
                        b.getPosition().y,
                        Math.toDegrees(b.getAngle()),
                        "item_" + System.currentTimeMillis() + "_" + Math.random()
                );
                it.setIsMutable(false);
                items.add(it);
            }
        }
        level.setItems(items);

        // 2) Wähle Dev-Modus-Ordner (exploded Classpath) oder Fallback
        Path outDir;
        try {
            URL res = getClass().getResource("/level");
            if (res != null && res.getProtocol().equals("file")) {
                // IDE/Exploded-Classpath
                outDir = Paths.get(res.toURI());
            } else {
                // Produktions-JAR o.ä. → fallback in src/main/resources
                outDir = Paths.get(LEGACY_LEVEL_FOLDER);
            }
        } catch (Exception e) {
            outDir = Paths.get(LEGACY_LEVEL_FOLDER);
        }

        // 3) Ordner anlegen und in JSON schreiben
        try {
            Files.createDirectories(outDir);
            Path target = outDir.resolve(levelName + ".json");
            mapper.writeValue(target.toFile(), level);
            System.out.println("[LevelService] Level gespeichert nach " + target);
        } catch (IOException e) {
            throw new RuntimeException("Fehler beim Speichern des Levels: " + levelName, e);
        }
    }

    /**
     * Gibt alle verfügbaren Level-Namen im Dev-Modus (exploded Classpath) bzw.
     * im Legacy-Ordner zurück.
     */
    public List<String> getAvailableLevels() {
        List<String> result = new ArrayList<>();
        try {
            // Dev-Modus: Verzeichnis im Classpath
            URL res = getClass().getResource("/level");
            if (res != null && res.getProtocol().equals("file")) {
                Path p = Paths.get(res.toURI());
                try (DirectoryStream<Path> ds = Files.newDirectoryStream(p, "*.json")) {
                    for (Path f : ds) {
                        result.add(f.getFileName().toString().replace(".json", ""));
                    }
                }
                return result;
            }
        } catch (Exception ignored) {
        }

        // Fallback: Legacy-Ordner
        File dir = new File(LEGACY_LEVEL_FOLDER);
        if (dir.isDirectory()) {
            for (File f : dir.listFiles((d, n) -> n.endsWith(".json"))) {
                result.add(f.getName().replace(".json", ""));
            }
        }
        return result;
    }

    // Eure JSON-Hilfsmethoden:
    // private Level parseLevel(String json) { … }
    // private String toJson(Level lvl) { … }
}
