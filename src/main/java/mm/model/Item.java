package mm.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;

/**
 * The {@code Item} class represents a versatile and configurable object with properties
 * such as position, rotation, type, and mutability. This class is designed to support
 * serialization and deserialization via the Jackson library and adheres to JavaBean conventions.
 * <p>
 * Instances of this class can represent items with optional dimensions, target identifiers,
 * and associated amounts. The class provides constructors for various configurations
 * and supports the customization of its attributes through getter and setter methods.
 * <p>
 * Key Features:
 * - JSON property ordering and inclusion is managed with Jackson annotations.
 * - Supports cloning to create copies of an {@code Item}.
 * - Mutability can be toggled for each {@code Item}.
 * <p>
 * Note:
 * - Suppresses certain PMD rules due to the specific design choices including:
 * - AvoidDuplicateLiterals: JSON property names are repeated for readability and consistency.
 * - AvoidFieldNameMatchingMethodName: Required to conform with JavaBean naming conventions.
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
/*
 * PMD-Suppressions:
 * - AvoidDuplicateLiterals: JSON-Property-Namen ("type", "isMutable" etc.) müssen mehrfach
 *   in Annotationen & Code auftauchen; Extraktion in Konstanten würde Jackson-Annotationen
 *   verkomplizieren und Lesbarkeit mindern.
 * - AvoidFieldNameMatchingMethodName: JavaBean-/Jackson-Konvention verlangt Feldname isMutable
 *   + Getter isMutable(); Umbenennen bricht Serialisierung & bestehende Tests.
 */
@SuppressWarnings({
        "PMD.AvoidDuplicateLiterals",
        "PMD.AvoidFieldNameMatchingMethodName"
})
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
     * <p>
     * Dieser Konstruktor wird von Controllers, Deserializer und Tests genutzt, um ein
     * voll spezifiziertes Item (Position, Rotation, Identität) anzulegen. Die Parameter
     * sind semantisch unabhängig; ein zusätzlicher Builder würde nur Rauschen erzeugen.
     * <p>
     * **PMD-Hinweis:** Längere Parameterliste ist hier akzeptiert, da das Objekt ein
     * reines Daten‑POJO ist und häufig in Performance‑Hotpaths (Level‑Laden) erzeugt wird.
     */
    @SuppressWarnings("PMD.ExcessiveParameterList")
    // Daten-POJO: direkter ctor schneller/lesbarer als Builder; Signatur wird breit genutzt (Tests!).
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
     * Wird insbesondere für {@link ItemType#WIN_ZONE} verwendet, um ein Zielobjekt zu verknüpfen.
     * <p>
     * **PMD-Hinweis:** Parameterliste unvermeidbar (Erweiterung des Haupt‑Konstruktors um targetId);
     * Refactor zu Builder würde bestehende JSON‑Flows und Tests brechen.
     */
    @SuppressWarnings("PMD.ExcessiveParameterList") // Erweiterter Daten-ctor (WIN_ZONE target); bewusst beibehalten.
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
        cloned.setIsMutable(this.isMutable()); // statt setMutable()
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
