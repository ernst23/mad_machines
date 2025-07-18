package mm.controller;

import mm.controller.WinConditionChecker.SimulationResult;
import mm.controller.WinConditionChecker.WinCheckResult;
import mm.model.Item;
import mm.model.ItemType;
import mm.model.Level;
import mm.service.PhysicsFactory;
import org.jbox2d.common.Vec2;
import org.jbox2d.dynamics.Body;
import org.jbox2d.dynamics.BodyDef;
import org.jbox2d.dynamics.World;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit test class for the {@code WinConditionChecker} class.
 * This class contains test methods to verify the behavior and functionality of
 * the {@code WinConditionChecker} when validating win conditions in different game scenarios.
 */
class WinConditionCheckerTest {

    /**
     * Hilfsmethode zum Erzeugen eines Body mit gesetztem ItemInfo-UserData.
     */
    private static Body makeBody(World world, float x, float y, ItemType type, String id) {
        BodyDef def = new BodyDef();
        def.position.set(new Vec2(x, y));
        Body b = world.createBody(def);
        // ItemInfo entspricht dem, wie PhysicsFactory Bodies taggt
        PhysicsFactory.ItemInfo info =
                new PhysicsFactory.ItemInfo(type, id != null ? id : "", false);
        b.setUserData(info);
        return b;
    }

    /**
     * Tests the behavior of the {@code WinConditionChecker} when validating a level that does not
     * contain any win zones.
     *
     * <p>The test ensures that when a level has no win zones, the win condition check will correctly
     * fail and return a {@link SimulationResult#FAILED} result. It also verifies that the win
     * status is set to {@code false}.
     * <p>
     * Preconditions:
     * - A {@code Level} instance is initialized without any items of type {@code WIN_ZONE}.
     * - The check is performed in a basic simulation (indicated by the {@code false} flag).
     * <p>
     * Verifications:
     * - The result of the win condition check is {@code SimulationResult.FAILED}.
     * - The win status is {@code false}.
     */
    @Test
    void whenNoWinZones_thenFailed() {
        World world = new World(new Vec2(0, 0));
        Level level = new Level("lvl");            // keine WIN_ZONE im Level
        WinConditionChecker checker = new WinConditionChecker();
        WinCheckResult res = checker.checkWinStatus(world, level, false);
        assertEquals(SimulationResult.FAILED, res.getResult());
        assertFalse(res.isWin());
    }

    /**
     * Tests the behavior of the {@code WinConditionChecker} when a level contains a WIN_ZONE
     * but no bodies exist in the world within the simulation.
     * <p>
     * The test sets up a level with a single WIN_ZONE item and examines the result of the win
     * condition check under these circumstances. Since no bodies are present, the win condition
     * cannot be satisfied, leading to a timeout result.
     * <p>
     * Verifies the following outcomes:
     * - The result of the {@code checkWinStatus} method is {@code SimulationResult.TIMEOUT}.
     * - The win status, as indicated by {@code res.isWin()}, is false.
     */
    @Test
    void whenZoneExistsButNoBodies_thenTimeout() {
        World world = new World(new Vec2(0, 0));
        Level level = new Level("lvl");
        Item zone = new Item(ItemType.WIN_ZONE, 1f, 2f, 0, "zone");
        zone.setTargetId("t1");
        level.addItem(zone);

        WinConditionChecker checker = new WinConditionChecker();
        WinCheckResult res = checker.checkWinStatus(world, level, true);
        assertEquals(SimulationResult.TIMEOUT, res.getResult());
        assertFalse(res.isWin());
    }

    /**
     * Tests the behavior of the {@code WinConditionChecker} when the target object is positioned
     * inside a designated win zone.
     * <p>
     * Preconditions:
     * - A {@link World} instance is initialized with a win zone and a target body placed
     * within the same coordinates.
     * - A {@link Level} instance contains a {@code WIN_ZONE} item with a corresponding target ID
     * that matches the target body.
     * <p>
     * Verifications:
     * - The result of the win condition check is {@code SimulationResult.WIN}.
     * - The retrieved win status is {@code true}, indicating the level's win condition is met.
     */
    @Test
    void whenTargetInsideZone_thenWin() {
        World world = new World(new Vec2(0, 0));
        // Erzeuge Bodies: erst Zone, dann Target
        makeBody(world, 5f, 5f, ItemType.WIN_ZONE, null);
        makeBody(world, 5f, 5f, ItemType.BOX, "tgt1");

        Level level = new Level("lvl");
        Item zoneItem = new Item(ItemType.WIN_ZONE, 5f, 5f, 0, null);
        zoneItem.setTargetId("tgt1");
        level.addItem(zoneItem);
        // Ein Target-Item ins Level (wird nur zur Vollständigkeit benötigt)
        Item targetItem = new Item(ItemType.BOX, 5f, 5f, 0, "tgt1");
        level.addItem(targetItem);

        WinConditionChecker checker = new WinConditionChecker();
        WinCheckResult res = checker.checkWinStatus(world, level, false);
        assertEquals(SimulationResult.WIN, res.getResult());
        assertTrue(res.isWin());
    }
}
