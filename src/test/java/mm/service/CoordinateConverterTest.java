package mm.service;

import mm.config.PhysicsConfig;
import org.jbox2d.common.Vec2;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit-Tests für die {@link CoordinateConverter}-Klasse.
 */
class CoordinateConverterTest {


    /**
     * Ensures that the utility class {@code CoordinateConverter} cannot be instantiated
     * by verifying that its constructor is private and throws an {@code AssertionError}
     * when invoked.
     *
     * <ul>
     *   <li>Checks if the declared constructor of the class is private.</li>
     *   <li>Attempts to make the constructor accessible and invoke it, expecting an
     *       {@code InvocationTargetException}.</li>
     *   <li>Confirms that the underlying cause of the thrown exception is an
     *       {@code AssertionError} with a specific error message.</li>
     * </ul>
     *
     * @throws Exception if reflection operations fail
     */
    @Test
    void utilityClass_HasPrivateConstructor() throws Exception {
        Constructor<CoordinateConverter> ctor =
                CoordinateConverter.class.getDeclaredConstructor();
        assertFalse(ctor.canAccess(null), "Constructor should be private");
        ctor.setAccessible(true);

        InvocationTargetException thrown =
                assertThrows(InvocationTargetException.class, () -> ctor.newInstance());

        // und nun prüfen wir, dass die Ursache unserer AssertionError ist
        Throwable cause = thrown.getCause();
        assertTrue(cause instanceof AssertionError, "Cause should be AssertionError");
        assertEquals("Cannot instantiate utility class", cause.getMessage());
    }

    /**
     * Wenn Bildschirmkoordinaten exakt den Nullpunkt im Canvas darstellen,
     * muss das Ergebnis (0, canvasHeight) in Physik-Koordinaten 0,0 ergeben.
     */
    @Test
    void testScreenToPhysicsCoordinates_AtOrigin() {
        double canvasH = 500.0;
        Vec2 result = CoordinateConverter.screenToPhysicsCoordinates(0, canvasH, canvasH);
        assertAll("Origin",
                () -> assertEquals(0f, result.x, 1e-6f),
                () -> assertEquals(0f, result.y, 1e-6f)
        );
    }

    /**
     * Prüft die Umrechnung eines beliebigen Punkts in der Canvas-Mitte.
     */
    @Test
    void testScreenToPhysicsCoordinates_InMiddle() {
        double canvasH = 400.0;
        double screenX = PhysicsConfig.PIXELS_PER_METER * 2;   // 2 Meter
        double screenY = canvasH - (PhysicsConfig.PIXELS_PER_METER * 3); // 3 Meter
        Vec2 result = CoordinateConverter.screenToPhysicsCoordinates(screenX, screenY, canvasH);

        assertAll("Middle",
                () -> assertEquals(2f, result.x, 1e-6f, "X muss 2 Meter sein"),
                () -> assertEquals(3f, result.y, 1e-6f, "Y muss 3 Meter sein")
        );
    }

    /**
     * Testet mit Bildschirmkoordinaten außerhalb des Canvas (negativ),
     * um sicherzustellen, dass die Formel auch dort konsistent bleibt.
     */
    @Test
    void testScreenToPhysicsCoordinates_NegativeValues() {
        double canvasH = 300.0;
        Vec2 result = CoordinateConverter.screenToPhysicsCoordinates(-40.0, -20.0, canvasH);
        // -40px → -1m, -20px unterhalb → (300 - (-20)) = 320px → 8m
        assertAll("Negative",
                () -> assertEquals(-1f, result.x, 1e-6f),
                () -> assertEquals((float) (320 / PhysicsConfig.PIXELS_PER_METER), result.y, 1e-6f)
        );
    }

    /**
     * Prüft, dass bei canvasHeight == 0 die Y-Umrechnung sinnvoll erfolgt.
     */
    @Test
    void testScreenToPhysicsCoordinates_ZeroCanvasHeight() {
        Vec2 result = CoordinateConverter.screenToPhysicsCoordinates(50.0, 25.0, 0.0);
        // physicsX = 50/40 = 1.25, physicsY = (0 - 25)/40 = -0.625
        assertAll("ZeroHeight",
                () -> assertEquals(50f / PhysicsConfig.PIXELS_PER_METER, result.x, 1e-6f),
                () -> assertEquals(-25f / PhysicsConfig.PIXELS_PER_METER, result.y, 1e-6f)
        );
    }
}
