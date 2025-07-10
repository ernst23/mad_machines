package mm.model;

import mm.config.GameConfig;
import mm.config.PhysicsConfig;
import mm.service.PhysicsFactory;
import org.jbox2d.common.Vec2;
import org.jbox2d.dynamics.Body;
import org.jbox2d.dynamics.World;

/**
 * Implementierung des SimulationModel-Interfaces, die die direkte Interaktion mit der JBox2D-Physik-Engine kapselt.
 */
public class SimulationModelImpl implements SimulationModel {

    private World world;
    private PhysicsFactory physicsFactory;

    /**
     * {@inheritDoc}
     */
    @Override
    public void initializeWorld(Vec2 gravity) {
        world = new World(gravity);
        physicsFactory = new PhysicsFactory(world);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void stepWorld(float timeStep, int velocityIterations, int positionIterations) {
        world.step(timeStep, velocityIterations, positionIterations);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Body createBody(float x, float y, double angle, ItemType type, String itemId, boolean isMutable) {
        return physicsFactory.createBody(x, y, angle, type, itemId, isMutable);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void createGround(float x, float y, float width, float height) {
        physicsFactory.createGround(x, y, width, height);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void moveBody(Body body, float x, float y, double angle) {
        if (body != null) {
            Vec2 position = new Vec2(x, y);
            body.setTransform(position, (float) angle);
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void removeBody(Body body) {
        if (body != null) {
            physicsFactory.destroyBody(body);
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public World getWorld() {
        return world;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void applyBalloonForce(Body body) {
        if (body != null && PhysicsFactory.getItemType(body) == ItemType.BALLOON) {
            float mass = body.getMass();
            float force = calculateBalloonForce(mass);
            body.applyForceToCenter(new Vec2(0, force));
        }
    }

    /**
     * Berechnet die Auftriebskraft eines Ballons basierend auf seiner Masse.
     *
     * @param mass die Masse des Ballons in Kilogramm
     * @return die berechnete Auftriebskraft als Float
     */
    private float calculateBalloonForce(float mass) {
        // Die Kraft soll die Schwerkraft überwinden und einen zusätzlichen Auftrieb bieten
        return (mass * Math.abs(PhysicsConfig.GRAVITY.y) * GameConfig.BALLOON_FORCE_MULTIPLIER);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean isSpaceUsedByOtherObject(float x, float y, ItemType type, Body excludeBody) {
        return !PhysicsFactory.isSpaceFree(x, y, type, excludeBody);
    }
}
