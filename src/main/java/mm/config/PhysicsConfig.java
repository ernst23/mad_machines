package mm.config;

import mm.model.ItemType;
import org.jbox2d.common.Vec2;

import java.util.List;

/**
 * The {@code PhysicsConfig} class provides configuration constants and utility
 * methods related to physics and rendering within a game environment. This class
 * is designed to define essential parameters such as dimensions, physics step sizes,
 * and other constants required for accurate and consistent simulation and rendering.
 * It also includes utility methods to query specific configuration details.
 * <p>
 * This class cannot be instantiated.
 */
public final class PhysicsConfig {
    private PhysicsConfig() {
    }

    /**
     * Retrieves the size dimensions (width and height) of a specified item type.
     * The size is calculated based on the physical characteristics of the item
     * type and is converted to pixel units using the game's configuration settings.
     *
     * @param type the {@code ItemType} for which the size is to be determined
     * @return a {@code List<Float>} containing the width and height of the item, in pixels
     */
    public static List<Float> getItemSize(ItemType type) {
        if (type == null) return null;
        float width = 0;
        float height = 0;

        switch (type) {
            case PLANK:
                width = PLANK_WIDTH * PIXELS_PER_METER;
                height = PLANK_HEIGHT * PIXELS_PER_METER;
                break;
            case LOG:
                width = height = LOG_RADIUS * 2 * PIXELS_PER_METER;
                break;
            case SOCCER_BALL:
                width = height = SOCCER_BALL_RADIUS * 2 * PIXELS_PER_METER;
                break;
            case BOWLING_BALL:
                width = height = BOWLING_BALL_RADIUS * 2 * PIXELS_PER_METER;
                break;
            case TENNIS_BALL:
                width = height = TENNIS_BALL_RADIUS * 2 * PIXELS_PER_METER;
                break;
            case BOX:
                width = height = BOX_SIZE * PIXELS_PER_METER;
                break;
            case DOMINO:
                width = DOMINO_WIDTH * PIXELS_PER_METER;
                height = DOMINO_HEIGHT * PIXELS_PER_METER;
                break;
            case BALLOON:
                width = height = BALLOON_RADIUS * 2 * PIXELS_PER_METER;
                break;
            case BUCKET:
                width = BUCKET_WIDTH * PIXELS_PER_METER;
                height = BUCKET_HEIGHT * PIXELS_PER_METER;
                break;
            case WIN_ZONE:
            case NO_PLACE_ZONE:
                width = height = ZONE_SIZE * PIXELS_PER_METER;
                break;
        }

        List<Float> size = new java.util.ArrayList<>();
        size.add(width);
        size.add(height);

        return size;
    }

    /**
     * The constant PIXELS_PER_METER.
     */
// Rendering-Konstanten
    public static final float PIXELS_PER_METER = 40.0f;
    /**
     * The constant CANVAS_WIDTH.
     */
    public static final int CANVAS_WIDTH = 600;
    /**
     * The constant CANVAS_HEIGHT.
     */
    public static final int CANVAS_HEIGHT = 500;

    /**
     * The constant GRAVITY.
     */
// Physik-Konstanten
    public static final Vec2 GRAVITY = new Vec2(0, -9.81f);
    /**
     * The constant PHYSICS_STEP.
     */
    public static final float PHYSICS_STEP = 1.0f / 60.0f;
    /**
     * The constant VELOCITY_ITERATIONS.
     */
    public static final int VELOCITY_ITERATIONS = 8;
    /**
     * The constant POSITION_ITERATIONS.
     */
    public static final int POSITION_ITERATIONS = 3;

    /**
     * The constant PLANK_WIDTH.
     */
// Objekt-Dimensionen (in Metern!)
    // Ball sizes (in meters)
    public static final float TENNIS_BALL_RADIUS = 0.15f;
    public static final float SOCCER_BALL_RADIUS = 0.3f;
    public static final float BOWLING_BALL_RADIUS = 0.4f;

    public static final float PLANK_WIDTH = 1.5f;
    /**
     * The constant PLANK_HEIGHT.
     */
    public static final float PLANK_HEIGHT = 0.2f;
    /**
     * The constant LOG_RADIUS.
     */
    public static final float LOG_RADIUS = 0.2f;
    /**
     * The constant BOX_SIZE.
     */
    public static final float BOX_SIZE = 1f;
    /**
     * The constant DOMINO_WIDTH.
     */
    public static final float DOMINO_WIDTH = 0.2f;
    /**
     * The constant DOMINO_HEIGHT.
     */
    public static final float DOMINO_HEIGHT = 0.8f;
    /**
     * The constant BALLOON_RADIUS.
     */
    public static final float BALLOON_RADIUS = 0.4f;
    /**
     * The constant BUCKET_WIDTH.
     */
    public static final float BUCKET_WIDTH = 1.2f;
    /**
     * The constant BUCKET_HEIGHT.
     */
    public static final float BUCKET_HEIGHT = 0.8f;
    /**
     * The constant BUCKET_WALL_THICKNESS.
     */
    public static final float BUCKET_WALL_THICKNESS = 0.1f;
    /**
     * The constant ZONE_SIZE.
     */
    public static final float ZONE_SIZE = 2.0f;

    /**
     * The constant GROUND_HEIGHT.
     */
// Boden-Konstanten
    public static final float GROUND_HEIGHT = 0.2f;
    /**
     * The constant GROUND_Y_POSITION.
     */
    public static final float GROUND_Y_POSITION = 0.1f;
}