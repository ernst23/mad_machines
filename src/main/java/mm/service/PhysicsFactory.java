package mm.service;

import mm.model.ItemType;
import org.jbox2d.collision.shapes.CircleShape;
import org.jbox2d.collision.shapes.PolygonShape;
import org.jbox2d.common.Vec2;
import org.jbox2d.dynamics.*;

public class PhysicsFactory {
    private World world;
    private static final float PIXELS_PER_METER = 30.0f;

    public PhysicsFactory(World world) {
        this.world = world;
    }

    public Body createBody(double screenX, double screenY, double canvasHeight, ItemType type) {
        // Konvertiere Bildschirmkoordinaten in Weltkoordinaten
        float worldX = (float) screenX / PIXELS_PER_METER;
        float worldY = (float) (canvasHeight - screenY) / PIXELS_PER_METER;


        BodyDef bodyDef = new BodyDef();
        bodyDef.position.set(worldX, worldY);

        switch (type) {
            case PLANK:
                return createPlank(bodyDef);
            case LOG:
                return createLog(bodyDef);
            case BALL:
                return createBall(bodyDef);
            case BOX:
                return createBox(bodyDef);
            case DOMINO:
                return createDomino(bodyDef);
            case BALLOON:
                return createBalloon(bodyDef);
            case BUCKET:
                return createBucket(bodyDef);
            case WIN_ZONE:
                return createZone(bodyDef, true);
            case NO_PLACE_ZONE:
                return createZone(bodyDef, false);
            default:
                throw new IllegalArgumentException("Unbekannter ItemType: " + type);
        }
    }

    private Body createPlank(BodyDef bodyDef) {
        bodyDef.type = BodyType.STATIC;
        Body body = world.createBody(bodyDef);

        PolygonShape shape = new PolygonShape();
        shape.setAsBox(2f, 0.2f); // 4m x 0.4m

        FixtureDef fixtureDef = new FixtureDef();
        fixtureDef.shape = shape;
        fixtureDef.density = 1.0f;
        fixtureDef.friction = 0.3f;
        body.createFixture(fixtureDef);

        return body;
    }

    private Body createLog(BodyDef bodyDef) {
        bodyDef.type = BodyType.STATIC;
        Body body = world.createBody(bodyDef);

        CircleShape shape = new CircleShape();
        shape.setRadius(0.5f); // 1m Durchmesser

        FixtureDef fixtureDef = new FixtureDef();
        fixtureDef.shape = shape;
        fixtureDef.density = 1.0f;
        fixtureDef.friction = 0.3f;
        body.createFixture(fixtureDef);

        return body;
    }

    private Body createBall(BodyDef bodyDef) {
        bodyDef.type = BodyType.DYNAMIC;
        Body body = world.createBody(bodyDef);

        CircleShape shape = new CircleShape();
        shape.setRadius(0.3f); // 60cm Durchmesser

        FixtureDef fixtureDef = new FixtureDef();
        fixtureDef.shape = shape;
        fixtureDef.density = 2.0f;
        fixtureDef.friction = 0.3f;
        fixtureDef.restitution = 0.6f; // Macht den Ball springig
        body.createFixture(fixtureDef);

        return body;
    }

    private Body createBox(BodyDef bodyDef) {
        bodyDef.type = BodyType.DYNAMIC;
        Body body = world.createBody(bodyDef);

        PolygonShape shape = new PolygonShape();
        shape.setAsBox(0.5f, 0.5f); // 1m x 1m

        FixtureDef fixtureDef = new FixtureDef();
        fixtureDef.shape = shape;
        fixtureDef.density = 1.0f;
        fixtureDef.friction = 0.3f;
        body.createFixture(fixtureDef);

        return body;
    }

    private Body createDomino(BodyDef bodyDef) {
        bodyDef.type = BodyType.DYNAMIC;
        Body body = world.createBody(bodyDef);

        PolygonShape shape = new PolygonShape();
        shape.setAsBox(0.1f, 0.5f); // 20cm x 1m

        FixtureDef fixtureDef = new FixtureDef();
        fixtureDef.shape = shape;
        fixtureDef.density = 0.5f;
        fixtureDef.friction = 0.3f;
        body.createFixture(fixtureDef);

        return body;
    }

    private Body createBalloon(BodyDef bodyDef) {
        bodyDef.type = BodyType.DYNAMIC;
        Body body = world.createBody(bodyDef);

        CircleShape shape = new CircleShape();
        shape.setRadius(0.3f); // 60cm Durchmesser

        FixtureDef fixtureDef = new FixtureDef();
        fixtureDef.shape = shape;
        fixtureDef.density = 0.1f; // Sehr leicht
        fixtureDef.friction = 0.3f;
        body.createFixture(fixtureDef);

        // Füge eine nach oben gerichtete Kraft hinzu
        body.applyForceToCenter(new Vec2(0, 50f));

        return body;
    }

    private Body createBucket(BodyDef bodyDef) {
        bodyDef.type = BodyType.DYNAMIC;
        Body body = world.createBody(bodyDef);

        // Boden des Eimers
        PolygonShape bottom = new PolygonShape();
        bottom.setAsBox(0.4f, 0.1f, new Vec2(0, 0), 0);

        // Seitenwände
        PolygonShape leftWall = new PolygonShape();
        leftWall.setAsBox(0.1f, 0.3f, new Vec2(-0.3f, 0.3f), 0);

        PolygonShape rightWall = new PolygonShape();
        rightWall.setAsBox(0.1f, 0.3f, new Vec2(0.3f, 0.3f), 0);

        FixtureDef fixtureDef = new FixtureDef();
        fixtureDef.density = 1.0f;
        fixtureDef.friction = 0.3f;

        fixtureDef.shape = bottom;
        body.createFixture(fixtureDef);

        fixtureDef.shape = leftWall;
        body.createFixture(fixtureDef);

        fixtureDef.shape = rightWall;
        body.createFixture(fixtureDef);

        return body;
    }

    private Body createZone(BodyDef bodyDef, boolean isWinZone) {
        bodyDef.type = BodyType.STATIC;
        Body body = world.createBody(bodyDef);

        PolygonShape shape = new PolygonShape();
        shape.setAsBox(1f, 1f); // 2m x 2m Zone

        FixtureDef fixtureDef = new FixtureDef();
        fixtureDef.shape = shape;
        fixtureDef.isSensor = true; // Macht es durchlässig
        body.createFixture(fixtureDef);

        return body;
    }

    public Body createGround(float x, float y, float width, float height) {
        BodyDef bodyDef = new BodyDef();
        bodyDef.position.set(x, y);
        bodyDef.type = BodyType.STATIC;

        Body ground = world.createBody(bodyDef);

        PolygonShape shape = new PolygonShape();
        shape.setAsBox(width / 2, height / 2);

        ground.createFixture(shape, 0.0f);

        return ground;
    }
}