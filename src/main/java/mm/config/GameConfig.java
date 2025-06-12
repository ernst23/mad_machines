package mm.config;

/**
 * Spielspezifische Konfigurationswerte
 */
public class GameConfig {
    // Simulations-Zeiten
    public static final long MAX_SIMULATION_TIME = 10_000; // 10 Sekunden
    public static final long REST_DURATION = 1000; // 1 Sekunde Ruhezeit

    // FPS Einstellungen
    public static final double TARGET_FPS = 120.0;
    public static final double TARGET_TIME_PER_FRAME = 1000000000.0 / TARGET_FPS;

    // Toleranz für Kollisionserkennung
    public static final float COLLISION_TOLERANCE = 0.5f;

    // Kraft-Multiplikatoren
    public static final float BALLOON_FORCE_MULTIPLIER = 1.5f;

    // Weltbewegung-Schwellenwerte
    public static final float WORLD_REST_LINEAR_THRESHOLD = 0.01f;
    public static final float WORLD_REST_ANGULAR_THRESHOLD = 0.01f;
}