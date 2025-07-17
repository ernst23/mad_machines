package mm.view.renderer;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import mm.config.PhysicsConfig;

/**
 * Sammlung statischer Zeichenroutinen für einfache Fallback-Renderings
 * (wenn keine Textur verfügbar ist).
 * <p>
 * Alle Methoden entsprechen inhaltlich den früheren privaten draw*-Methoden
 * aus {@link PhysicsRenderer} – 1:1 übertragen, damit visuelles Ergebnis
 * unverändert bleibt.
 */
final class ShapeDrawers {

    private ShapeDrawers() {
        // util
    }

    static void drawPlank(GraphicsContext gc) {
        double w = PhysicsConfig.PLANK_WIDTH * PhysicsConfig.PIXELS_PER_METER;
        double h = PhysicsConfig.PLANK_HEIGHT * PhysicsConfig.PIXELS_PER_METER;
        gc.setFill(Color.BROWN);
        gc.setStroke(Color.BLACK);
        gc.fillRect(-w / 2, -h / 2, w, h);
        gc.strokeRect(-w / 2, -h / 2, w, h);
    }

    static void drawLog(GraphicsContext gc) {
        double r = PhysicsConfig.LOG_RADIUS * PhysicsConfig.PIXELS_PER_METER;
        gc.setFill(Color.SADDLEBROWN);
        gc.fillOval(-r, -r, r * 2, r * 2);
        gc.strokeOval(-r, -r, r * 2, r * 2);
    }

    static void drawSoccerBall(GraphicsContext gc) {
        double r = PhysicsConfig.SOCCER_BALL_RADIUS * PhysicsConfig.PIXELS_PER_METER;
        gc.setFill(Color.WHITE);
        gc.setStroke(Color.BLACK);
        gc.fillOval(-r, -r, r * 2, r * 2);
        gc.strokeOval(-r, -r, r * 2, r * 2);
        gc.setFill(Color.BLACK);
        double p = r * 0.4;
        gc.fillPolygon(
                new double[]{0, p, 0, -p},
                new double[]{-p, 0, p, 0},
                4
        );
    }

    static void drawBowlingBall(GraphicsContext gc) {
        double r = PhysicsConfig.BOWLING_BALL_RADIUS * PhysicsConfig.PIXELS_PER_METER;
        gc.setFill(Color.rgb(30, 30, 30));
        gc.setStroke(Color.BLACK);
        gc.fillOval(-r, -r, r * 2, r * 2);
        gc.strokeOval(-r, -r, r * 2, r * 2);
        gc.setFill(Color.BLACK);
        double hole = r * 0.2;
        gc.fillOval(-hole * 2, -hole * 0.5, hole, hole);
        gc.fillOval(-hole * 0.5, -hole * 0.5, hole, hole);
        gc.fillOval(hole, -hole * 0.5, hole, hole);
    }

    static void drawTennisBall(GraphicsContext gc) {
        double r = PhysicsConfig.TENNIS_BALL_RADIUS * PhysicsConfig.PIXELS_PER_METER;
        gc.setFill(Color.YELLOWGREEN);
        gc.fillOval(-r, -r, r * 2, r * 2);
        gc.setStroke(Color.WHITE);
        gc.strokeOval(-r, -r, r * 2, r * 2);
        gc.setStroke(Color.WHITE);
        gc.setLineWidth(2);
        gc.beginPath();
        gc.moveTo(-r * 0.7, 0);
        gc.quadraticCurveTo(0, r, r * 0.7, 0);
        gc.quadraticCurveTo(0, -r, -r * 0.7, 0);
        gc.stroke();
        gc.setLineWidth(1);
    }

    static void drawBox(GraphicsContext gc) {
        double s = PhysicsConfig.BOX_SIZE * PhysicsConfig.PIXELS_PER_METER;
        gc.setFill(Color.ORANGE);
        gc.setStroke(Color.DARKORANGE);
        gc.fillRect(-s / 2, -s / 2, s, s);
        gc.strokeRect(-s / 2, -s / 2, s, s);
    }

    static void drawDomino(GraphicsContext gc) {
        double w = PhysicsConfig.DOMINO_WIDTH * PhysicsConfig.PIXELS_PER_METER;
        double h = PhysicsConfig.DOMINO_HEIGHT * PhysicsConfig.PIXELS_PER_METER;
        gc.setFill(Color.BLACK);
        gc.fillRect(-w / 2, -h / 2, w, h);
        gc.setFill(Color.WHITE);
        double d = w * 0.15;
        gc.fillOval(-d / 2, -d / 2, d, d); // Mitte
        gc.fillOval(-w / 3, -h / 3, d, d);
        gc.fillOval(w / 3 - d, -h / 3, d, d);
        gc.fillOval(-w / 3, h / 3 - d, d, d);
        gc.fillOval(w / 3 - d, h / 3 - d, d, d);
        gc.setStroke(Color.WHITE);
        gc.setLineWidth(1);
        gc.strokeRect(-w / 2, -h / 2, w, h);
    }

    static void drawBalloon(GraphicsContext gc) {
        double r = PhysicsConfig.BALLOON_RADIUS * PhysicsConfig.PIXELS_PER_METER;
        gc.setStroke(Color.BLACK);
        gc.strokeLine(0, r, 0, r * 1.5);
        gc.setFill(Color.LIGHTBLUE);
        gc.setStroke(Color.BLUE);
        gc.fillOval(-r, -r, r * 2, r * 2);
        gc.strokeOval(-r, -r, r * 2, r * 2);
        gc.setFill(Color.rgb(255, 255, 255, 0.3));
        gc.fillOval(-r * 0.3, -r * 0.3, r * 0.6, r * 0.6);
    }

    static void drawBucket(GraphicsContext gc) {
        double w = PhysicsConfig.BUCKET_WIDTH * PhysicsConfig.PIXELS_PER_METER;
        double h = PhysicsConfig.BUCKET_HEIGHT * PhysicsConfig.PIXELS_PER_METER;
        double t = PhysicsConfig.BUCKET_WALL_THICKNESS * PhysicsConfig.PIXELS_PER_METER;
        gc.setFill(Color.GRAY);
        gc.setStroke(Color.DARKGRAY);
        // Boden (oben)
        gc.fillRect(-w / 2, -t / 2, w, t);
        gc.strokeRect(-w / 2, -t / 2, w, t);
        // Wände
        gc.fillRect(-w / 2, -h, t, h);
        gc.strokeRect(-w / 2, -h, t, h);
        gc.fillRect(w / 2 - t, -h, t, h);
        gc.strokeRect(w / 2 - t, -h, t, h);
    }

    static void drawWinZone(GraphicsContext gc) {
        double s = PhysicsConfig.ZONE_SIZE * PhysicsConfig.PIXELS_PER_METER;
        gc.setFill(Color.rgb(0, 255, 0, 0.1));
        gc.fillRect(-s / 2, -s / 2, s, s);
    }

    static void drawNoPlaceZone(GraphicsContext gc) {
        double s = PhysicsConfig.ZONE_SIZE * PhysicsConfig.PIXELS_PER_METER;
        gc.setFill(Color.rgb(255, 0, 0, 0.1));
        gc.fillRect(-s / 2, -s / 2, s, s);
    }
}
