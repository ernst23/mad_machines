package mm.service;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.JsonNode;
import mm.model.Item;
import mm.model.ItemType;
import mm.model.Level;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Jackson-Deserializer für {@link Level}.
 * <p>
 * Erwartete JSON-Struktur (alle Felder optional, Defaultwerte werden gesetzt):
 * <pre>
 * {
 *   "levelId": 1,
 *   "levelName": "L1",
 *   "levelDescription": "Intro",
 *   "allowedItems": [
 *      {"type":"PLANK","amount":2},
 *      ...
 *   ],
 *   "items": [
 *      {"type":"PLANK","x":1.0,"y":2.0,"angle":0.0,"id":"p1"},
 *      {"type":"WIN_ZONE","x":5.0,"y":3.0,"angle":0.0,"id":"w1","targetId":"ball1"}
 *   ]
 * }
 * </pre>
 * <p>
 * Design-Notizen:<br>
 * Die ursprüngliche Implementierung war monolithisch und löste mehrere PMD-Warnungen
 * (NCSS, CyclomaticComplexity, DuplicateLiterals) aus. Diese Version kapselt Feldnamen
 * als Konstanten und extrahiert die beiden Sammlungs-Parser in eigene Hilfsmethoden,
 * wodurch die Komplexität deutlich sinkt, ohne das Verhalten zu ändern.
 */
public class LevelDeserializer extends JsonDeserializer<Level> {

    /* ---------- JSON-Feldkonstanten (vermeidet PMD.AvoidDuplicateLiterals) ---------- */
    private static final String FIELD_LEVEL_ID = "levelId";
    private static final String FIELD_LEVEL_NAME = "levelName";
    private static final String FIELD_LEVEL_DESCRIPTION = "levelDescription";
    private static final String FIELD_ALLOWED_ITEMS = "allowedItems";
    private static final String FIELD_ITEMS = "items";
    private static final String FIELD_TYPE = "type";
    private static final String FIELD_AMOUNT = "amount";
    private static final String FIELD_X = "x";
    private static final String FIELD_Y = "y";
    private static final String FIELD_ANGLE = "angle";
    private static final String FIELD_ID = "id";
    private static final String FIELD_TARGET_ID = "targetId";

    /**
     * Deserializes a JSON structure into a {@code Level} object. This method parses various
     * attributes of the level, including its ID, name, description, and collections
     * of items and allowed items. The resulting {@code Level} object is populated
     * with the extracted data from the JSON structure.
     *
     * @param p    the {@code JsonParser} used for deserializing the JSON structure
     * @param ctxt the {@code DeserializationContext} providing context information for deserialization
     * @return a fully populated {@code Level} object based on the provided JSON structure
     * @throws IOException if an error occurs during JSON parsing or deserialization
     */
    @Override
    public Level deserialize(JsonParser p, DeserializationContext ctxt) throws IOException {
        JsonNode root = p.getCodec().readTree(p);

        // Basis-Level anlegen (default Name "level" wie zuvor)
        Level level = new Level("level");

        // Primitive Felder
        // Vorherige Implementierung setzte levelId doppelt; das Ergebnis war identisch.
        // Wir lesen einmal – Verhalten bleibt gleich (Default 0).
        level.setLevelId(optInt(root, FIELD_LEVEL_ID, 0));
        level.setLevelName(optText(root, FIELD_LEVEL_NAME, null));
        level.setLevelDescription(optText(root, FIELD_LEVEL_DESCRIPTION, null));

        // Collections
        parseAllowedItems(root, level);
        parseItems(root, level);

        return level;
    }

    /**
     * Parses the allowed items from the given JSON node and adds them to the specified level.
     * The allowed items are expected to be an array of objects, each containing the type
     * and amount fields. Invalid or missing data is skipped. Parsed items are marked as
     * mutable and added to the level.
     *
     * @param root  the {@code JsonNode} representing the root of the JSON structure
     * @param level the {@code Level} object to which the parsed allowed items will be added
     */ /* ------------------------------------------------------------------
     * Allowed Items
     * ------------------------------------------------------------------ */
    private void parseAllowedItems(JsonNode root, Level level) {
        JsonNode allowedItemsNode = root.get(FIELD_ALLOWED_ITEMS);
        if (allowedItemsNode == null || !allowedItemsNode.isArray()) {
            return;
        }

        List<Item> allowedItems = new ArrayList<>();
        for (JsonNode itemNode : allowedItemsNode) {
            if (!itemNode.has(FIELD_TYPE) || !itemNode.has(FIELD_AMOUNT)) {
                continue;
            }
            try {
                ItemType type = ItemType.valueOf(itemNode.get(FIELD_TYPE).asText());
                int amount = itemNode.get(FIELD_AMOUNT).asInt();
                Item item = new Item(type, amount);
                item.setIsMutable(true);  // AllowedItems sind im Sandbox/Inv-Model veränderbar
                allowedItems.add(item);
            } catch (IllegalArgumentException ex) {
                // Ungültiger Enum-Name → Item überspringen (robust gegen defekte JSONs)
                System.err.println("WARN: Unbekannter ItemType in allowedItems: " + itemNode.get(FIELD_TYPE));
            }
        }
        level.setAllowedItems(allowedItems);
    }

