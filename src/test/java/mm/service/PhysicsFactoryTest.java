package mm.service;

import mm.model.ItemType;
import org.jbox2d.common.Vec2;
import org.jbox2d.dynamics.Body;
import org.jbox2d.dynamics.World;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link PhysicsFactory}.
 */
class PhysicsFactoryTest {
    private World world;
    private PhysicsFactory factory;

    /**
     * Prepares the test environment before each test method is executed.
     * Sets up a new physics world with zero gravity and initializes the PhysicsFactory
     * instance with the created world.
     * <p>
     * This ensures that each test starts with a clean and consistent state, independent
     * of any previous test executions.
     */
    @BeforeEach
    void setUp() {
        // gravity zero for simplicity
        world = new World(new Vec2(0, 0));
        factory = new PhysicsFactory(world);
    }

    /**
     * All createBody types must produce a Body with matching ItemInfo
     */
    @Test
    void testCreateBodySetsUserDataForAllTypes() {
        for (ItemType type : ItemType.values()) {
            // überspringe null-Typen, falls welche existieren
            if (type == null) continue;

            Body b = factory.createBody(1, 2, 30.0, type, "id123", true);
            assertNotNull(b, "Body für " + type + " sollte nicht null sein");

            Object ud = b.getUserData();
            assertTrue(ud instanceof PhysicsFactory.ItemInfo,
                    "UserData für " + type + " muss ItemInfo sein");

            PhysicsFactory.ItemInfo info = (PhysicsFactory.ItemInfo) ud;
            assertEquals(type, info.getType(), "Typ für " + type);
            assertEquals("id123", info.getId(), "ID für " + type);
            assertTrue(info.isMutable(), "Mutable-Flag für " + type);
        }
    }

    /**
     * Testet, dass createBody mit einem nicht unterstützten ItemType eine IllegalArgumentException wirft.
     */
    @Test
    void testCreateBody_InvalidType() {
        assertThrows(IllegalArgumentException.class, () ->
                // Hier nutzen wir null, um den default-Fall in switch zu erzwingen
                factory.createBody(0, 0, 0, null, "", false)
        );
    }

    static Stream<ItemType> itemTypes() {
        return Stream.of(
                ItemType.PLANK, ItemType.LOG,
                ItemType.SOCCER_BALL, ItemType.BOWLING_BALL, ItemType.TENNIS_BALL,
                ItemType.BOX, ItemType.DOMINO, ItemType.BALLOON,
                ItemType.BUCKET, ItemType.WIN_ZONE, ItemType.NO_PLACE_ZONE
        );
    }

    /**
     * createGround must add a static body without UserData
     */
    @Test
    void testCreateGround() {
        Body ground = factory.createGround(0, 0, 4, 1);
        assertNotNull(ground);
        assertNull(ground.getUserData());
        // fixture shape half-extents match
        var f = ground.getFixtureList();
        assertNotNull(f);
    }

    /**
     * getItemType returns null for null or unknown userData
     */
    @Test
    void testGetItemTypeAndIsMutable() {
        Body b = world.createBody(new org.jbox2d.dynamics.BodyDef());
        assertNull(PhysicsFactory.getItemType(b));
        assertFalse(PhysicsFactory.isMutable(b));

        b.setUserData(ItemType.BOX);
        assertEquals(ItemType.BOX, PhysicsFactory.getItemType(b));
        assertFalse(PhysicsFactory.isMutable(b));

        var info = new PhysicsFactory.ItemInfo(ItemType.BALLOON, "x", true, "tgt");
        b.setUserData(info);
        assertEquals(ItemType.BALLOON, PhysicsFactory.getItemType(b));
        assertTrue(PhysicsFactory.isMutable(b));
    }

    /**
     * destroyBody should remove the body from the world
     */
    @Test
    void testDestroyBody() {
        Body b = factory.createGround(0, 0, 2, 2);
        assertNotNull(world.getBodyList());
        factory.destroyBody(b);
        // after destroy, world body list no longer contains b
        for (Body w = world.getBodyList(); w != null; w = w.getNext()) {
            assertNotSame(b, w);
        }
    }

    /**
     * isSpaceFree: empty world always free
     */
    @Test
    void testIsSpaceFreeEmpty() {
        assertTrue(PhysicsFactory.isSpaceFree(5, 5, ItemType.PLANK));
    }

    /**
     * placing a body makes space not free at same location
     */
    @Test
    void testIsSpaceFreeCollision() {
        Body a = factory.createBody(10, 10, 0, ItemType.BOX, "", false);
        // now test same spot
        boolean free = PhysicsFactory.isSpaceFree(10, 10, ItemType.BOX, null);
        assertFalse(free, "Should detect collision");
        // exclude that body returns free
        assertTrue(PhysicsFactory.isSpaceFree(10, 10, ItemType.BOX, a));
        // different spot is free
        assertTrue(PhysicsFactory.isSpaceFree(20, 20, ItemType.BOX, null));
    }

    /**
     * zones always free regardless of other bodies
     */
    @Test
    void testIsSpaceFreeZones() {
        factory.createBody(0, 0, 0, ItemType.WIN_ZONE, "", false);
        factory.createBody(0, 0, 0, ItemType.NO_PLACE_ZONE, "", false);
        assertTrue(PhysicsFactory.isSpaceFree(0, 0, ItemType.WIN_ZONE));
        assertTrue(PhysicsFactory.isSpaceFree(0, 0, ItemType.NO_PLACE_ZONE));
    }
}
