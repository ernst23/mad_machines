package mm.model;

import mm.config.GameConfig;
import mm.config.PhysicsConfig;
import mm.service.PhysicsFactory;
import org.jbox2d.common.Vec2;
import org.jbox2d.dynamics.Body;
import org.jbox2d.dynamics.World;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.lang.reflect.Field;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for the SimulationModelImpl class.
 * This test class verifies the correct behavior and functionality of the SimulationModelImpl
 * methods using mocking for dependencies such as World and PhysicsFactory.
 */
class SimulationModelImplTest {

    private SimulationModelImpl model;
    private World worldMock;
    private PhysicsFactory factoryMock;

    /**
     * Initializes and sets up the test environment before the execution of each test in the suite.
     *
     * <ul>
     * - Instantiates a new {@code SimulationModelImpl}.
     * - Mocks the {@code World} object and replaces the implementation's world with the mock.
     * - Calls {@code initializeWorld} to set up the world and physics factory in the model.
     * - Extracts and replaces the private physics factory field with a mock instance.
     * - Replaces the private world field in the model with the mock {@code World}.
     * </ul>
     *
     * @throws Exception if an error occurs during reflection operations or initialization.
     */
    @BeforeEach
    void setUp() throws Exception {
        model = new SimulationModelImpl();

        // Mock World und inject nach initializeWorld
        worldMock = mock(World.class);

        // Wir rufen initializeWorld auf, um world+factory zu setzen
        model.initializeWorld(new Vec2(0, -9.81f));

        // Factory extrahieren und mit Mock ersetzen
        Field fFactory = SimulationModelImpl.class.getDeclaredField("physicsFactory");
        fFactory.setAccessible(true);
        factoryMock = mock(PhysicsFactory.class);
        fFactory.set(model, factoryMock);

        // World auf unser Mock umbiegen
        Field fWorld = SimulationModelImpl.class.getDeclaredField("world");
        fWorld.setAccessible(true);
        fWorld.set(model, worldMock);
    }

    /**
     * Tests the behavior of the {@link SimulationModelImplTest#model}'s {@code getWorld()} method
     * after the initialization of the simulation model.
     * <p>
     * This test ensures that the {@code getWorld()} method never returns a null value,
     * verifying that the initialization of the associated {@link World} instance is successful.
     * <p>
     * The test asserts:
     * - The returned {@link World} object is not null.
     */
    @Test
    void testGetWorldAfterInit() {
        World w = model.getWorld();
        assertNotNull(w, "getWorld darf nie null zurückgeben");
    }

    /**
     * Tests that the {@code stepWorld} method of the model correctly invokes the
     * {@code step} method on the mocked {@code world} object with the specified parameters.
     * <br>
     * This ensures proper delegation of the stepping process to the underlying world instance,
     * validating that the time step, velocity iterations, and position iterations are passed correctly.
     */
    @Test
    void testStepWorldInvokesWorldStep() {
        model.stepWorld(0.1f, 5, 3);
        verify(worldMock).step(0.1f, 5, 3);
    }

    /**
     * Tests that the createBody method in the model correctly delegates to the factory.
     * This ensures that the created body is retrieved from the factoryMock with the
     * given parameters and returned as the result.
     * <p>
     * The test verifies that:
     * - The factory's createBody method is called with the expected parameters.
     * - The body returned by the factory is the same as the one returned by the createBody method in the model.
     * <p>
     * Assertions:
     * - The returned body is identical to the one provided by the factory.
     * - The factoryMock is invoked exactly once with the intended arguments.
     */
    @Test
    void testCreateBodyDelegatesToFactory() {
        Body b = mock(Body.class);
        when(factoryMock.createBody(1f, 2f, 3.0, ItemType.BOX, "id", true)).thenReturn(b);

        Body result = model.createBody(1f, 2f, 3.0, ItemType.BOX, "id", true);
        assertSame(b, result, "createBody muss das von factory zurückgegebene Body zurückliefern");
        verify(factoryMock).createBody(1f, 2f, 3.0, ItemType.BOX, "id", true);
    }

    /**
     * Tests that the creation of a ground object in the simulation is correctly delegated
     * to the factory. Verifies that the `createGround` method in the factory is called with
     * the expected parameters when `model.createGround` is invoked.
     */
    @Test
    void testCreateGroundDelegates() {
        model.createGround(0.5f, 1.0f, 2.0f, 3.0f);
        verify(factoryMock).createGround(0.5f, 1.0f, 2.0f, 3.0f);
    }

    /**
     * Verifies that calling {@code model.moveBody} with a {@code null} body
     * does not throw any exceptions and safely does nothing.
     * <p>
     * This test ensures the method implementation properly handles {@code null}
     * input for the body parameter without performing any further operations or actions.
     */
    @Test
    void testMoveBodyNullDoesNothing() {
        // darf nicht werfen
        model.moveBody(null, 1f, 2f, 3.0);
    }

