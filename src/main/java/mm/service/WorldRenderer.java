package mm.service;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import mm.model.ItemType;
import org.jbox2d.collision.shapes.CircleShape;
import org.jbox2d.collision.shapes.PolygonShape;
import org.jbox2d.collision.shapes.Shape;
import org.jbox2d.common.Vec2;
import org.jbox2d.dynamics.Body;
import org.jbox2d.dynamics.Fixture;

public class WorldRenderer {
    private static final float PIXELS_PER_METER = 30.0f;
    private final GraphicsContext gc;

    public WorldRenderer(GraphicsContext gc) {
        this.gc = gc;
    }

    public void render(Body body) {
        // Speichere aktuellen Grafikkontext
        gc.save();

        // Hole Position und Rotation des Körpers
        Vec2 position = body.getPosition();
        float angle = body.getAngle();

        // Transformiere Box2D-Koordinaten in Bildschirmkoordinaten
        double screenX = position.x * PIXELS_PER_METER;
        double screenY = gc.getCanvas().getHeight() - (position.y * PIXELS_PER_METER);

        // Setze Transformation für Rotation
        gc.translate(screenX, screenY);
        gc.rotate(-Math.toDegrees(angle));

        // Hole den Objekttyp aus den UserData
        ItemType type = (ItemType) body.getUserData();

        // Setze Farbe basierend auf Objekttyp
        setColorForType(type);

        // Zeichne für jede Fixture die entsprechende Form
        for (Fixture fixture = body.getFixtureList(); fixture != null; fixture = fixture.getNext()) {
            Shape shape = fixture.getShape();
            if (shape instanceof CircleShape) {
                renderCircle((CircleShape) shape);
            } else if (shape instanceof PolygonShape) {
                renderPolygon((PolygonShape) shape);
            }
        }

        // Stelle ursprünglichen Grafikkontext wieder her
        gc.restore();
    }

    private void setColorForType(ItemType type) {
        if (type == null) {
            gc.setFill(Color.GRAY);
            gc.setStroke(Color.DARKGRAY);
            return;
        }

        switch (type) {
            case BALL:
                gc.setFill(Color.RED);
                gc.setStroke(Color.DARKRED);
                break;
            case BOX:
                gc.setFill(Color.BLUE);
                gc.setStroke(Color.DARKBLUE);
                break;
            case PLANK:
                gc.setFill(Color.BROWN);
                gc.setStroke(Color.SADDLEBROWN);
                break;
            case BALLOON:
                gc.setFill(Color.YELLOW);
                gc.setStroke(Color.ORANGE);
                break;
            default:
                gc.setFill(Color.GRAY);
                gc.setStroke(Color.DARKGRAY);
        }
    }

    private void renderCircle(CircleShape circle) {
        double radius = circle.getRadius() * PIXELS_PER_METER;
        gc.strokeOval(-radius, -radius, radius * 2, radius * 2);
        gc.fillOval(-radius, -radius, radius * 2, radius * 2);

        // Zeichne eine Linie vom Mittelpunkt zum Rand für sichtbare Rotation
        gc.strokeLine(0, 0, radius, 0);
    }

    private void renderPolygon(PolygonShape polygon) {
        int vertexCount = polygon.getVertexCount();
        double[] xPoints = new double[vertexCount];
        double[] yPoints = new double[vertexCount];

        // Konvertiere alle Vertex-Punkte in Bildschirmkoordinaten
        for (int i = 0; i < vertexCount; i++) {
            Vec2 vertex = polygon.getVertex(i);
            xPoints[i] = vertex.x * PIXELS_PER_METER;
            yPoints[i] = vertex.y * PIXELS_PER_METER;
        }

        gc.strokePolygon(xPoints, yPoints, vertexCount);
        gc.fillPolygon(xPoints, yPoints, vertexCount);
    }
}