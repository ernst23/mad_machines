package mm.service;

import mm.config.PhysicsConfig;
import mm.model.ItemType;
import org.jbox2d.collision.shapes.CircleShape;
import org.jbox2d.collision.shapes.PolygonShape;
import org.jbox2d.common.Vec2;
import org.jbox2d.dynamics.*;

public class PhysicsFactory {
    private World world;

    public PhysicsFactory(World world) {
        this.world = world;
    }

    public Body createBody(float worldX, float worldY, double canvasHeight, ItemType type) {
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
        shape.setAsBox(PhysicsConfig.PLANK_WIDTH / 2, PhysicsConfig.PLANK_HEIGHT / 2);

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
        shape.setRadius(PhysicsConfig.LOG_RADIUS);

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
        shape.setRadius(PhysicsConfig.BALL_RADIUS);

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
        shape.setAsBox(PhysicsConfig.BOX_SIZE / 2, PhysicsConfig.BOX_SIZE / 2);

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
        shape.setAsBox(PhysicsConfig.DOMINO_WIDTH / 2, PhysicsConfig.DOMINO_HEIGHT / 2);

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
        shape.setRadius(PhysicsConfig.BALLOON_RADIUS);

        FixtureDef fixtureDef = new FixtureDef();
        fixtureDef.shape = shape;
        fixtureDef.density = 0.05f;
        fixtureDef.friction = 0.8f;
        fixtureDef.restitution = 0.1f;
        body.createFixture(fixtureDef);

        Vec2 gravity = world.getGravity();
        float compensationForce = -gravity.y * body.getMass() * 1.5f;
        body.applyForceToCenter(new Vec2(0, compensationForce));

        return body;
    }

    private Body createBucket(BodyDef bodyDef) {
        bodyDef.type = BodyType.DYNAMIC;
        Body body = world.createBody(bodyDef);

        // Boden (jetzt oben)
        PolygonShape bucketBase = new PolygonShape();
        bucketBase.setAsBox(PhysicsConfig.BUCKET_WIDTH / 2, PhysicsConfig.BUCKET_WALL_THICKNESS / 2);

        // Seitenwände (von unten nach oben)
        Vec2[] leftVertices = new Vec2[]{
                new Vec2(-PhysicsConfig.BUCKET_WIDTH / 2, -PhysicsConfig.BUCKET_HEIGHT),
                new Vec2(-PhysicsConfig.BUCKET_WIDTH / 2 + PhysicsConfig.BUCKET_WALL_THICKNESS, -PhysicsConfig.BUCKET_HEIGHT),
                new Vec2(-PhysicsConfig.BUCKET_WIDTH / 2 + PhysicsConfig.BUCKET_WALL_THICKNESS, 0),
                new Vec2(-PhysicsConfig.BUCKET_WIDTH / 2, 0)
        };

        Vec2[] rightVertices = new Vec2[]{
                new Vec2(PhysicsConfig.BUCKET_WIDTH / 2 - PhysicsConfig.BUCKET_WALL_THICKNESS, -PhysicsConfig.BUCKET_HEIGHT),
                new Vec2(PhysicsConfig.BUCKET_WIDTH / 2, -PhysicsConfig.BUCKET_HEIGHT),
                new Vec2(PhysicsConfig.BUCKET_WIDTH / 2, 0),
                new Vec2(PhysicsConfig.BUCKET_WIDTH / 2 - PhysicsConfig.BUCKET_WALL_THICKNESS, 0)
        };

        PolygonShape leftWall = new PolygonShape();
        PolygonShape rightWall = new PolygonShape();
        leftWall.set(leftVertices, 4);
        rightWall.set(rightVertices, 4);

        FixtureDef fixtureDef = new FixtureDef();
        fixtureDef.density = 1.0f;
        fixtureDef.friction = 0.3f;
        fixtureDef.restitution = 0.1f;  // Weniger Abprallen

        fixtureDef.shape = bucketBase;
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
        shape.setAsBox(PhysicsConfig.ZONE_SIZE, PhysicsConfig.ZONE_SIZE);

        FixtureDef fixtureDef = new FixtureDef();
        fixtureDef.shape = shape;
        fixtureDef.isSensor = true;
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