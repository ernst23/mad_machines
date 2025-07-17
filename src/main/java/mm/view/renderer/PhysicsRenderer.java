package mm.view.renderer;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.Image;
import mm.config.PhysicsConfig;
import mm.model.ItemType;
import mm.service.PhysicsFactory;
import mm.service.TextureService;
import org.jbox2d.common.Vec2;
import org.jbox2d.dynamics.Body;

import java.util.EnumMap;
import java.util.List;
import java.util.function.Consumer;

/**
 * Rendert Physics-Bodies auf einen JavaFX-Canvas.
 * <p>
 * PMD-reduzierte Version: Die eigentlichen Shape-Zeichenroutinen liegen in
 * {@link ShapeDrawers}. Dieses Objekt kümmert sich primär um Koordinaten-
 * transformation, Rotation und die Auswahl "Textur vs. Fallback".
 */
public class PhysicsRenderer {

    private final GraphicsContext gc;

    private static final EnumMap<ItemType, Consumer<GraphicsContext>> FALLBACK_DRAWERS =
            new EnumMap<>(ItemType.class);

    static {
        FALLBACK_DRAWERS.put(ItemType.PLANK, ShapeDrawers::drawPlank);
        FALLBACK_DRAWERS.put(ItemType.LOG, ShapeDrawers::drawLog);
        FALLBACK_DRAWERS.put(ItemType.SOCCER_BALL, ShapeDrawers::drawSoccerBall);
        FALLBACK_DRAWERS.put(ItemType.BOWLING_BALL, ShapeDrawers::drawBowlingBall);
        FALLBACK_DRAWERS.put(ItemType.TENNIS_BALL, ShapeDrawers::drawTennisBall);
        FALLBACK_DRAWERS.put(ItemType.BOX, ShapeDrawers::drawBox);
        FALLBACK_DRAWERS.put(ItemType.DOMINO, ShapeDrawers::drawDomino);
        FALLBACK_DRAWERS.put(ItemType.BALLOON, ShapeDrawers::drawBalloon);
        FALLBACK_DRAWERS.put(ItemType.BUCKET, ShapeDrawers::drawBucket);
        FALLBACK_DRAWERS.put(ItemType.WIN_ZONE, ShapeDrawers::drawWinZone);
        FALLBACK_DRAWERS.put(ItemType.NO_PLACE_ZONE, ShapeDrawers::drawNoPlaceZone);
    }


    /**
     * Instantiates a new Physics renderer.
     *
     * @param gc the gc
     */
    public PhysicsRenderer(GraphicsContext gc) {
        this.gc = gc;
    }

    /**
     * Rendert einen einzelnen Physics-Body.
     * <p>
     * Ablauf:
     * <ol>
     *   <li>ItemType holen; bei null abbrechen.</li>
     *   <li>Screen-Koordinaten aus Physikposition berechnen.</li>
     *   <li>save/translate/rotate.</li>
     *   <li>Textur (falls vorhanden) zeichnen; sonst Fallback-Shape.</li>
     * </ol>
     */
    public void render(Body body) {
        ItemType type = PhysicsFactory.getItemType(body);
        if (type == null) {
            return;
        }

        Vec2 position = body.getPosition();
        float angle = body.getAngle();

        double screenX = position.x * PhysicsConfig.PIXELS_PER_METER;
        double screenY = gc.getCanvas().getHeight() - (position.y * PhysicsConfig.PIXELS_PER_METER);

        applyTransformAndRender(type, angle, screenX, screenY);
    }

    /**
     * Führt save/translate/rotate aus und rendert dann Bild oder Fallback.
     */
    private void applyTransformAndRender(ItemType type,
                                         float angle,
                                         double screenX,
                                         double screenY) {

        gc.save();
        gc.translate(screenX, screenY);
        // Originalcode: negative Rotation wg. invertierter Y-Achse
        gc.rotate(Math.toDegrees(-angle));

        Image img = TextureService.getImageOrNull(type);
        if (!tryRenderImage(type, img)) {
            renderFallback(type);
        }

        gc.restore();
    }

    /**
     * Versucht ein Texture-Bild zu zeichnen. Gibt {@code true} zurück, wenn ein Bild
     * vorhanden war und gezeichnet wurde; andernfalls {@code false}, sodass der
     * Aufrufer einen Fallback zeichnen kann.
     * <p>
     * Verhalten wie früher:
     * <ul>
     *   <li>Größe über {@link PhysicsConfig#getItemSize(ItemType)}.</li>
     *   <li>BUCKET: zusätzlicher Y-Offset (-12 px).</li>
     *   <li>Sonst zentriert.</li>
     * </ul>
     */
    private boolean tryRenderImage(ItemType type, Image img) {
        if (img == null) {
            return false;
        }

        List<Float> size = PhysicsConfig.getItemSize(type);
        double width = size.get(0);
        double height = size.get(1);

        if (type == ItemType.BUCKET) {
            gc.drawImage(img, -width / 2, -height / 2 - 12, width, height);
        } else {
            gc.drawImage(img, -width / 2, -height / 2, width, height);
        }
        return true;
    }

    // ---------------------------------------------------------------------
    // Fallback-Rendering via Map -> Consumer
    // (statt großem switch: niedrigere Komplexität)
    // ---------------------------------------------------------------------


    /**
     * Zeichnet das Fallback für einen ItemType ohne Textur.
     * PMD-komplexitätsarm: Lookup in Map statt großer switch.
     */
    private void renderFallback(ItemType type) {
        Consumer<GraphicsContext> drawer = FALLBACK_DRAWERS.get(type);
        if (drawer != null) {
            drawer.accept(gc);
        }
        // Unbekannter Typ -> nichts.
    }
}
