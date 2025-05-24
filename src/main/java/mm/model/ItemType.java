package mm.model;

/**
 * Represents the various types of items that can exist within the game. Each type
 * defines specific characteristics and behaviors applicable to the associated items.
 * <p>
 * Enum constants include:
 * - PLANK: Represents a static, long, thin, immovable object where orientation matters.
 * - LOG: Represents a static, round, immovable object.
 * - BALL: Represents a default, bouncy, and heavy object.
 * - BOX: Represents a square and moveable object.
 * - DOMINO: Represents a rectangular and moveable object.
 * - BALLOON: Represents an object that floats upward.
 * - BUCKET: Represents a moveable bucket that can hold a ball.
 * - NO_PLACE_ZONE: Defines a zone where item placement by the player is not allowed.
 * - WIN_ZONE: Defines the zone where specific objects must land to win the game level.
 */
public enum ItemType {
    /**
     * Plank item type.
     */
    PLANK,          // static, long, thin, immovable, orientation matters
    /**
     * Log item type.
     */
    LOG,            // static, round, immovable
    /**
     * Ball item type.
     */
    BALL,           // default, bouncy, heavy
    /**
     * Box item type.
     */
    BOX,            // square, moveable
    /**
     * Domino item type.
     */
    DOMINO,         // rectangular, moveable
    /**
     * Balloon item type.
     */
    BALLOON,        // floats up
    /**
     * Bucket item type.
     */
    BUCKET,         // bucket, moveable, can hold a ball
    /**
     * No place zone item type.
     */
    NO_PLACE_ZONE,  // allows no placement of Items by the player in this zone
    /**
     * Win zone item type.
     */
    WIN_ZONE;       // defined objects must land in this zone to win the level
}