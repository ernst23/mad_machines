package mm.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.module.SimpleModule;
import mm.model.Item;
import mm.model.ItemType;
import mm.model.Level;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Test class for verifying the functionality of the {@link LevelDeserializer}.
 * It ensures that the deserialization of JSON objects into {@link Level} instances works as expected,
 * including the handling of various valid and invalid JSON structures.
 */
class LevelDeserializerTest {

    private ObjectMapper mapper;

    /**
     * Richten den ObjectMapper mit unserem Deserializer ein.
     */
    @BeforeEach
    void setUp() {
        mapper = new ObjectMapper();
        SimpleModule module = new SimpleModule();
        module.addDeserializer(Level.class, new LevelDeserializer());
        mapper.registerModule(module);
    }

    /**
     * Alle Felder vorhanden – ID, Name, Beschreibung, allowedItems und items müssen passen.
     */
    @Test
    void testDeserialize_AllFields() throws Exception {
        String json = "{"
                + "\"levelId\":7,"
                + "\"levelName\":\"TestLevel\","
                + "\"levelDescription\":\"Desc\","
                + "\"allowedItems\":["
                + "{\"type\":\"PLANK\",\"amount\":3},"
                + "{\"type\":\"LOG\",\"amount\":5}"
                + "],"
                + "\"items\":["
                + "{\"type\":\"WIN_ZONE\",\"x\":1.1,\"y\":2.2,\"angle\":45,\"id\":\"foo\",\"targetId\":\"tz\"},"
                + "{\"type\":\"BOX\",\"x\":0,\"y\":0}"
                + "]"
                + "}";
        Level lvl = mapper.readValue(json, Level.class);

        assertEquals(7, lvl.getLevelId());
        assertEquals("TestLevel", lvl.getLevelName());
        assertEquals("Desc", lvl.getLevelDescription());

        // allowedItems prüfen
        List<Item> allowed = lvl.getAllowedItems();
        assertEquals(2, allowed.size());
        assertEquals(ItemType.PLANK, allowed.get(0).getType());
        assertTrue(allowed.get(0).isMutable());
        assertEquals(3, allowed.get(0).getAmount());

        // feste items prüfen
        List<Item> items = lvl.getItems();
        assertEquals(2, items.size());

        Item win = items.stream()
                .filter(i -> i.getType() == ItemType.WIN_ZONE)
                .findFirst()
                .orElseThrow();
        assertEquals("foo", win.getId());
        assertEquals("tz", win.getTargetId());
        assertFalse(win.isMutable());

        Item box = items.stream()
                .filter(i -> i.getType() == ItemType.BOX)
                .findFirst()
                .orElseThrow();
        assertNull(box.getId());
        assertFalse(box.isMutable());
    }

    /**
     * Keine Felder – Defaults (0, null, leere Listen) müssen greifen.
     */
    @Test
    void testDeserialize_MissingFields() throws Exception {
        String json = "{}";
        Level lvl = mapper.readValue(json, Level.class);

        assertEquals(0, lvl.getLevelId());
        assertNull(lvl.getLevelName());
        assertNull(lvl.getLevelDescription());
        assertTrue(lvl.getAllowedItems().isEmpty());
        assertTrue(lvl.getItems().isEmpty());
    }

    /**
     * allowedItems ohne type/amount müssen übersprungen werden.
     */
    @Test
    void testDeserialize_AllowedItemsInvalid() throws Exception {
        String json = "{"
                + "\"allowedItems\":["
                + "{\"foo\":\"bar\"},"
                + "{\"type\":\"LOG\"}"
                + "]"
                + "}";
        Level lvl = mapper.readValue(json, Level.class);
        assertTrue(lvl.getAllowedItems().isEmpty());
    }

    /**
     * allowedItems ist kein Array – Zweig ohne Array wird getestet.
     */
    @Test
    void testDeserialize_AllowedItemsNotArray() throws Exception {
        String json = "{\"allowedItems\":\"notAnArray\"}";
        Level lvl = mapper.readValue(json, Level.class);
        // darf nicht gesetzt werden => bleibt Default (leer)
        assertTrue(lvl.getAllowedItems().isEmpty(),
                "allowedItems sollte leer bleiben, wenn kein Array");
    }

    /**
     * items ohne type überspringen, type-only: coords und angle müssen 0 sein.
     */
    @Test
    void testDeserialize_ItemsInvalid() throws Exception {
        String json = "{"
                + "\"items\":["
                + "{\"foo\":1},"
                + "{\"type\":\"DOMINO\"}"
                + "]"
                + "}";
        Level lvl = mapper.readValue(json, Level.class);
        assertEquals(1, lvl.getItems().size());
        Item domino = lvl.getItems().get(0);
        assertEquals(ItemType.DOMINO, domino.getType());
        assertEquals(0f, domino.getX());
        assertEquals(0f, domino.getY());
        assertEquals(0f, domino.getAngle());
    }

    /**
     * items ist kein Array – Zweig ohne Array wird getestet.
     */
    @Test
    void testDeserialize_ItemsNotArray() throws Exception {
        String json = "{\"items\":123}";
        Level lvl = mapper.readValue(json, Level.class);
        // darf nicht gesetzt werden => bleibt Default (leer)
        assertTrue(lvl.getItems().isEmpty(),
                "items sollte leer bleiben, wenn kein Array");
    }
}
