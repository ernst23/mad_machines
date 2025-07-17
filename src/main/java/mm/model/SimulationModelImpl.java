package mm.model;

import mm.config.GameConfig;
import mm.config.PhysicsConfig;
import mm.service.PhysicsFactory;
import org.jbox2d.common.Vec2;
import org.jbox2d.dynamics.Body;
import org.jbox2d.dynamics.World;

/**
 * The SimulationModelImpl class is an implementation of the SimulationModel interface.
 * It provides functionality to manage a physics simulation using the JBox2D physics engine.
 * This includes initializing the world, managing physical bodies, and simulating interactions between them.
 */
public class SimulationModelImpl implements SimulationModel {

    /**
     * Represents the JBox2D simulation world used to manage and simulate
     * physical bodies and their interactions.
     * <p>
     * The `world` is the core of the physics engine, handling physics
     * computations such as collisions, forces, and object movements.
     * It is initialized with a specific gravity and is stepped forward
     * in time to perform simulations.
     * <p>
     * This world instance is used by the SimulationModelImpl class to
     * create, manipulate, and remove physical entities as part of the simulation.
     */
    private World world;
    /**
     * The PhysicsFactory instance responsible for creating and managing physical bodies
     * and ground elements in the physics simulation model. It acts as a utility to abstract
     * the direct interactions with the physics engine and ensures consistency in the creation
     * and destruction of physics objects.
     */
    private PhysicsFactory physicsFactory;

    /**
     * Initializes the physics world with the specified gravity. This method creates
     * a new physics world instance and sets up the necessary factory for creating
     * physical bodies within the simulation.
     *
     * @param gravity the gravity vector for the physics world. This determines
     *                the strength and direction of the gravitational force applied
     *                in the simulation.
     */
    @Override
    public void initializeWorld(Vec2 gravity) {
        world = new World(gravity);
        physicsFactory = new PhysicsFactory(world);
    }


    /**
     * Advances the physics simulation by stepping through the world with the given parameters.
     * This method integrates the forces and updates the positions of all bodies within the physics world.
     *
     * @param timeStep           the time step duration for the simulation step, in seconds
     * @param velocityIterations the number of velocity iterations to use for resolving collisions
     * @param positionIterations the number of position iterations to use for resolving overlaps
     */
    @Override
    public void stepWorld(float timeStep, int velocityIterations, int positionIterations) {
        world.step(timeStep, velocityIterations, positionIterations);
    }

    /**
     * Delegiert an {@link PhysicsFactory#createBody(float, float, double, mm.model.ItemType, String, boolean)}.
     * <p>
     * Diese Implementierung reicht die Parameter 1:1 durch; die Konvertierung des Winkels von Grad nach Radiant
     * erfolgt innerhalb der Factory. Die Parameterliste ist lang, aber durch das Physik‑Backend vorgegeben
     * (Position, Orientierung, Typ, ID, Mutierbarkeit). Ein Wrapper‑Objekt würde lediglich Boilerplate hinzufügen
     * und würde bestehende Tests (Mockito‑Verifications auf Parameter) brechen – daher gezielte PMD‑Unterdrückung.
     *
     * @see SimulationModel#createBody(float, float, double, ItemType, String, boolean)
     */
    @Override
    @SuppressWarnings("PMD.ExcessiveParameterList")
    // Siehe Kommentar: Low-Level Durchreiche zur PhysicsFactory; API-Stabilität wichtiger als künstliche Parameterreduktion.
    public Body createBody(float x, float y, double angle, ItemType type, String itemId, boolean isMutable) {
        return physicsFactory.createBody(x, y, angle, type, itemId, isMutable);
    }

    /**
     * Creates a static ground object in the simulation with specified position and dimensions.
     *
     * @param x      the x-coordinate of the ground's center in the simulation world
     * @param y      the y-coordinate of the ground's center in the simulation world
     * @param width  the width of the ground
     * @param height the height of the ground
     */
    @Override
    public void createGround(float x, float y, float width, float height) {
        physicsFactory.createGround(x, y, width, height);
    }


    /**
     * Moves the specified physics body to a new position and orientation within the simulation world.
     *
     * @param body  the Body object to be moved; must not be null
     * @param x     the x-coordinate of the new position to move the body to
     * @param y     the y-coordinate of the new position to move the body to
     * @param angle the rotation of the body, in radians, at the new position
     */
    @Override
    public void moveBody(Body body, float x, float y, double angle) {
        if (body != null) {
            Vec2 position = new Vec2(x, y);
            body.setTransform(position, (float) angle);
        }
    }


    /**
     * Removes the specified physics body from the simulation. If the provided body is null,
     * this method does nothing.
     *
     * @param body the physics body to be removed from the simulation
     */
    @Override
    public void removeBody(Body body) {
        if (body != null) {
            physicsFactory.destroyBody(body);
        }
    }


    /**
     * Returns the World instance managed by this SimulationModel.
     * The World object represents the physics simulation environment,
     * including all physical entities and dynamics.
     *
     * @return the World instance used for the physics simulation
     */
    @Override
    public World getWorld() {
        return world;
    }


    /**
     * Applies an upward force to a given body if it is of type BALLOON.
     * The force is proportional to the mass of the body.
     *
     * @param body the physical body to which the balloon force should be applied.
     *             If the body is null or not of type BALLOON, no force is applied.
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
        return mass * Math.abs(PhysicsConfig.GRAVITY.y) * GameConfig.BALLOON_FORCE_MULTIPLIER;
    }


    /**
     * Checks whether a specific space in the simulation is already occupied by another object.
     * This method evaluates if the specified position and item type conflict with other existing
     * objects in the simulation, excluding the specified body if provided.
     *
     * @param x           the x-coordinate to check in the simulation
     * @param y           the y-coordinate to check in the simulation
     * @param type        the type of object to check at the given coordinates
     * @param excludeBody the body to exclude from the check, allowing it to overlap with the given space
     * @return true if the space is used by another object (excluding the specified body), otherwise false
     */
    @Override
    public boolean isSpaceUsedByOtherObject(float x, float y, ItemType type, Body excludeBody) {
        return !PhysicsFactory.isSpaceFree(x, y, type, excludeBody);
    }
}
