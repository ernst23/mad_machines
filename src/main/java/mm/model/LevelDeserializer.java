package mm.model;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.JsonNode;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/*
 * Klasse um unsere json Datei zu zerteilen
 *
 */

public class LevelDeserializer extends JsonDeserializer<Level> {
    @Override
    public Level deserialize(JsonParser p, DeserializationContext ctxt) throws IOException {
        JsonNode node = p.getCodec().readTree(p);
        Level level = new Level("level");

        // Level-ID setzen
        if (node.has("levelId")) {
            level.setLevelId(node.get("levelId").asInt());
        }

        // Level-Name setzen
        if (node.has("levelName")) {
            level.setLevelName(node.get("levelName").asText());
        }

        // Erlaubte Items verarbeiten
        JsonNode allowedItemsNode = node.get("allowedItems");
        if (allowedItemsNode != null && allowedItemsNode.isArray()) {
            List<Item> allowedItems = new ArrayList<>();
            for (JsonNode itemNode : allowedItemsNode) {
                if (itemNode.has("type") && itemNode.has("amount")) {
                    ItemType type = ItemType.valueOf(itemNode.get("type").asText());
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
                if (!itemNode.has("type")) continue;

                ItemType type = ItemType.valueOf(itemNode.get("type").asText());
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
