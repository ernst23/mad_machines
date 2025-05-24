package mm.model;

/**
 * Represents the various types of items that can exist within the game. Each type
 * defines specific characteristics and behaviors applicable to the associated items.
 *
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
    PLANK,          // static, long, thin, immovable, orientation matters
    LOG,            // static, round, immovable
    BALL,           // default, bouncy, heavy
    BOX,            // square, moveable
    DOMINO,         // rectangular, moveable
    BALLOON,        // floats up
    BUCKET,         // bucket, moveable, can hold a ball
    NO_PLACE_ZONE,  // allows no placement of Items by the player in this zone
    WIN_ZONE;       // defined objects must land in this zone to win the level
}