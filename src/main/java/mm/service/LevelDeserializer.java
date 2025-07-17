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
 * A custom deserializer for the {@code Level} class, used to convert JSON data into
 * {@code Level} objects. This deserializer is specifically designed to handle complex
 * JSON structures, including nested arrays and objects.
 * <p>
 * The deserializer processes the following fields:
 * - {@code levelId}: Sets the unique identifier of the level.
 * - {@code levelName}: Sets the name of the level.
 * - {@code allowedItems}: Parses the array of allowed items for the level. Each item
 * must include a type and amount, and the items are marked as modifiable.
 * - {@code items}: Parses the array of predefined items for the level and sets their
 * properties such as type, coordinates, angle, and optional IDs. Specific behavior
 * is implemented for items of type {@code WIN_ZONE}, where a target ID is set if
 * present. These items are marked as non-modifiable.
 * <p>
 * Extends:
 * - {@code JsonDeserializer<Level>}
 * <p>
 * Overrides:
 * - {@link #deserialize(JsonParser, DeserializationContext)}
 * <p>
 * Usage of this deserializer is facilitated using Jackson's {@code @JsonDeserialize}
 * annotation in the {@code Level} class.
 */

public class LevelDeserializer extends JsonDeserializer<Level> {
    /**
     * Deserializes a JSON representation of a level into a {@code Level} object.
     * This method reads and converts JSON fields such as level information, allowed items,
     * and predefined items into their corresponding {@code Level} attributes.
     *
     * @param p    the {@code JsonParser} used for parsing the JSON content
     * @param ctxt the {@code DeserializationContext} providing additional context for deserialization
     * @return a {@code Level} object populated with data from the JSON input
     * @throws IOException if there is an error during JSON parsing or data access
     */

    private final String typ = "type";

    @Override
    public Level deserialize(JsonParser p, DeserializationContext ctxt) throws IOException {
        JsonNode node = p.getCodec().readTree(p);
        Level level = new Level("level");

        // Level-ID setzen
        if (node.has("levelId")) {
            level.setLevelId(node.get("levelId").asInt());
        } else {
            level.setLevelId(0);
        }

        // Level-Name setzen
        if (node.has("levelName")) {
            level.setLevelName(node.get("levelName").asText());
        } else {
            level.setLevelName(null);
        }


        //Level Beschreibung setzen
        if (node.has("levelDescription")) {
            level.setLevelDescription(node.get("levelDescription").asText());
        } else {
            level.setLevelDescription(null);
        }

        // LevelId auslesen
        if (node.has("levelId")) {
            level.setLevelId(node.get("levelId").asInt());
        }

        // Erlaubte Items verarbeiten
        JsonNode allowedItemsNode = node.get("allowedItems");
        if (allowedItemsNode != null && allowedItemsNode.isArray()) {
            List<Item> allowedItems = new ArrayList<>();
            for (JsonNode itemNode : allowedItemsNode) {
                if (itemNode.has(typ) && itemNode.has("amount")) {
                    ItemType type = ItemType.valueOf(itemNode.get(typ).asText());
                    int amount = itemNode.get("amount").asInt();
                    Item item = new Item(type, amount);
                    item.setIsMutable(true); // Erlaubte Items sind immer modifizierbar
                    allowedItems.add(item);
                }
            }
            level.setAllowedItems(allowedItems);
        }

        // Fixe Items verarbeiten
        JsonNode itemsNode = node.get("items");
        if (itemsNode != null && itemsNode.isArray()) {
            for (JsonNode itemNode : itemsNode) {
                if (!itemNode.has(typ)) continue;

                ItemType type = ItemType.valueOf(itemNode.get(typ).asText());
                float x = itemNode.has("x") ? (float) itemNode.get("x").asDouble() : 0;
                float y = itemNode.has("y") ? (float) itemNode.get("y").asDouble() : 0;
                float angle = itemNode.has("angle") ? (float) itemNode.get("angle").asDouble() : 0;
                // In LevelDeserializer
                System.out.println("Parsed angle for " + type + ": " + angle);

                String id = itemNode.has("id") ? itemNode.get("id").asText() : null;

                Item item = new Item(type, x, y, angle, id);

                // Hier die targetId für WIN_ZONE setzen
                if (type == ItemType.WIN_ZONE && itemNode.has("targetId")) {
                    item.setTargetId(itemNode.get("targetId").asText());
                    System.out.println("WIN_ZONE: targetId gesetzt auf " + item.getTargetId());
                }

                item.setIsMutable(false); // LevelItems sind nicht bearbeitbar
                level.addItem(item);
            }
        }

        return level;
    }

}