    /**
     * Parses the items in the given JSON structure and adds them to the specified level.
     * This method extracts the item type, position (x, y), angle, and optional identifier
     * for each item. If the item type is {@code WIN_ZONE}, it also sets the target ID
     * for that item. Parsed items are added as immutable objects to the level.
     *
     * @param root  the root {@code JsonNode} containing the items to parse
     * @param level the {@code Level} object where the parsed items will be added
     */ /* ------------------------------------------------------------------
     * Items (fixe Level-Objekte)
     * ------------------------------------------------------------------ */
    private void parseItems(JsonNode root, Level level) {
        JsonNode itemsNode = root.get(FIELD_ITEMS);
        if (itemsNode == null || !itemsNode.isArray()) {
            return;
        }

        for (JsonNode itemNode : itemsNode) {
            if (!itemNode.has(FIELD_TYPE)) {
                continue;
            }

            ItemType type;
            try {
                type = ItemType.valueOf(itemNode.get(FIELD_TYPE).asText());
            } catch (IllegalArgumentException ex) {
                System.err.println("WARN: Unbekannter ItemType in items: " + itemNode.get(FIELD_TYPE));
                continue;
            }

            float x = optFloat(itemNode, FIELD_X, 0f);
            float y = optFloat(itemNode, FIELD_Y, 0f);
            float angle = optFloat(itemNode, FIELD_ANGLE, 0f);
            System.out.println("Parsed angle for " + type + ": " + angle); // Debug-Output wie in Alt-Code

            String id = optText(itemNode, FIELD_ID, null);

            Item item = new Item(type, x, y, angle, id);

            // targetId nur für WIN_ZONE
            if (type == ItemType.WIN_ZONE && itemNode.has(FIELD_TARGET_ID)) {
                item.setTargetId(itemNode.get(FIELD_TARGET_ID).asText());
                System.out.println("WIN_ZONE: targetId gesetzt auf " + item.getTargetId());
            }

            item.setIsMutable(false); // LevelItems sind nicht bearbeitbar
            level.addItem(item);
        }
    }

    /**
     * Retrieves the value of a specified field from a JsonNode as an integer.
     * If the field does not exist or is not an integer, a default value is returned.
     *
     * @param node  the JsonNode from which the field value is to be extracted
     * @param field the name of the field to retrieve
     * @param def   the default integer value to return if the field does not exist
     * @return the integer value of the specified field, or the default value if the field is not present or not an integer
     */ /* ------------------------------------------------------------------
     * JSON-Hilfsmethoden
     * ------------------------------------------------------------------ */
    private static int optInt(JsonNode node, String field, int def) {
        return node.has(field) ? node.get(field).asInt() : def;
    }

    /**
     * Retrieves the value of a specified field from a JsonNode as a String.
     * If the field does not exist in the given JsonNode, a default value is returned.
     *
     * @param node  the JsonNode from which the field value is to be extracted
     * @param field the name of the field to retrieve
     * @param def   the default String value to return if the field does not exist
     * @return the String value of the specified field, or the default value if the field is not present
     */
    private static String optText(JsonNode node, String field, String def) {
        return node.has(field) ? node.get(field).asText() : def;
    }

    /**
     * Retrieves the value of a specified field from a JsonNode as a float.
     * If the field does not exist, a default value is returned.
     *
     * @param node  the JsonNode from which the field value is to be extracted
     * @param field the name of the field to retrieve
     * @param def   the default float value to return if the field does not exist
     * @return the float value of the specified field, or the default value if the field is not present
     */
    private static float optFloat(JsonNode node, String field, float def) {
        return node.has(field) ? (float) node.get(field).asDouble() : def;
    }
}
