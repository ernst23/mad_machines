package mm.view.renderer;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.image.Image;
import mm.config.PhysicsConfig;
import mm.model.ItemType;
import mm.model.physics.PhysicsFactory;
import mm.service.TextureService;
import org.jbox2d.common.Vec2;
import org.jbox2d.dynamics.Body;

/**
 * The type Physics renderer.
 */
public class PhysicsRenderer {
    private final GraphicsContext gc;

    /**
     * Instantiates a new Physics renderer.
     *
     * @param gc the gc
     */
    public PhysicsRenderer(GraphicsContext gc) {
        this.gc = gc;
    }

    /**
     * Render.
     *
     * @param body the body
     */
    public void render(Body body) {
        ItemType type = PhysicsFactory.getItemType(body);
        if (type == null) return;

        Vec2 position = body.getPosition();
        float angle = body.getAngle();

        double screenX = position.x * PhysicsConfig.PIXELS_PER_METER;
        double screenY = gc.getCanvas().getHeight() - (position.y * PhysicsConfig.PIXELS_PER_METER);

        gc.save();
        gc.translate(screenX, screenY);
        gc.rotate(Math.toDegrees(-angle));

        // Versuche Bild zu zeichnen
        Image img = TextureService.getImageOrNull(type);
        if (img != null) {
            double width = img.getWidth();
            double height = img.getHeight();

            // Optional: skalieren je nach ItemType
            switch (type) {
                case PLANK:
                    width = PhysicsConfig.PLANK_WIDTH * PhysicsConfig.PIXELS_PER_METER;
                    height = PhysicsConfig.PLANK_HEIGHT * PhysicsConfig.PIXELS_PER_METER;
                    break;
                case LOG:
                    width = height = PhysicsConfig.LOG_RADIUS * 2 * PhysicsConfig.PIXELS_PER_METER;
                    break;
                case SOCCER_BALL:
                    width = height = PhysicsConfig.SOCCER_BALL_RADIUS * 2 * PhysicsConfig.PIXELS_PER_METER;
                    break;
                case BOWLING_BALL:
                    width = height = PhysicsConfig.BOWLING_BALL_RADIUS * 2 * PhysicsConfig.PIXELS_PER_METER;
                    break;
                case TENNIS_BALL:
                    width = height = PhysicsConfig.TENNIS_BALL_RADIUS * 2 * PhysicsConfig.PIXELS_PER_METER;
                    break;
                case BOX:
                    width = height = PhysicsConfig.BOX_SIZE * PhysicsConfig.PIXELS_PER_METER;
                    break;
                case DOMINO:
                    width = PhysicsConfig.DOMINO_WIDTH * PhysicsConfig.PIXELS_PER_METER;
                    height = PhysicsConfig.DOMINO_HEIGHT * PhysicsConfig.PIXELS_PER_METER;
                    break;
                case BALLOON:
                    width = height = PhysicsConfig.BALLOON_RADIUS * 2 * PhysicsConfig.PIXELS_PER_METER;
                    break;
                case BUCKET:
                    width = PhysicsConfig.BUCKET_WIDTH * PhysicsConfig.PIXELS_PER_METER;
                    height = PhysicsConfig.BUCKET_HEIGHT * PhysicsConfig.PIXELS_PER_METER;
                    break;
                case WIN_ZONE:
                case NO_PLACE_ZONE:
                    width = height = PhysicsConfig.ZONE_SIZE * PhysicsConfig.PIXELS_PER_METER;
                    break;
            }

            // Zeichne das Bild zentriert
            gc.drawImage(img, -width / 2, -height / 2, width, height);

        } else {
            // Kein Bild vorhanden – fallback auf bestehende Zeichenmethoden
            switch (type) {
                case PLANK:
                    drawPlank();
                    break;
                case LOG:
                    drawLog();
                    break;
                case SOCCER_BALL:
                case BOWLING_BALL:
                case TENNIS_BALL:
                    drawBall(type);
                    break;
                case BOX:
                    drawBox();
                    break;
                case DOMINO:
                    drawDomino();
                    break;
                case BALLOON:
                    drawBalloon();
                    break;
                case BUCKET:
                    drawBucket();
                    break;
                case WIN_ZONE:
                    drawWinZone();
                    break;
                case NO_PLACE_ZONE:
                    drawNoPlaceZone();
                    break;
            }
        }

        gc.restore();
    }


