package mm.config;

import org.jbox2d.common.Vec2;

public final class PhysicsConfig {
    private PhysicsConfig() {
    }

    // Rendering-Konstanten
    public static final float PIXELS_PER_METER = 40.0f;
    public static final int CANVAS_WIDTH = 600;
    public static final int CANVAS_HEIGHT = 500;

    // Physik-Konstanten
    public static final Vec2 GRAVITY = new Vec2(0, -9.81f);
    public static final float PHYSICS_STEP = 1.0f / 60.0f;
    public static final int VELOCITY_ITERATIONS = 8;
    public static final int POSITION_ITERATIONS = 3;

    // Objekt-Dimensionen (in Metern!)
    public static final float PLANK_WIDTH = 1.5f;
    public static final float PLANK_HEIGHT = 0.2f;
    public static final float LOG_RADIUS = 0.2f;
    public static final float BALL_RADIUS = 0.5f;
    public static final float BOX_SIZE = 1f;
    public static final float DOMINO_WIDTH = 0.1f;
    public static final float DOMINO_HEIGHT = 0.5f;
    public static final float BALLOON_RADIUS = 0.4f;
    public static final float BUCKET_WIDTH = 1.2f;
    public static final float BUCKET_HEIGHT = 0.8f;
    public static final float BUCKET_WALL_THICKNESS = 0.1f;
    public static final float ZONE_SIZE = 1.0f;

    // Boden-Konstanten
    public static final float GROUND_HEIGHT = 0.2f;
    public static final float GROUND_Y_POSITION = 0.1f;
}