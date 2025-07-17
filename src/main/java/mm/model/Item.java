package mm.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;

/**
 * The Item class represents an object that can exist in a game level with specific
 * properties, dimensions, positions, and associations with other objects.
 * Items are defined by their type and behavior, and they can be configured
 * with additional properties for use in a game logic.
 */
@JsonPropertyOrder({
        "type",
        "targetId",
        "id",
        "x",
        "y",
        "angle",
        "isMutable",
        "amount"
})
@JsonInclude(JsonInclude.Include.NON_DEFAULT)
public class Item {
    @JsonProperty("type")
    private ItemType type;
    private String id;
    private float x;
    private float y;
    @JsonProperty("angle")
    private double angle;     // Neue Property für die Rotation
    @JsonProperty("isMutable")
    private boolean isMutable = true; // Standardmäßig modifizierbar
    @JsonIgnore
    private Float width;
    @JsonIgnore
    private Float height;
    private int amount;       // Für allowedItems (vom User platzierbar)
    private String targetId;  // Nur für WIN_ZONE

    /**
     * Instantiates a new Item.
     */
    public Item() {
    }

    /**
     * Constructs a new Item object with the specified parameters.
     *
     * @param type  the type of the item, represented as an ItemType enum
     * @param x     the x-coordinate position of the item
     * @param y     the y-coordinate position of the item
     * @param angle the rotational angle of the item, in degrees
     * @param id    the unique identifier for the item
     */
    public Item(ItemType type, float x, float y, double angle, String id) {
        this.type = type;
        this.x = x;
        this.y = y;
        this.angle = angle;
        this.id = id;
    }

    /**
     * Constructs a new Item object with the specified type and amount.
     *
     * @param type   the type of the item, represented as an ItemType enum
     * @param amount the quantity of the item
     */
    public Item(ItemType type, int amount) {
        this.type = type;
        this.amount = amount;
    }

    /**
     * Constructs a new Item object with the specified parameters, including a target identifier.
     *
     * @param type     the type of the item, represented as an ItemType enum
     * @param x        the x-coordinate position of the item
     * @param y        the y-coordinate position of the item
     * @param angle    the rotational angle of the item, in degrees
     * @param id       the unique identifier for the item
     * @param targetId the identifier of the target associated with the item
     */
    public Item(ItemType type, float x, float y, double angle, String id, String targetId) {
        this(type, x, y, angle, id);
        this.targetId = targetId;
    }


    // --- Getter & Setter ---

    /**
     * Retrieves the rotational angle of the item in degrees.
     *
     * @return the rotational angle of the item as a double
     */
    public double getAngle() {
        return angle;
    }

    /**
     * Sets the rotational angle of the item in degrees.
     *
     * @param angle the rotational angle to set, specified in degrees
     */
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

    /**
     * Sets the unique identifier for the item.
     *
     * @param id the unique identifier for the item
     */
    public void setId(String id) {
        this.id = id;
    }

    /**
     * Retrieves the unique identifier for the item.
     *
     * @return the unique identifier of the item as a String
     */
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
     * Retrieves the type of the item.
     *
     * @return the type of the item as an ItemType enum
     */
    @JsonProperty("type")
    public ItemType getType() {
        return type;
    }

    /**
     * Sets the type of the item.
     *
     * @param type the type of the item, represented as an {@code ItemType} enum
     */
    @JsonProperty("type")
    public void setType(ItemType type) {
        this.type = type;
    }

    /**
     * Retrieves the amount associated with the item.
     *
     * @return the amount of the item as an integer
     */
    public int getAmount() {
        return amount;
    }

    /**
     * Updates the amount value associated with the item.
     *
     * @param amount the new value to set for the amount
     */
    public void setAmount(int amount) {
        this.amount = amount;
    }

    /**
     * Retrieves the identifier of the target associated with the item.
     *
     * @return the target identifier as a String
     */
    public String getTargetId() {
        return targetId;
    }

    /**
     * Sets the identifier of the target associated with the item.
     *
     * @param targetId the target identifier to associate with this item
     */
    public void setTargetId(String targetId) {
        this.targetId = targetId;
    }

    /**
     * Determines whether the item is mutable.
     *
     * @return true if the item is mutable; false otherwise
     */
    @JsonProperty("isMutable")
    public boolean isMutable() {
        return isMutable;
    }

    /**
     * Sets whether the item is mutable or not.
     *
     * @param isMutable true to indicate the item is mutable; false otherwise
     */
    @JsonProperty("isMutable")
    public void setIsMutable(boolean isMutable) {
        this.isMutable = isMutable;
    }

    /**
     * Creates and returns a clone of the current Item object.
     * The cloned object will have the same type, position, angle,
     * unique identifier, and mutability state as the original Item.
     *
     * @return a new {@code Item} object that is a copy of the current Item
     */
    public Item cloneItem() {
        Item cloned = new Item(this.getType(), this.getX(), this.getY(), this.getAngle(), this.getId());
        cloned.setMutable(this.isMutable());
        return cloned;
    }

    /**
     * Sets whether the item is mutable.
     *
     * @param mutable true to mark the item as mutable, false to mark it as immutable
     */
    public void setMutable(boolean mutable) {
        this.isMutable = mutable;
    }


}
