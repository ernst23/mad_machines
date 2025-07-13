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

    @Test
    void whenNoWinZones_thenFailed() {
        World world = new World(new Vec2(0, 0));
        Level level = new Level("lvl");            // keine WIN_ZONE im Level
        WinConditionChecker checker = new WinConditionChecker();
        WinCheckResult res = checker.checkWinStatus(world, level, false);
        assertEquals(SimulationResult.FAILED, res.getResult());
        assertFalse(res.isWin());
    }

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
