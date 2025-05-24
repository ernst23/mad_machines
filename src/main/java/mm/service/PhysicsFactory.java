package mm.service;

import mm.model.ItemType;
import org.jbox2d.collision.shapes.CircleShape;
import org.jbox2d.collision.shapes.PolygonShape;
import org.jbox2d.dynamics.*;

public class PhysicsFactory {
    private final World world;
    private static final float PIXELS_PER_METER = 30.0f;

    public PhysicsFactory(World world) {
        this.world = world;
    }

    public Body createBody(double x, double y, ItemType type) {
        // Konvertierung von Bildschirmkoordinaten zu Box2D-Koordinaten
        float worldX = (float) x / PIXELS_PER_METER;
        float worldY = (float) y / PIXELS_PER_METER;

        BodyDef bodyDef = new BodyDef();
        bodyDef.position.set(worldX, worldY);

        switch (type) {
            case BALL:
                return createBall(bodyDef);
            case BOX:
                return createBox(bodyDef);
            case PLANK:
                return createPlank(bodyDef);
            // Weitere Fälle hier...
            default:
                return null;
        }
    }

    private Body createBall(BodyDef bodyDef) {
        bodyDef.type = BodyType.DYNAMIC;
        Body body = world.createBody(bodyDef);

        CircleShape shape = new CircleShape();
        shape.setRadius(0.5f); // 0.5 Meter Radius

        FixtureDef fixtureDef = new FixtureDef();
        fixtureDef.shape = shape;
        fixtureDef.density = 1.0f;
        fixtureDef.friction = 0.3f;
        fixtureDef.restitution = 0.6f;

        body.createFixture(fixtureDef);
        return body;
    }

    private Body createBox(BodyDef bodyDef) {
        bodyDef.type = BodyType.DYNAMIC;
        Body body = world.createBody(bodyDef);

        PolygonShape shape = new PolygonShape();
        shape.setAsBox(0.5f, 0.5f); // 1x1 Meter Box

        FixtureDef fixtureDef = new FixtureDef();
        fixtureDef.shape = shape;
        fixtureDef.density = 1.0f;
        fixtureDef.friction = 0.3f;

        body.createFixture(fixtureDef);
        return body;
    }

    private Body createPlank(BodyDef bodyDef) {
        bodyDef.type = BodyType.STATIC;
        Body body = world.createBody(bodyDef);

        PolygonShape shape = new PolygonShape();
        shape.setAsBox(2.0f, 0.2f); // 4x0.4 Meter Plank

        FixtureDef fixtureDef = new FixtureDef();
        fixtureDef.shape = shape;
        fixtureDef.density = 0.0f;
        fixtureDef.friction = 0.5f;

        body.createFixture(fixtureDef);
        return body;
    }

    // TODO: Remove Ground after testing the Level Editor (only for test purposes)
    public Body createGround(float x, float y, float width, float height) {
        BodyDef bodyDef = new BodyDef();
        bodyDef.position.set(x, y);
        bodyDef.type = BodyType.STATIC;

        Body ground = world.createBody(bodyDef);

        PolygonShape shape = new PolygonShape();
        shape.setAsBox(width / 2, height / 2);

        FixtureDef fixtureDef = new FixtureDef();
        fixtureDef.shape = shape;
        fixtureDef.density = 0.0f;
        fixtureDef.friction = 0.3f;

        ground.createFixture(fixtureDef);
        return ground;

    }
}