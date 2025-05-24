package mm.model;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The Item class represents an object that can exist in a game level with specific
 * properties, dimensions, positions, and associations with other objects.
 * Items are defined by their type and behavior, and they can be configured
 * with additional properties for use in a game logic.
 */
public class Item {
    private ItemType itemType;
    private String objectId;
    private float positionX;
    private float positionY;
    private Float width;
    private Float height;
    private List<String> targetObjectIds = new ArrayList<>();
    private Map<String,Object> properties = new HashMap<>();

    public Item() { }

    public Item(ItemType itemType, float positionX, float positionY) {
        this.itemType = itemType;
        this.positionX = positionX;
        this.positionY = positionY;
    }

    // --- Getter & Setter ---

    public ItemType getItemType() {
        return itemType;
    }

    public void setItemType(ItemType itemType) {
        this.itemType = itemType;
    }

    public String getObjectId() {
        return objectId;
    }

    public void setObjectId(String objectId) {
        this.objectId = objectId;
    }

    public float getPositionX() {
        return positionX;
    }

    public void setPositionX(float positionX) {
        this.positionX = positionX;
    }

    public float getPositionY() {
        return positionY;
    }

    public void setPositionY(float positionY) {
        this.positionY = positionY;
    }

    public Float getWidth() {
        return width;
    }

    public void setWidth(Float width) {
        this.width = width;
    }

    public Float getHeight() {
        return height;
    }

    public void setHeight(Float height) {
        this.height = height;
    }

    /** Mehrere Ziel‐IDs */
    public List<String> getTargetObjectIds() {
        return targetObjectIds;
    }

    public void setTargetObjectIds(List<String> targetObjectIds) {
        this.targetObjectIds = targetObjectIds;
    }

    /** Convenience: fügt eine einzelne Ziel‐ID hinzu */
    public void addTargetObjectId(String id) {
        this.targetObjectIds.add(id);
    }

    /**
     * Entfernt eine Ziel-ID, falls sie vorhanden ist.
     * @param id die zu entfernende Ziel-ID
     */
    public void removeTargetObjectId(String id) {
        this.targetObjectIds.remove(id);
    }

    public Map<String,Object> getProperties() {
        return properties;
    }

    public void setProperties(Map<String,Object> properties) {
        this.properties = properties;
    }
}
