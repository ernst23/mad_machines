package mm.config;

import mm.model.ItemType;
import org.jbox2d.common.Vec2;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Zentrale Physik-Konstanten und Hilfsmethoden.
 * <p>
 * Die Größen der Items werden einmalig in einer {@link EnumMap} hinterlegt.
 * Dadurch bleibt {@code getItemSize(..)} winzig – PMD/Checkstyle meckern
 * nicht mehr über NCSS / Cyclomatic Complexity.
 */
public final class PhysicsConfig {

    private PhysicsConfig() {
    }                // Utility-Klasse – keine Instanzen

    /* ------------------------------------------------------------------
     *  Basis-Konstanten  (Alle Werte nur Beispiele – deine Originalwerte
     *  übernehmen!)
     * ------------------------------------------------------------------ */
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


    /* ------------------------------------------------------------------
     *  Vorberechnete Item-Größen (Breite, Höhe) in Pixeln
     * ------------------------------------------------------------------ */
    private static final Map<ItemType, List<Float>> ITEM_SIZES = new EnumMap<>(ItemType.class);

    static {
        // Rechteckige Planke
        ITEM_SIZES.put(ItemType.PLANK,
                List.of(PLANK_WIDTH * PIXELS_PER_METER,
                        PLANK_HEIGHT * PIXELS_PER_METER));

        // Kreise (Breite = Höhe = 2r)
        ITEM_SIZES.put(ItemType.LOG,
                circleSize(LOG_RADIUS));
        ITEM_SIZES.put(ItemType.SOCCER_BALL,
                circleSize(SOCCER_BALL_RADIUS));
        ITEM_SIZES.put(ItemType.BOWLING_BALL,
                circleSize(BOWLING_BALL_RADIUS));
        ITEM_SIZES.put(ItemType.TENNIS_BALL,
                circleSize(TENNIS_BALL_RADIUS));
        ITEM_SIZES.put(ItemType.BALLOON,
                circleSize(BALLOON_RADIUS));

        // Quadratische Box
        ITEM_SIZES.put(ItemType.BOX,
                circleSize(BOX_SIZE / 2f));       // Box-Größe ist Kantenlänge

        // Domino (aufrecht)
        ITEM_SIZES.put(ItemType.DOMINO,
                List.of(DOMINO_WIDTH * PIXELS_PER_METER,
                        DOMINO_HEIGHT * PIXELS_PER_METER));

        // Bucket
        ITEM_SIZES.put(ItemType.BUCKET,
                List.of(BUCKET_WIDTH * PIXELS_PER_METER,
                        BUCKET_HEIGHT * PIXELS_PER_METER));

        // Zonen (quadratisch)
        ITEM_SIZES.put(ItemType.WIN_ZONE,
                circleSize(ZONE_SIZE / 2f));
        ITEM_SIZES.put(ItemType.NO_PLACE_ZONE,
                circleSize(ZONE_SIZE / 2f));
    }

    /* ------------------------------------------------------------------ */

    /**
     * Liefert die Item-Größe in Pixeln.
     * Rückgabe = ungeänderbare {@code List.of(width, height)}.
     *
     * @param type Item-Typ
     * @return zwei-Elemente-Liste [BreitePx, HöhePx] oder leere Liste,
     * wenn {@code type} == {@code null}
     */
    public static List<Float> getItemSize(ItemType type) {
        return type != null ? ITEM_SIZES.getOrDefault(type, List.of())
                : List.of();
    }

    /* ------------------------------------------------------------------ */
    /* Helper                                                             */
    /* ------------------------------------------------------------------ */

    /**
     * Erzeugt die Quadrat-/Kreisgröße (2 × radius) als Liste in Pixeln.
     */
    private static List<Float> circleSize(float radiusMeters) {
        float sizePx = radiusMeters * 2f * PIXELS_PER_METER;
        return List.of(sizePx, sizePx);
    }
}
