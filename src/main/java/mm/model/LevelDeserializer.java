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
        Level level = new Level();

        // allowedItems als Liste von Items
        JsonNode allowedItemsNode = node.get("allowedItems");
        List<Item> allowedItems = new ArrayList<>();
        if (allowedItemsNode != null && allowedItemsNode.isArray()) {
            for (JsonNode itemNode : allowedItemsNode) {
                if (itemNode.has("type") && itemNode.has("amount")) {
                    ItemType type = ItemType.valueOf(itemNode.get("type").asText());
                    int amount = itemNode.get("amount").asInt();
                    allowedItems.add(new Item(type, amount));
                }
            }
        }
        level.setAllowedItems(allowedItems);

        // items auslesen (bleibt wie gehabt)
        JsonNode fixedItemsNode = node.get("items");
        List<Item> fixedItems = new ArrayList<>();
        if (fixedItemsNode != null && fixedItemsNode.isArray()) {
            fixedItemsNode.forEach(itemNode -> {
                Item item = new Item();
                if (itemNode.has("type")) {
                    item.setItemType(ItemType.valueOf(itemNode.get("type").asText()));
                }
                if (itemNode.has("x")) {
                    item.setPositionX(itemNode.get("x").floatValue());
                }
                if (itemNode.has("y")) {
                    item.setPositionY(itemNode.get("y").floatValue());
                }
                if (itemNode.has("id")) {
                    item.setId(itemNode.get("id").asText());
                }
                level.addFixedItems(item);
            });
        }

        //Namen des Levels auslesen
        JsonNode nameNode = node.get("levelName");
        String levelName = "";
        if (nameNode != null && nameNode.isTextual()) {
            levelName = nameNode.asText();
        }
        level.setName(levelName);

        //Status (locked) des Levels auslesen
        JsonNode statusNode = node.get("unlocked");
        boolean unlocked = false;
        if (statusNode != null && statusNode.isBoolean()) {
            unlocked = statusNode.asBoolean();
        }
        level.setUnlocked(unlocked);

        return level;
    }
}