    private void drawPlank() {
        double width = PhysicsConfig.PLANK_WIDTH * PhysicsConfig.PIXELS_PER_METER;
        double height = PhysicsConfig.PLANK_HEIGHT * PhysicsConfig.PIXELS_PER_METER;

        gc.setFill(Color.BROWN);
        gc.setStroke(Color.BLACK);
        gc.fillRect(-width / 2, -height / 2, width, height);
        gc.strokeRect(-width / 2, -height / 2, width, height);
    }

    private void drawLog() {
        double radius = PhysicsConfig.LOG_RADIUS * PhysicsConfig.PIXELS_PER_METER;

        gc.setFill(Color.SADDLEBROWN);
        gc.fillOval(-radius, -radius, radius * 2, radius * 2);
        gc.strokeOval(-radius, -radius, radius * 2, radius * 2);
    }

    private void drawBall(ItemType ballType) {
        double radius;

        switch (ballType) {
            case SOCCER_BALL:
                radius = PhysicsConfig.SOCCER_BALL_RADIUS * PhysicsConfig.PIXELS_PER_METER;
                drawSoccerBall(radius);
                break;

            case BOWLING_BALL:
                radius = PhysicsConfig.BOWLING_BALL_RADIUS * PhysicsConfig.PIXELS_PER_METER;
                drawBowlingBall(radius);
                break;

            case TENNIS_BALL:
                radius = PhysicsConfig.TENNIS_BALL_RADIUS * PhysicsConfig.PIXELS_PER_METER;
                drawTennisBall(radius);
                break;
        }
    }

    private void drawSoccerBall(double radius) {
        // Base white ball
        gc.setFill(Color.WHITE);
        gc.setStroke(Color.BLACK);
        gc.fillOval(-radius, -radius, radius * 2, radius * 2);
        gc.strokeOval(-radius, -radius, radius * 2, radius * 2);

        // Black pattern
        gc.setFill(Color.BLACK);
        // Draw a few patches to suggest soccer ball pattern
        double patchSize = radius * 0.4;
        gc.fillPolygon(
                new double[]{0, patchSize, 0, -patchSize},
                new double[]{-patchSize, 0, patchSize, 0},
                4
        );
    }

    private void drawBowlingBall(double radius) {
        // Main ball
        gc.setFill(Color.rgb(30, 30, 30)); // Dark grey
        gc.setStroke(Color.BLACK);
        gc.fillOval(-radius, -radius, radius * 2, radius * 2);
        gc.strokeOval(-radius, -radius, radius * 2, radius * 2);

        // Finger holes
        gc.setFill(Color.BLACK);
        double holeSize = radius * 0.2;
        gc.fillOval(-holeSize * 2, -holeSize * 0.5, holeSize, holeSize);
        gc.fillOval(-holeSize * 0.5, -holeSize * 0.5, holeSize, holeSize);
        gc.fillOval(holeSize, -holeSize * 0.5, holeSize, holeSize);
    }

    private void drawTennisBall(double radius) {
        // Yellow-green base
        gc.setFill(Color.YELLOWGREEN);
        gc.fillOval(-radius, -radius, radius * 2, radius * 2);
        gc.setStroke(Color.WHITE);
        gc.strokeOval(-radius, -radius, radius * 2, radius * 2);

        // White curved line pattern
        gc.setStroke(Color.WHITE);
        gc.setLineWidth(2);
        // Draw curved line suggesting tennis ball pattern
        gc.beginPath();
        gc.moveTo(-radius * 0.7, 0);
        gc.quadraticCurveTo(0, radius, radius * 0.7, 0);
        gc.quadraticCurveTo(0, -radius, -radius * 0.7, 0);
        gc.stroke();
        gc.setLineWidth(1);
    }


