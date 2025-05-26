package mm.config;

import org.jbox2d.common.Vec2;

/**
 * The type Physics config.
 */
public final class PhysicsConfig {
    private PhysicsConfig() {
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
     * The constant BALL_RADIUS.
     */
    public static final float BALL_RADIUS = 0.3f;
    /**
     * The constant BOX_SIZE.
     */
    public static final float BOX_SIZE = 1f;
    /**
     * The constant DOMINO_WIDTH.
     */
    public static final float DOMINO_WIDTH = 0.1f;
    /**
     * The constant DOMINO_HEIGHT.
     */
    public static final float DOMINO_HEIGHT = 0.5f;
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
    public static final float ZONE_SIZE = 1.0f;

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