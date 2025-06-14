package mm.model;

/**
 * The ItemType enum defines various types of items that can exist within a game level.
 * Each item type is associated with specific characteristics and behavior, which
 * can influence how it interacts within the game environment.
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
    SOCCER_BALL,    // medium size, medium bounce, medium weight
    BOWLING_BALL,   // large size, low bounce, very heavy
    TENNIS_BALL,    // small size, high bounce, light weight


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