    private void drawBox() {
        double size = PhysicsConfig.BOX_SIZE * PhysicsConfig.PIXELS_PER_METER;

        gc.setFill(Color.ORANGE);
        gc.setStroke(Color.DARKORANGE);
        gc.fillRect(-size / 2, -size / 2, size, size);
        gc.strokeRect(-size / 2, -size / 2, size, size);
    }

    private void drawDomino() {
        double width = PhysicsConfig.DOMINO_WIDTH * PhysicsConfig.PIXELS_PER_METER;
        double height = PhysicsConfig.DOMINO_HEIGHT * PhysicsConfig.PIXELS_PER_METER;

        // Schwarzer Hintergrund
        gc.setFill(Color.BLACK);
        gc.fillRect(-width / 2, -height / 2, width, height);

        // Weiße Punkte
        gc.setFill(Color.WHITE);
        double dotRadius = width * 0.15; // Punktgröße relativ zur Dominobreite

        // Mittlerer Punkt
        gc.fillOval(-dotRadius / 2, -dotRadius / 2, dotRadius, dotRadius);

        // Obere zwei Punkte
        gc.fillOval(-width / 3, -height / 3, dotRadius, dotRadius);
        gc.fillOval(width / 3 - dotRadius, -height / 3, dotRadius, dotRadius);

        // Untere zwei Punkte
        gc.fillOval(-width / 3, height / 3 - dotRadius, dotRadius, dotRadius);
        gc.fillOval(width / 3 - dotRadius, height / 3 - dotRadius, dotRadius, dotRadius);

        // Weißer Rahmen
        gc.setStroke(Color.WHITE);
        gc.setLineWidth(1);
        gc.strokeRect(-width / 2, -height / 2, width, height);
    }

    private void drawBalloon() {
        double radius = PhysicsConfig.BALLOON_RADIUS * PhysicsConfig.PIXELS_PER_METER;

        // Schnur
        gc.setStroke(Color.BLACK);
        gc.strokeLine(0, radius, 0, radius * 1.5);

        // Ballon
        gc.setFill(Color.LIGHTBLUE);
        gc.setStroke(Color.BLUE);
        gc.fillOval(-radius, -radius, radius * 2, radius * 2);
        gc.strokeOval(-radius, -radius, radius * 2, radius * 2);

        // Glanzeffekt
        gc.setFill(Color.rgb(255, 255, 255, 0.3));
        gc.fillOval(-radius * 0.3, -radius * 0.3, radius * 0.6, radius * 0.6);
    }

    private void drawBucket() {
        double width = PhysicsConfig.BUCKET_WIDTH * PhysicsConfig.PIXELS_PER_METER;
        double height = PhysicsConfig.BUCKET_HEIGHT * PhysicsConfig.PIXELS_PER_METER;
        double wallThickness = PhysicsConfig.BUCKET_WALL_THICKNESS * PhysicsConfig.PIXELS_PER_METER;

        gc.setFill(Color.GRAY);
        gc.setStroke(Color.DARKGRAY);

        // Boden (jetzt oben)
        gc.fillRect(-width / 2, -wallThickness / 2, width, wallThickness);
        gc.strokeRect(-width / 2, -wallThickness / 2, width, wallThickness);

        // Wände (von unten nach oben)
        gc.fillRect(-width / 2, -height, wallThickness, height);
        gc.strokeRect(-width / 2, -height, wallThickness, height);

        gc.fillRect(width / 2 - wallThickness, -height, wallThickness, height);
        gc.strokeRect(width / 2 - wallThickness, -height, wallThickness, height);
    }


    private void drawWinZone() {
        double size = PhysicsConfig.ZONE_SIZE * PhysicsConfig.PIXELS_PER_METER;

        // Halbtransparentes Grün für die Fläche
        gc.setFill(Color.rgb(0, 255, 0, 0.1));
        gc.fillRect(-size / 2, -size / 2, size, size);

    }

    private void drawNoPlaceZone() {
        double size = PhysicsConfig.ZONE_SIZE * PhysicsConfig.PIXELS_PER_METER;

        // Halbtransparentes Rot für die Fläche
        gc.setFill(Color.rgb(255, 0, 0, 0.1));
        gc.fillRect(-size / 2, -size / 2, size, size);
    }
}

