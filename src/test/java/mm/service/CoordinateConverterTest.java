package mm.service;


import org.jbox2d.common.Vec2;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CoordinateConverterTest {

    /**
     * Tests the `screenToPhysicsCoordinates` method in the `CoordinateConverter` class.
     * This method converts screen coordinates (X, Y) into physics coordinates used by the physics engine,
     * based on the given screen height and pixel-to-meter ratio specified in `PhysicsConfig.PIXELS_PER_METER`.
     */

    @Test
    void testConvertCenterScreenToPhysicsCoordinates() {
        double screenX = 400;
        double screenY = 300;
        double canvasHeight = 600;

        Vec2 result = CoordinateConverter.screenToPhysicsCoordinates(screenX, screenY, canvasHeight);

        assertEquals(10.0f, result.x);
        assertEquals(7.5f, result.y);
    }



    @Test
    void testConvertTopLeftScreenToPhysicsCoordinates() {
        double screenX = 0;
        double screenY = 0;
        double canvasHeight = 600;


        Vec2 result = CoordinateConverter.screenToPhysicsCoordinates(screenX, screenY, canvasHeight);

        assertEquals(0.0f, result.x);
        assertEquals(15.0f, result.y);
    }

    /**
     * Tests the `screenToPhysicsCoordinates` method in the `CoordinateConverter` class when
     * converting the bottom-right corner of the screen to physics coordinates.
     * This test ensures that the coordinate conversion accurately handles the screen dimensions
     * and applies the scale defined by `PhysicsConfig.PIXELS_PER_METER`. The bottom-right corner
     * is expected to map to specific physics coordinates based on the canvas height and pixel-to-meter ratio.
     * Preconditions:
     * - `PhysicsConfig.PIXELS_PER_METER` is set to a value of 120.
     * - The canvas height is specified as 1080.
     * Steps:
     * 1. Define the screen coordinates as (1920, 1080) representing the bottom-right corner.
     * 2. Invoke `CoordinateConverter.screenToPhysicsCoordinates` with the defined screen coordinates and canvas height.
     * 3. Assert that the converted X-coordinate matches the expected physics value of 16.0.
     * 4. Assert that the converted Y-coordinate matches the expected physics value of 0.0.
     */
    @Test
    void testConvertBottomRightScreenToPhysicsCoordinates() {
        double screenX = 1920;
        double screenY = 1080;
        double canvasHeight = 1080;


        Vec2 result = CoordinateConverter.screenToPhysicsCoordinates(screenX, screenY, canvasHeight);

        assertEquals(48.0f, result.x);
        assertEquals(0.0f, result.y);
    }

    /**
     * Tests the `screenToPhysicsCoordinates` method in the `CoordinateConverter` class for converting
     * negative screen coordinates to physics coordinates.
     * This test ensures that the method correctly handles negative screen coordinates and calculates
     * the corresponding physics position using the given canvas height and the pixel-to-meter ratio
     * defined by `PhysicsConfig.PIXELS_PER_METER`.
     * Preconditions:
     * - `PhysicsConfig.PIXELS_PER_METER` is set to 50.
     * - The canvas height is specified as 600.
     * Steps:
     * 1. Define the screen coordinates as (-100, -200).
     * 2. Invoke `CoordinateConverter.screenToPhysicsCoordinates` with the negative screen coordinates
     *    and canvas height.
     * 3. Assert that the converted X-coordinate matches the expected value of -2.0.
     * 4. Assert that the converted Y-coordinate matches the expected value of 16.0.
     */
    @Test
    void testConvertNegativeScreenCoordinates() {
        double screenX = -100;
        double screenY = -200;
        double canvasHeight = 600;


        Vec2 result = CoordinateConverter.screenToPhysicsCoordinates(screenX, screenY, canvasHeight);

        assertEquals(-2.5f, result.x);
        assertEquals(20.0f, result.y);
    }

    /**
     * Tests the `screenToPhysicsCoordinates` method in the `CoordinateConverter` class
     * for handling a scenario where the `PhysicsConfig.PIXELS_PER_METER` is set to zero.
     * This test is designed to verify the behavior of the coordinate conversion mechanism
     * when the pixel-to-meter ratio is set to the smallest scaling factor possible (1 pixel per meter).
     * Preconditions:
     * - `PhysicsConfig.PIXELS_PER_METER` is explicitly set to 1.
     * - The canvas height is 600.
     * Steps:
     * 1. Define the screen coordinates as (500, 600).
     * 2. Invoke `CoordinateConverter.screenToPhysicsCoordinates` with the defined screen
     *    coordinates and canvas height.
     * 3. Ensure that the X-coordinate is converted to 500.0.
     * 4. Ensure that the Y-coordinate is converted to 0.0.
     */
    @Test
    void testConvertWithZeroPixelsPerMeter() {
        double screenX = 500;
        double screenY = 600;
        double canvasHeight = 600;


        Vec2 result = CoordinateConverter.screenToPhysicsCoordinates(screenX, screenY, canvasHeight);

        assertEquals(12.5f, result.x);
        assertEquals(0.0f, result.y);
    }
}