    /**
     * Tests that the {@code moveBody} method in the model correctly sets the position and rotation
     * of a given {@link Body} instance within the simulation world.
     * <p>
     * The test ensures that:
     * - The {@link Body#setTransform(Vec2, float)} method is invoked with the exact position
     * and angle parameters provided to the {@code moveBody} method.
     * <p>
     * This validates that the method properly delegates the transformation behavior to the
     * underlying {@link Body} implementation.
     */
    @Test
    void testMoveBodySetsTransform() {
        Body body = mock(Body.class);
        model.moveBody(body, 10f, 20f, Math.PI / 4);
        // Vec2 und Winkel exakt übergeben
        verify(body).setTransform(new Vec2(10f, 20f), (float) (Math.PI / 4));
    }

    /**
     * Tests that calling {@code model.removeBody} with a {@code null} argument safely performs no action.
     * <p>
     * This test verifies:
     * - The {@code removeBody} method does not invoke {@code factory.destroyBody} when the provided body is {@code null}.
     * <p>
     * Assertions:
     * - {@code factory.destroyBody} is never called.
     */
    @Test
    void testRemoveBodyNullDoesNothing() {
        model.removeBody(null);
        // factory.destroyBody nie gerufen
        verify(factoryMock, never()).destroyBody(any());
    }

    /**
     * Tests that the {@code model.removeBody} method correctly delegates the removal
     * of a physics body to the underlying {@code factoryMock} instance.
     * <p>
     * This test validates the following behavior:
     * - When a non-null {@link Body} object is passed to {@code model.removeBody},
     * the {@code destroyBody} method of the {@code factoryMock} is invoked
     * with the provided body as the argument.
     * <p>
     * Verifications:
     * - The {@code factoryMock.destroyBody} method is called exactly once with the expected {@link Body}.
     */
    @Test
    void testRemoveBodyDelegates() {
        Body body = mock(Body.class);
        model.removeBody(body);
        verify(factoryMock).destroyBody(body);
    }

    /**
     * Verifies that the `applyBalloonForce` method in the model correctly calculates and applies
     * the appropriate upward force for balloon-type objects with varying masses.
     * <p>
     * The test ensures:
     * - The force applied adheres to the formula:
     * `force = mass * |GRAVITY_Y| * BALLOON_FORCE_MULTIPLIER`, where `GRAVITY_Y` is the vertical
     * gravity constant and `BALLOON_FORCE_MULTIPLIER` is a configuration-specific multiplier.
     * - The `applyForceToCenter` method is invoked with the correct force vector for each test case.
     * <p>
     * Test Details:
     * - Mocked a body object with different masses (1 and 3) and validated that the applied
     * force corresponds to the calculated expected force.
     * - Ensured that the method only applies a force when the body is identified as a balloon
     * using the PhysicsFactory's `getItemType` method.
     * <p>
     * Test Process:
     * 1. Mocked the mass of the body object.
     * 2. Stubbed `PhysicsFactory.getItemType` to identify the body as a balloon.
     * 3. Called `applyBalloonForce` with the body object.
     * 4. Verified the correct force vector was applied to the body for each mass tested.
     */
    @Test
    void testApplyBalloonForceBalloonAppliesCorrectForceForDifferentMasses() {
        Body body = mock(Body.class);
        // zwei verschiedene Massen testen
        when(body.getMass()).thenReturn(1f);
        try (MockedStatic<PhysicsFactory> pf = mockStatic(PhysicsFactory.class)) {
            pf.when(() -> PhysicsFactory.getItemType(body)).thenReturn(ItemType.BALLOON);

            // mass = 1
            model.applyBalloonForce(body);
            float expected1 = 1f * Math.abs(PhysicsConfig.GRAVITY.y) * GameConfig.BALLOON_FORCE_MULTIPLIER;
            verify(body).applyForceToCenter(new Vec2(0, expected1));

            // reset und mass = 3
            reset(body);
            when(body.getMass()).thenReturn(3f);
            model.applyBalloonForce(body);
            float expected3 = 3f * Math.abs(PhysicsConfig.GRAVITY.y) * GameConfig.BALLOON_FORCE_MULTIPLIER;
            verify(body).applyForceToCenter(new Vec2(0, expected3));
        }
    }

    // entferne testCalculateBalloonForce entirely


    /**
     * Tests that the {@code applyBalloonForce} method of the model can safely handle a {@code null}
     * body input without throwing any exceptions.
     * <p>
     * This ensures that the method implementation gracefully handles cases where the body parameter
     * is null, performing no operations and maintaining stable application behavior.
     */
    @Test
    void testApplyBalloonForceWithNullBody() {
        // darf nicht werfen
        model.applyBalloonForce(null);
    }

