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
 * brauchen wir nur solange wir noch daran arbeiten einzelne Elemente zu übernehmen
  */

public class LevelDeserializer extends JsonDeserializer<Level> {
    @Override
    public Level deserialize(JsonParser p, DeserializationContext ctxt) throws IOException {
        JsonNode node = p.getCodec().readTree(p);
        Level level = new Level();
        
        JsonNode allowedItemsNode = node.get("allowedItems");
        List<ItemType> allowedItems = new ArrayList<>();
        if (allowedItemsNode != null && allowedItemsNode.isArray()) {
            allowedItemsNode.forEach(itemNode -> {
                allowedItems.add(ItemType.valueOf(itemNode.asText()));
            });
        }
        level.setAllowedItems(allowedItems);
        
        return level;
    }
}