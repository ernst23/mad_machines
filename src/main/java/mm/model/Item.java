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
    private String id;
    private Float width;
    private Float height;
    private List<String> targetObjectIds = new ArrayList<>();
    private Map<String, Object> properties = new HashMap<>();
    private ItemType type;
    private int amount;
    private String targetId;  // für WIN_ZONE


    /**
     * Instantiates a new Item.
     */
    public Item() {
    }

    /**
     * Instantiates a new Item.
     *
     * @param itemType  the item type
     * @param positionX the position x
     * @param positionY the position y
     */
    public Item(ItemType itemType, float positionX, float positionY, String id) {
        this.itemType = itemType;
        this.positionX = positionX;
        this.positionY = positionY;
        this.id = id;
    }

    public Item(ItemType type, int amount) {
        this.type = type;
        this.amount = amount;
    }

    // --- Getter & Setter ---

    /**
     * Gets item type.
     *
     * @return the item type
     */
    public ItemType getItemType() {
        return itemType;
    }

    /**
     * Sets item type.
     *
     * @param itemType the item type
     */
    public void setItemType(ItemType itemType) {
        this.itemType = itemType;
    }

    /**
     * Gets object id.
     *
     * @return the object id
     */
    public String getObjectId() {
        return objectId;
    }

    /**
     * Sets object id.
     *
     * @param objectId the object id
     */
    public void setObjectId(String objectId) {
        this.objectId = objectId;
    }

    /**
     * Gets position x.
     *
     * @return the position x
     */
    public float getPositionX() {
        return positionX;
    }

    /**
     * Sets position x.
     *
     * @param positionX the position x
     */
    public void setPositionX(float positionX) {
        this.positionX = positionX;
    }

    /**
     * Gets position y.
     *
     * @return the position y
     */
    public float getPositionY() {
        return positionY;
    }

    /**
     * Sets position y.
     *
     * @param positionY the position y
     */
    public void setPositionY(float positionY) {
        this.positionY = positionY;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getId() {
        return id;
    }

    /**
     * Gets width.
     *
     * @return the width
     */
    public Float getWidth() {
        return width;
    }

    /**
     * Sets width.
     *
     * @param width the width
     */
    public void setWidth(Float width) {
        this.width = width;
    }

    /**
     * Gets height.
     *
     * @return the height
     */
    public Float getHeight() {
        return height;
    }

    /**
     * Sets height.
     *
     * @param height the height
     */
    public void setHeight(Float height) {
        this.height = height;
    }

    /**
     * Mehrere Ziel‐IDs  @return the target object ids
     */
    public List<String> getTargetObjectIds() {
        return targetObjectIds;
    }

    /**
     * Sets target object ids.
     *
     * @param targetObjectIds the target object ids
     */
    public void setTargetObjectIds(List<String> targetObjectIds) {
        this.targetObjectIds = targetObjectIds;
    }

    /**
     * Convenience: fügt eine einzelne Ziel‐ID hinzu  @param id the id
     */
    public void addTargetObjectId(String id) {
        this.targetObjectIds.add(id);
    }

    /**
     * Entfernt eine Ziel-ID, falls sie vorhanden ist.
     *
     * @param id die zu entfernende Ziel-ID
     */
    public void removeTargetObjectId(String id) {
        this.targetObjectIds.remove(id);
    }

    /**
     * Gets properties.
     *
     * @return the properties
     */
    public Map<String, Object> getProperties() {
        return properties;
    }

    /**
     * Sets properties.
     *
     * @param properties the properties
     */
    public void setProperties(Map<String, Object> properties) {
        this.properties = properties;
    }


    public ItemType getType() {
        return type;
    }

    public void setType(ItemType type) {
        this.type = type;
    }

    public int getAmount() {
        return amount;
    }

    public void setAmount(int amount) {
        this.amount = amount;
    }

    public String getTargetId() {
        return targetId;
    }

    public void setTargetId(String targetId) {
        this.targetId = targetId;
    }


}