    /**
     * Tests that the {@code applyBalloonForce} method does not invoke force application
     * when the specified body is not of type {@code BALLOON}.
     * <p>
     * This test ensures that:
     * - The {@code PhysicsFactory.getItemType} method correctly identifies the body as a non-balloon type.
     * - The {@code applyForceToCenter} method on the body is never called when the body is not of type {@code BALLOON}.
     * <p>
     * Mocking:
     * - A mocked {@link Body} instance is used in the test.
     * - The {@link PhysicsFactory#getItemType} method is mocked to return {@code ItemType.BOX}.
     * <p>
     * Validation:
     * - Verifies that {@code Body.applyForceToCenter} is never invoked, ensuring no operations
     * are performed for non-balloon types.
     */
    @Test
    void testApplyBalloonForceNonBalloonDoesNothing() {
        Body body = mock(Body.class);
        try (MockedStatic<PhysicsFactory> pf = mockStatic(PhysicsFactory.class)) {
            pf.when(() -> PhysicsFactory.getItemType(body)).thenReturn(ItemType.BOX);
            model.applyBalloonForce(body);
            verify(body, never()).applyForceToCenter(any());
        }
    }

    /**
     * Tests that the `applyBalloonForce` method of the model correctly calculates and applies
     * an upward force when invoked on a body identified as a balloon type.
     * <p>
     * The test ensures:
     * - The applied force is accurately calculated using the formula:
     * `force = mass * |GRAVITY_Y| * BALLOON_FORCE_MULTIPLIER`, where `mass` is the
     * mass of the body, `GRAVITY_Y` is the magnitude of the vertical gravity constant,
     * and `BALLOON_FORCE_MULTIPLIER` is a configurable multiplier for balloon forces.
     * - The force is applied to the center of the body using its `applyForceToCenter` method.
     * - The body is identified as a balloon type using `PhysicsFactory.getItemType`.
     * <p>
     * Test details:
     * - A body is mocked to return a specific mass.
     * - The `PhysicsFactory.getItemType` method is stubbed to identify the body as a balloon.
     * - The `applyBalloonForce` method is called with the mocked body.
     * <p>
     * Verifications:
     * - The `applyForceToCenter` method of the body is invoked exactly once with the correct
     * force vector, validating that the force calculation and application are accurate.
     */
    @Test
    void testApplyBalloonForceBalloonAppliesForce() {
        Body body = mock(Body.class);
        when(body.getMass()).thenReturn(3f);
        try (MockedStatic<PhysicsFactory> pf = mockStatic(PhysicsFactory.class)) {
            pf.when(() -> PhysicsFactory.getItemType(body)).thenReturn(ItemType.BALLOON);

            model.applyBalloonForce(body);

            float expectedForce = 3f * Math.abs(PhysicsConfig.GRAVITY.y) * GameConfig.BALLOON_FORCE_MULTIPLIER;
            verify(body).applyForceToCenter(new Vec2(0, expectedForce));
        }
    }

    /**
     * Tests the {@code isSpaceUsedByOtherObject} method in the model to verify
     * whether a given space is occupied by another object.
     * <p>
     * The test simulates the behavior of the {@code PhysicsFactory.isSpaceFree} method
     * using a mocked static class. It ensures that the result of {@code isSpaceUsedByOtherObject}
     * is correctly dependent on the return value of {@code isSpaceFree}.
     * <p>
     * Steps performed in the test:
     * - Mocks the {@code PhysicsFactory.isSpaceFree} method to return {@code false}
     * and verifies that {@code isSpaceUsedByOtherObject} returns {@code true}.
     * - Mocks the {@code PhysicsFactory.isSpaceFree} method to return {@code true}
     * and verifies that {@code isSpaceUsedByOtherObject} returns {@code false}.
     */
    @Test
    void testIsSpaceUsedByOtherObject() {
        Body exclude = mock(Body.class);
        // wenn isSpaceFree→false → damit space used
        try (MockedStatic<PhysicsFactory> pf = mockStatic(PhysicsFactory.class)) {
            pf.when(() -> PhysicsFactory.isSpaceFree(1f, 2f, ItemType.BOX, exclude)).thenReturn(false);
            assertTrue(model.isSpaceUsedByOtherObject(1f, 2f, ItemType.BOX, exclude));
            // wenn frei
            pf.when(() -> PhysicsFactory.isSpaceFree(1f, 2f, ItemType.BOX, exclude)).thenReturn(true);
            assertFalse(model.isSpaceUsedByOtherObject(1f, 2f, ItemType.BOX, exclude));
        }
    }
}
