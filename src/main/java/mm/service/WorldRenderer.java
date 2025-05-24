package mm.service;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import mm.model.ItemType;
import org.jbox2d.common.Vec2;
import org.jbox2d.dynamics.Body;

public class WorldRenderer {
    private final GraphicsContext gc;
    private static final float PIXELS_PER_METER = 30.0f;
    private static final double HALF_PI = Math.PI / 2;

    public WorldRenderer(GraphicsContext gc) {
        this.gc = gc;
    }

    public void render(Body body) {
        ItemType type = (ItemType) body.getUserData();
        if (type == null) return;

        // Hole Position und Rotation
        Vec2 position = body.getPosition();
        float angle = body.getAngle();

        // Konvertiere in Bildschirmkoordinaten
        double screenX = position.x * PIXELS_PER_METER;
        double screenY = gc.getCanvas().getHeight() - (position.y * PIXELS_PER_METER);

        // Speichere aktuellen Zustand
        gc.save();

        // Verschiebe Ursprung und rotiere
        gc.translate(screenX, screenY);
        gc.rotate(Math.toDegrees(-angle));

        switch (type) {
            case PLANK:
                drawPlank();
                break;
            case LOG:
                drawLog();
                break;
            case BALL:
                drawBall();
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

        // Stelle ursprünglichen Zustand wieder her
        gc.restore();
    }

    private void drawPlank() {
        gc.setFill(Color.BROWN);
        gc.setStroke(Color.BLACK);
        double width = 4 * PIXELS_PER_METER;
        double height = 0.4 * PIXELS_PER_METER;
        gc.fillRect(-width / 2, -height / 2, width, height);
        gc.strokeRect(-width / 2, -height / 2, width, height);

        // Holzmaserung andeuten
        gc.setStroke(Color.rgb(101, 67, 33, 0.5));
        for (int i = 1; i < 4; i++) {
            gc.strokeLine(-width / 2, (-height / 2) + (i * height / 4), width / 2, (-height / 2) + (i * height / 4));
        }
    }

    private void drawLog() {
        double radius = 0.5 * PIXELS_PER_METER;

        // Hauptform
        gc.setFill(Color.SADDLEBROWN);
        gc.fillOval(-radius, -radius, radius * 2, radius * 2);

        // Jahresringe
        gc.setStroke(Color.rgb(139, 69, 19, 0.5));
        for (int i = 1; i <= 3; i++) {
            double ringRadius = radius * (0.25 * i);
            gc.strokeOval(-ringRadius, -ringRadius, ringRadius * 2, ringRadius * 2);
        }
    }

    private void drawBall() {
        double radius = 0.3 * PIXELS_PER_METER;

        // Schatten
        gc.setFill(Color.rgb(0, 0, 0, 0.2));
        gc.fillOval(-radius + 2, -radius + 2, radius * 2, radius * 2);

        // Ball
        gc.setFill(Color.RED);
        gc.fillOval(-radius, -radius, radius * 2, radius * 2);

        // Glanzeffekt
        gc.setFill(Color.rgb(255, 255, 255, 0.3));
        gc.fillOval(-radius * 0.3, -radius * 0.3, radius * 0.6, radius * 0.6);
    }

    private void drawBox() {
        double size = 1.0 * PIXELS_PER_METER;

        // Schatten
        gc.setFill(Color.rgb(0, 0, 0, 0.2));
        gc.fillRect(-size / 2 + 2, -size / 2 + 2, size, size);

        // Box
        gc.setFill(Color.ORANGE);
        gc.setStroke(Color.DARKORANGE);
        gc.fillRect(-size / 2, -size / 2, size, size);
        gc.strokeRect(-size / 2, -size / 2, size, size);
    }

    private void drawDomino() {
        double width = 0.2 * PIXELS_PER_METER;
        double height = 1.0 * PIXELS_PER_METER;

        // Schatten
        gc.setFill(Color.rgb(0, 0, 0, 0.2));
        gc.fillRect(-width / 2 + 2, -height / 2 + 2, width, height);

        // Domino
        gc.setFill(Color.WHITE);
        gc.setStroke(Color.BLACK);
        gc.fillRect(-width / 2, -height / 2, width, height);
        gc.strokeRect(-width / 2, -height / 2, width, height);

        // Punkte
        gc.setFill(Color.BLACK);
        double dotRadius = width * 0.2;
        gc.fillOval(-dotRadius, -height / 3, dotRadius * 2, dotRadius * 2);
        gc.fillOval(-dotRadius, height / 3 - dotRadius * 2, dotRadius * 2, dotRadius * 2);
    }

    private void drawBalloon() {
        double radius = 0.3 * PIXELS_PER_METER;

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
        double width = 0.8 * PIXELS_PER_METER;
        double height = 0.6 * PIXELS_PER_METER;
        double thickness = 0.2 * PIXELS_PER_METER;

        gc.setFill(Color.GRAY);
        gc.setStroke(Color.DARKGRAY);

        // Boden
        gc.fillRect(-width / 2, -thickness / 2, width, thickness);
        gc.strokeRect(-width / 2, -thickness / 2, width, thickness);

        // Linke Wand
        gc.fillRect(-width / 2, -thickness / 2, thickness, height);
        gc.strokeRect(-width / 2, -thickness / 2, thickness, height);

        // Rechte Wand
        gc.fillRect(width / 2 - thickness, -thickness / 2, thickness, height);
        gc.strokeRect(width / 2 - thickness, -thickness / 2, thickness, height);
    }

    private void drawWinZone() {
        double size = 2.0 * PIXELS_PER_METER;

        gc.setStroke(Color.GREEN);
        gc.setLineWidth(2);
        gc.setLineDashes(5);

        // Gestrichelte Box
        gc.strokeRect(-size / 2, -size / 2, size, size);

        // Ziel-Symbol
        gc.strokeOval(-size / 4, -size / 4, size / 2, size / 2);
        gc.strokeLine(0, -size / 4, 0, size / 4);
        gc.strokeLine(-size / 4, 0, size / 4, 0);

        gc.setLineDashes(0);
    }

    private void drawNoPlaceZone() {
        double size = 2.0 * PIXELS_PER_METER;

        gc.setStroke(Color.RED);
        gc.setLineWidth(2);
        gc.setLineDashes(5);

        // Gestrichelte Box
        gc.strokeRect(-size / 2, -size / 2, size, size);

        // X-Symbol
        gc.strokeLine(-size / 4, -size / 4, size / 4, size / 4);
        gc.strokeLine(-size / 4, size / 4, size / 4, -size / 4);

        gc.setLineDashes(0);
    }
}