package mm.service;

import mm.config.PhysicsConfig;
import org.jbox2d.common.Vec2;

/**
 * Dienstklasse zur Umrechnung zwischen Bildschirm- und Physik-Koordinaten.
 * Diese Klasse stellt Hilfsmethoden bereit, um die Koordinatentransformation
 * zwischen dem Bildschirmkoordinatensystem und dem Physiksimulationskoordinatensystem
 * durchzuführen.
 */
public class CoordinateConverter {

    /**
     * Konvertiert Bildschirmkoordinaten in Physik-Weltkoordinaten.
     *
     * @param screenX      X-Koordinate auf dem Bildschirm
     * @param screenY      Y-Koordinate auf dem Bildschirm
     * @param canvasHeight Höhe des Canvas für Y-Koordinaten-Umrechnung
     * @return Vec2 mit den Physik-Weltkoordinaten
     */
    public static Vec2 screenToPhysicsCoordinates(double screenX, double screenY, double canvasHeight) {
        float physicsX = (float) (screenX / PhysicsConfig.PIXELS_PER_METER);
        float physicsY = (float) ((canvasHeight - screenY) / PhysicsConfig.PIXELS_PER_METER);
        return new Vec2(physicsX, physicsY);
    }

    /**
     * Konvertiert Physik-Weltkoordinaten in Bildschirmkoordinaten.
     *
     * @param physicsX     X-Koordinate in der Physik-Welt
     * @param physicsY     Y-Koordinate in der Physik-Welt
     * @param canvasHeight Höhe des Canvas für Y-Koordinaten-Umrechnung
     * @return Vec2 mit den Bildschirmkoordinaten
     */
    public static Vec2 physicsToScreenCoordinates(float physicsX, float physicsY, double canvasHeight) {
        double screenX = physicsX * PhysicsConfig.PIXELS_PER_METER;
        double screenY = canvasHeight - (physicsY * PhysicsConfig.PIXELS_PER_METER);
        return new Vec2((float) screenX, (float) screenY);
    }
}