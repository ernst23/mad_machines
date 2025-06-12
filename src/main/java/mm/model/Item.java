package mm.model;

/**
 * The Item class represents an object that can exist in a game level with specific
 * properties, dimensions, positions, and associations with other objects.
 * Items are defined by their type and behavior, and they can be configured
 * with additional properties for use in a game logic.
 */
public class Item {
    private ItemType itemType;
    private float positionX;
    private float positionY;
    private double angle; // Neue Property für die Rotation
    private String id;
    private Float width;
    private Float height;
    private String targetId;  // Nur für WIN_ZONE
    private ItemType type;    // Für allowedItems
    private int amount;       // Für allowedItems


    /**
     * Instantiates a new Item.
     */
    public Item() {
    }

    // Konstruktor für normale Items mit Position
    public Item(ItemType itemType, float positionX, float positionY, double angle, String id) {
        this.itemType = itemType;
        this.positionX = positionX;
        this.positionY = positionY;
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
