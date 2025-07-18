package mm.config;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Unit tests for GameConfig constants.
 */
class GameConfigTest {

    /**
     * Verifies time-related constants and their computations.
     */
    @Test
    void testTimeConstants() {
        assertEquals(10000, GameConfig.MAX_SIMULATION_TIME,
                "MAX_SIMULATION_TIME muss 10000 ms sein");
        assertEquals(1000, GameConfig.REST_DURATION,
                "REST_DURATION muss 1000 ms sein");
        assertEquals(120.0, GameConfig.TARGET_FPS,
                "TARGET_FPS muss 120.0 sein");
        double expectedFrameTime = 1_000_000_000.0 / 120.0;
        assertEquals(expectedFrameTime, GameConfig.TARGET_TIME_PER_FRAME,
                1e-6, "TARGET_TIME_PER_FRAME falsch berechnet");
    }

    /**
     * Verifies physics-related thresholds and multipliers.
     */
    @Test
    void testPhysicsConstants() {
        assertEquals(0.5f, GameConfig.COLLISION_TOLERANCE,
                "COLLISION_TOLERANCE muss 0.5f sein");
        assertEquals(1.5f, GameConfig.BALLOON_FORCE_MULTIPLIER,
                "BALLOON_FORCE_MULTIPLIER muss 1.5f sein");
        assertEquals(0.0024999999441206455, GameConfig.WORLD_REST_LINEAR_THRESHOLD,
                "WORLD_REST_LINEAR_THRESHOLD muss 0.0025 sein");
        assertEquals(0.08726646f, GameConfig.WORLD_REST_ANGULAR_THRESHOLD,
                "WORLD_REST_ANGULAR_THRESHOLD muss 0.01f sein");
    }
}
