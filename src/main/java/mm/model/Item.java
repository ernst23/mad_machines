package mm.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * The Item class represents an object that can exist in a game level with specific
 * properties, dimensions, positions, and associations with other objects.
 * Items are defined by their type and behavior, and they can be configured
 * with additional properties for use in a game logic.
 */
public class Item {
    private float x;
    private float y;
    private double angle;     // Neue Property für die Rotation
    @JsonProperty("type")
    private ItemType type;
    private String id;
    private int amount;       // Für allowedItems (vom User platzierbar)

    @JsonProperty("isMutable")
    private boolean isMutable = true; // Standardmäßig modifizierbar

    @JsonIgnore
    private Float width;
    @JsonIgnore
    private Float height;
    private String targetId;  // Nur für WIN_ZONE

    /**
     * Instantiates a new Item.
     */
    public Item() {
    }

    // Konstruktor für normale Items mit Position
    public Item(ItemType type, float x, float y, double angle, String id) {
        this.type = type;
        this.x = x;
        this.y = y;
        this.angle = angle;
        this.id = id;
    }

    // Konstruktor für allowedItems
    public Item(ItemType type, int amount) {
        this.type = type;
        this.amount = amount;
    }

    // Konstruktor für WIN_ZONE
    public Item(ItemType type, float x, float y, double angle, String id, String targetId) {
        this(type, x, y, angle, id);
        this.targetId = targetId;
    }


    // --- Getter & Setter ---
    public double getAngle() {
        return angle;
    }

    public void setAngle(double angle) {
        this.angle = angle;
    }

    /**
     * Gets position x.
     *
     * @return the position x
     */
    public float getX() {
        return x;
    }

    /**
     * Sets position x.
     *
     * @param x the position x
     */
    public void setX(float x) {
        this.x = x;
    }

    /**
     * Gets position y.
     *
     * @return the position y
     */
    public float getY() {
        return y;
    }

    /**
     * Sets position y.
     *
     * @param y the position y
     */
    public void setY(float y) {
        this.y = y;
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

    @JsonProperty("type")
    public ItemType getType() {
        return type;
    }

    @JsonProperty("type")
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

    @JsonProperty("isMutable")
    public boolean isMutable() {
        return isMutable;
    }

    @JsonProperty("isMutable")
    public void setIsMutable(boolean isMutable) {
        this.isMutable = isMutable;
    }

}
