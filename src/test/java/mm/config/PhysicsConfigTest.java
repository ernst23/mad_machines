package mm.config;

import mm.model.ItemType;
import org.jbox2d.common.Vec2;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Unit tests for PhysicsConfig constants and getItemSize().
 */
class PhysicsConfigTest {

    /**
     * Verifies rendering and physics constants.
     */
    @Test
    void testConstants() {
        assertEquals(40.0f, PhysicsConfig.PIXELS_PER_METER,
                "PIXELS_PER_METER muss 40.0f sein");
        assertEquals(600, PhysicsConfig.CANVAS_WIDTH,
                "CANVAS_WIDTH muss 600 sein");
        assertEquals(500, PhysicsConfig.CANVAS_HEIGHT,
                "CANVAS_HEIGHT muss 500 sein");
        assertEquals(new Vec2(0, -9.81f), PhysicsConfig.GRAVITY,
                "GRAVITY muss Vec2(0,-9.81f) sein");
        assertEquals(1.0f / 60.0f, PhysicsConfig.PHYSICS_STEP,
                1e-6, "PHYSICS_STEP falsch");
        assertEquals(8, PhysicsConfig.VELOCITY_ITERATIONS,
                "VELOCITY_ITERATIONS muss 8 sein");
        assertEquals(3, PhysicsConfig.POSITION_ITERATIONS,
                "POSITION_ITERATIONS muss 3 sein");
    }

    /**
     * Verifies getItemSize() for all item types.
     */
    @Test
    void testGetItemSize() {
        float ppm = PhysicsConfig.PIXELS_PER_METER;
        for (ItemType type : ItemType.values()) {
            List<Float> size = PhysicsConfig.getItemSize(type);
            assertNotNull(size, "Size darf nicht null sein");
            assertEquals(2, size.size(), "Size muss zwei Werte liefern");
            float w = size.get(0), h = size.get(1);
            switch (type) {
                case PLANK:
                    assertEquals(PhysicsConfig.PLANK_WIDTH * ppm, w,
                            "PLANK Breite falsch");
                    assertEquals(PhysicsConfig.PLANK_HEIGHT * ppm, h,
                            "PLANK Höhe falsch");
                    break;
                case LOG:
                    assertEquals(PhysicsConfig.LOG_RADIUS * 2 * ppm, w,
                            "LOG Breite falsch");
                    assertEquals(PhysicsConfig.LOG_RADIUS * 2 * ppm, h,
                            "LOG Höhe falsch");
                    break;
                case SOCCER_BALL:
                    assertEquals(PhysicsConfig.SOCCER_BALL_RADIUS * 2 * ppm, w,
                            "SOCCER_BALL Größe falsch");
                    assertEquals(PhysicsConfig.SOCCER_BALL_RADIUS * 2 * ppm, h,
                            "SOCCER_BALL Größe falsch");
                    break;
                case BOWLING_BALL:
                    assertEquals(PhysicsConfig.BOWLING_BALL_RADIUS * 2 * ppm, w,
                            "BOWLING_BALL Größe falsch");
                    assertEquals(PhysicsConfig.BOWLING_BALL_RADIUS * 2 * ppm, h,
                            "BOWLING_BALL Größe falsch");
                    break;
                case TENNIS_BALL:
                    assertEquals(PhysicsConfig.TENNIS_BALL_RADIUS * 2 * ppm, w,
                            "TENNIS_BALL Größe falsch");
                    assertEquals(PhysicsConfig.TENNIS_BALL_RADIUS * 2 * ppm, h,
                            "TENNIS_BALL Größe falsch");
                    break;
                case BOX:
                    assertEquals(PhysicsConfig.BOX_SIZE * ppm, w,
                            "BOX Größe falsch");
                    assertEquals(PhysicsConfig.BOX_SIZE * ppm, h,
                            "BOX Größe falsch");
                    break;
                case DOMINO:
                    assertEquals(PhysicsConfig.DOMINO_WIDTH * ppm, w,
                            "DOMINO Breite falsch");
                    assertEquals(PhysicsConfig.DOMINO_HEIGHT * ppm, h,
                            "DOMINO Höhe falsch");
                    break;
                case BALLOON:
                    assertEquals(PhysicsConfig.BALLOON_RADIUS * 2 * ppm, w,
                            "BALLOON Größe falsch");
                    assertEquals(PhysicsConfig.BALLOON_RADIUS * 2 * ppm, h,
                            "BALLOON Größe falsch");
                    break;
                case BUCKET:
                    assertEquals(PhysicsConfig.BUCKET_WIDTH * ppm, w,
                            "BUCKET Breite falsch");
                    assertEquals(PhysicsConfig.BUCKET_HEIGHT * ppm, h,
                            "BUCKET Höhe falsch");
                    break;
                case WIN_ZONE:
                case NO_PLACE_ZONE:
                    assertEquals(PhysicsConfig.ZONE_SIZE * ppm, w,
                            "ZONE Größe falsch");
                    assertEquals(PhysicsConfig.ZONE_SIZE * ppm, h,
                            "ZONE Größe falsch");
                    break;
            }
        }
    }
}
