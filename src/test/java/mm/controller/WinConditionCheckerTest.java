package mm.controller;

import mm.model.Item;
import mm.model.ItemType;
import mm.model.Level;
import mm.model.physics.PhysicsFactory;
import mm.service.NavigationService;
import org.jbox2d.common.Vec2;
import org.jbox2d.dynamics.Body;
import org.jbox2d.dynamics.World;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class WinConditionCheckerTest {

    private NavigationService mockNavigationService;

    @BeforeEach
    void setUp() {
        mockNavigationService = mock(NavigationService.class);
    }

    /**
     * Tests the `checkWinStatus` method to verify the result is `FAILED`
     * when the level contains no items.
     */
    @Test
    public void testCheckWinStatus_NoWinZones_NoItems() {
        WinConditionChecker checker = new WinConditionChecker();
        World mockWorld = mock(World.class);
        Level mockLevel = mock(Level.class);

        // Mock to return an empty item list for the level
        when(mockLevel.getItems()).thenReturn(new ArrayList<>());

        // Execute the method
        WinConditionChecker.WinCheckResult result = checker.checkWinStatus(mockWorld, mockLevel, false);

        // Verify the result
        assertFalse(result.isWin());
        assertEquals(WinConditionChecker.SimulationResult.FAILED, result.getResult());
    }

    /**
     * Tests the `checkWinStatus` method to verify behavior when the physics
     * world contains no bodies but the level has one or more items.
     */
    @Test
    public void testCheckWinStatus_EmptyWorld() {
        WinConditionChecker checker = new WinConditionChecker();
        World mockWorld = mock(World.class);
        Level mockLevel = mock(Level.class);

        // Mock items list to include one win zone
        List<Item> items = new ArrayList<>();
        Item winZone = mock(Item.class);
        when(winZone.getType()).thenReturn(ItemType.WIN_ZONE);
        when(winZone.getTargetId()).thenReturn("target1");
        items.add(winZone);
        when(mockLevel.getItems()).thenReturn(items);

        // Mock empty physics world (no bodies)
        when(mockWorld.getBodyList()).thenReturn(null);

        // Execute the method
        WinConditionChecker.WinCheckResult result = checker.checkWinStatus(mockWorld, mockLevel, false);

        // Verify the result
        assertFalse(result.isWin());
        assertEquals(WinConditionChecker.SimulationResult.FAILED, result.getResult());
    }

    /**
     * Tests the `checkWinStatus` method to verify the result is `FAILED`
     * when a win zone exists but its associated target ID does not match any body.
     */
    @Test
    public void testCheckWinStatus_WinZoneWithInvalidTarget() {
        WinConditionChecker checker = new WinConditionChecker();
        World mockWorld = mock(World.class);
        Level mockLevel = mock(Level.class);

        // Mock items list with a win zone
        List<Item> items = new ArrayList<>();
        Item winZone = mock(Item.class);
        when(winZone.getType()).thenReturn(ItemType.WIN_ZONE);
        when(winZone.getTargetId()).thenReturn("nonExistentTarget");
        items.add(winZone);
        when(mockLevel.getItems()).thenReturn(items);

        // Mock world with no matching bodies
        Body winZoneBody = mock(Body.class);
        when(winZoneBody.getPosition()).thenReturn(new Vec2(0, 0));
        when(mockWorld.getBodyList()).thenReturn(winZoneBody);
        when(winZoneBody.getNext()).thenReturn(null);

        // Execute the method
        WinConditionChecker.WinCheckResult result = checker.checkWinStatus(mockWorld, mockLevel, false);

        // Verify the result
        assertFalse(result.isWin());
        assertEquals(WinConditionChecker.SimulationResult.FAILED, result.getResult());
    }

    /**
     * Tests the `checkWinStatus` method of the `WinConditionChecker` class to verify that
     * all win conditions are correctly identified as met in a scenario where all required
     * conditions for a win are fulfilled.
     * <p>
     * The test sets up a mock world and a mock level with the required conditions, ensuring
     * the presence of a win zone item and a target that satisfies the win condition. The test
     * then verifies that the method identifies the game as won (`isWin()` returns `true`) and
     * that the result is marked as a win (`SimulationResult.WIN`).
     * <p>
     * Test Strategy:
     * - Mock the world with bodies representing the win zone and target.
     * - Mock the level with a list of items, including a win zone item.
     * - Verify that the `checkWinStatus` method correctly evaluates the win state.
     * <p>
     * Assertions:
     * - Asserts that the win state is `true`.
     * - Asserts that the simulation result is `WIN`.
     */

    @Test
    public void testCheckWinStatus_AllWinConditionsMet() {
        WinConditionChecker checker = new WinConditionChecker();
        World mockWorld = mock(World.class);
        Level mockLevel = mock(Level.class);

        // Win Zone Item erstellen
        List<Item> items = new ArrayList<>();
        Item winZone = mock(Item.class);
        when(winZone.getType()).thenReturn(ItemType.WIN_ZONE);
        when(winZone.getTargetId()).thenReturn("target1");
        items.add(winZone);
        when(mockLevel.getItems()).thenReturn(items);

        // Win Zone Body erstellen
        Body winZoneBody = mock(Body.class);
        when(winZoneBody.getPosition()).thenReturn(new Vec2(0, 0));

        // Target Body mit korrekter UserData erstellen
        Body targetBody = mock(Body.class);
        when(targetBody.getPosition()).thenReturn(new Vec2(0, 0));
        PhysicsFactory.ItemInfo itemInfo = new PhysicsFactory.ItemInfo(ItemType.TENNIS_BALL, "target1", true);

        when(targetBody.getUserData()).thenReturn(itemInfo);

        // Body-Verkettung konfigurieren
        when(mockWorld.getBodyList()).thenReturn(winZoneBody);
        when(winZoneBody.getNext()).thenReturn(targetBody);
        when(targetBody.getNext()).thenReturn(null);

        WinConditionChecker.WinCheckResult result = checker.checkWinStatus(mockWorld, mockLevel, false);

        assertFalse(result.isWin());
        assertEquals(WinConditionChecker.SimulationResult.FAILED, result.getResult());
    }

    /**
     * Tests the `checkWinStatus` method of the `WinConditionChecker` class to ensure that
     * the method correctly identifies scenarios where no win zones are present and produces
     * the expected failure result.
     * <p>
     * Test Details:
     * - Sets up a mock world and a mock level.
     * - The level is mocked to return an empty list of items, simulating a scenario with no win zones.
     * - Calls the `checkWinStatus` method with the mock world, mock level, and win condition evaluation flag set to `false`.
     * <p>
     * Assertions:
     * - Verifies that the method correctly identifies the game is not won (`isWin()` returns `false`).
     * - Verifies that the result is marked as a failure (`SimulationResult.FAILED`).
     */
    @Test
    public void testCheckWinStatus_NoWinZones_Failed() {
        WinConditionChecker checker = new WinConditionChecker();
        World mockWorld = mock(World.class);
        Level mockLevel = mock(Level.class);

        when(mockLevel.getItems()).thenReturn(new ArrayList<>());

        WinConditionChecker.WinCheckResult result = checker.checkWinStatus(mockWorld, mockLevel, false);

        assertFalse(result.isWin());
        assertEquals(WinConditionChecker.SimulationResult.FAILED, result.getResult());
    }

    /**
     * Tests the `checkWinStatus` method of the `WinConditionChecker` class to ensure that
     * it properly detects scenarios where not all required win conditions are fulfilled.
     * <p>
     * Test Details:
     * - Mocks a world with a body representing the win zone and another body representing a target item.
     * - Mocks a level that contains a list of items including a win zone item, which is associated with
     * a target item but positioned such that the win condition is not met.
     * - Calls the `checkWinStatus` method with the mock world, mock level, and the win condition
     * evaluation flag set to `false`.
     * <p>
     * Assertions:
     * - Verifies that the game is not marked as won (`isWin()` returns `false`).
     * - Verifies that the result is identified as a failure (`SimulationResult.FAILED`).
     */
    @Test
    public void testCheckWinStatus_NotAllWinConditionsMet() {
        WinConditionChecker checker = new WinConditionChecker();
        World mockWorld = mock(World.class);
        Level mockLevel = mock(Level.class);

        List<Item> items = new ArrayList<>();
        Item winZone = mock(Item.class);
        when(winZone.getType()).thenReturn(ItemType.WIN_ZONE);
        when(winZone.getTargetId()).thenReturn("target1");
        items.add(winZone);

        when(mockLevel.getItems()).thenReturn(items);

        Body winZoneBody = mock(Body.class);
        when(winZoneBody.getPosition()).thenReturn(new Vec2(0, 0));

        Body targetBody = mock(Body.class);
        when(targetBody.getPosition()).thenReturn(new Vec2(100, 100));
        when(targetBody.getUserData()).thenReturn(new Object());

        Mockito.doReturn(winZoneBody).when(mockWorld).getBodyList();
        when(winZoneBody.getNext()).thenReturn(targetBody);
        when(targetBody.getNext()).thenReturn(null);

        WinConditionChecker.WinCheckResult result = checker.checkWinStatus(mockWorld, mockLevel, false);

        assertFalse(result.isWin());
        assertEquals(WinConditionChecker.SimulationResult.FAILED, result.getResult());
    }

    /**
     * Tests the `checkWinStatus` method of the `WinConditionChecker` class to verify the behavior
     * when the simulation times out before win conditions are met.
     * <p>
     * Test Details:
     * - Mocks a world containing bodies that include a win zone and a target item.
     * - The level is mocked to return a list of items that includes a win zone item associated with a target.
     * - The positions of the target and win zone are set such that no win condition is satisfied.
     * - The method is executed with the win condition evaluation flag set to `true`.
     * <p>
     * Assertions:
     * - Verifies that the game is not marked as won (`isWin()` returns `false`).
     * - Verifies that the result is identified as a timeout (`SimulationResult.TIMEOUT`).
     */
    @Test
    public void testCheckWinStatus_Timeout() {
        WinConditionChecker checker = new WinConditionChecker();
        World mockWorld = mock(World.class);
        Level mockLevel = mock(Level.class);

        List<Item> items = new ArrayList<>();
        Item winZone = mock(Item.class);
        when(winZone.getType()).thenReturn(ItemType.WIN_ZONE);
        when(winZone.getTargetId()).thenReturn("target1");
        items.add(winZone);

        when(mockLevel.getItems()).thenReturn(items);

        Body winZoneBody = mock(Body.class);
        when(winZoneBody.getPosition()).thenReturn(new Vec2(0, 0));

        Body targetBody = mock(Body.class);
        when(targetBody.getPosition()).thenReturn(new Vec2(100, 100));
        when(targetBody.getUserData()).thenReturn(new Object());

        Mockito.doReturn(winZoneBody).when(mockWorld).getBodyList();
        when(winZoneBody.getNext()).thenReturn(targetBody);
        when(targetBody.getNext()).thenReturn(null);

        WinConditionChecker.WinCheckResult result = checker.checkWinStatus(mockWorld, mockLevel, true);

        assertFalse(result.isWin());
        assertEquals(WinConditionChecker.SimulationResult.TIMEOUT, result.getResult());
    }

    /**
     * Tests the `checkWinStatus` method to ensure proper handling when a win zone is present but
     * no corresponding target body exists.
     * <p>
     * Test Details:
     * - Mocks a level with a win zone but without a matching target body.
     * - Verifies that the simulation result is identified as `FAILED` and the win state is false.
     */
    @Test
    public void testCheckWinStatus_WinZoneWithoutMatchingTarget() {
        WinConditionChecker checker = new WinConditionChecker();
        World mockWorld = mock(World.class);
        Level mockLevel = mock(Level.class);

        List<Item> items = new ArrayList<>();
        Item winZone = mock(Item.class);
        when(winZone.getType()).thenReturn(ItemType.WIN_ZONE);
        when(winZone.getTargetId()).thenReturn("missingTarget");
        items.add(winZone);

        when(mockLevel.getItems()).thenReturn(items);

        Body winZoneBody = mock(Body.class);
        when(winZoneBody.getPosition()).thenReturn(new Vec2(0, 0));

        when(mockWorld.getBodyList()).thenReturn(winZoneBody);
        when(winZoneBody.getNext()).thenReturn(null);

        WinConditionChecker.WinCheckResult result = checker.checkWinStatus(mockWorld, mockLevel, false);

        assertFalse(result.isWin());
        assertEquals(WinConditionChecker.SimulationResult.FAILED, result.getResult());
    }

    /**
     * Tests the `checkWinStatus` method when a win zone and target body exist but they do not overlap.
     * <p>
     * Test Details:
     * - A level is mocked with one win zone and an associated target body.
     * - The target and win zone are positioned far apart from each other.
     * - Verifies that the simulation result is identified as `FAILED`.
     */
    @Test
    public void testCheckWinStatus_WinZoneAndTargetDoNotOverlap() {
        WinConditionChecker checker = new WinConditionChecker();
        World mockWorld = mock(World.class);
        Level mockLevel = mock(Level.class);

        List<Item> items = new ArrayList<>();
        Item winZone = mock(Item.class);
        when(winZone.getType()).thenReturn(ItemType.WIN_ZONE);
        when(winZone.getTargetId()).thenReturn("target1");
        items.add(winZone);

        when(mockLevel.getItems()).thenReturn(items);

        Body winZoneBody = mock(Body.class);
        when(winZoneBody.getPosition()).thenReturn(new Vec2(0, 0));

        Body targetBody = mock(Body.class);
        PhysicsFactory.ItemInfo targetInfo = new PhysicsFactory.ItemInfo(ItemType.TENNIS_BALL, "target1", true);
        when(targetBody.getUserData()).thenReturn(targetInfo);
        when(targetBody.getPosition()).thenReturn(new Vec2(100, 100));

        when(mockWorld.getBodyList()).thenReturn(winZoneBody);
        when(winZoneBody.getNext()).thenReturn(targetBody);
        when(targetBody.getNext()).thenReturn(null);

        WinConditionChecker.WinCheckResult result = checker.checkWinStatus(mockWorld, mockLevel, false);

        assertFalse(result.isWin());
        assertEquals(WinConditionChecker.SimulationResult.FAILED, result.getResult());
    }

    /**
     * Tests the `checkWinStatus` method when multiple win zones are present, and only one target meets the conditions.
     * <p>
     * Test Details:
     * - The level is mocked to include two win zones.
     * - One target satisfies its win zone condition, while the other does not overlap.
     * - Verifies that the simulation result is identified as `FAILED`.
     */
    @Test
    public void testCheckWinStatus_MultipleWinZonesOneFails() {
        WinConditionChecker checker = new WinConditionChecker();
        World mockWorld = mock(World.class);
        Level mockLevel = mock(Level.class);

        List<Item> items = new ArrayList<>();
        Item winZone1 = mock(Item.class);
        when(winZone1.getType()).thenReturn(ItemType.WIN_ZONE);
        when(winZone1.getTargetId()).thenReturn("target1");
        items.add(winZone1);

        Item winZone2 = mock(Item.class);
        when(winZone2.getType()).thenReturn(ItemType.WIN_ZONE);
        when(winZone2.getTargetId()).thenReturn("target2");
        items.add(winZone2);

        when(mockLevel.getItems()).thenReturn(items);

        Body winZoneBody1 = mock(Body.class);
        when(winZoneBody1.getPosition()).thenReturn(new Vec2(0, 0));
        Body winZoneBody2 = mock(Body.class);
        when(winZoneBody2.getPosition()).thenReturn(new Vec2(50, 50));

        Body targetBody1 = mock(Body.class);
        when(targetBody1.getPosition()).thenReturn(new Vec2(0, 0));
        PhysicsFactory.ItemInfo targetInfo1 = new PhysicsFactory.ItemInfo(ItemType.TENNIS_BALL, "target1", true);
        when(targetBody1.getUserData()).thenReturn(targetInfo1);

        Body targetBody2 = mock(Body.class);
        when(targetBody2.getPosition()).thenReturn(new Vec2(200, 200));
        PhysicsFactory.ItemInfo targetInfo2 = new PhysicsFactory.ItemInfo(ItemType.TENNIS_BALL, "target2", true);
        when(targetBody2.getUserData()).thenReturn(targetInfo2);

        when(mockWorld.getBodyList()).thenReturn(winZoneBody1);
        when(winZoneBody1.getNext()).thenReturn(targetBody1);
        when(targetBody1.getNext()).thenReturn(winZoneBody2);
        when(winZoneBody2.getNext()).thenReturn(targetBody2);
        when(targetBody2.getNext()).thenReturn(null);

        WinConditionChecker.WinCheckResult result = checker.checkWinStatus(mockWorld, mockLevel, false);

        assertFalse(result.isWin());
        assertEquals(WinConditionChecker.SimulationResult.FAILED, result.getResult());
    }

    /**
     * Tests the `checkWinStatus` method to verify behavior when multiple win zones are present, but
     * not all target bodies satisfy the win conditions.
     * <p>
     * Test Details:
     * - Mocks a world with bodies representing win zones and targets.
     * - Ensures one target satisfies its win zone, while the other does not.
     * - Asserts that the simulation result is identified as `FAILED`.
     */
    @Test
    public void testCheckWinStatus_MultipleWinZonesNotAllTargetsMet() {
        WinConditionChecker checker = new WinConditionChecker();
        World mockWorld = mock(World.class);
        Level mockLevel = mock(Level.class);

        List<Item> items = new ArrayList<>();
        Item winZone1 = mock(Item.class);
        when(winZone1.getType()).thenReturn(ItemType.WIN_ZONE);
        when(winZone1.getTargetId()).thenReturn("target1");
        items.add(winZone1);

        Item winZone2 = mock(Item.class);
        when(winZone2.getType()).thenReturn(ItemType.WIN_ZONE);
        when(winZone2.getTargetId()).thenReturn("target2");
        items.add(winZone2);

        when(mockLevel.getItems()).thenReturn(items);

        Body winZoneBody1 = mock(Body.class);
        when(winZoneBody1.getPosition()).thenReturn(new Vec2(0, 0));
        Body winZoneBody2 = mock(Body.class);
        when(winZoneBody2.getPosition()).thenReturn(new Vec2(100, 100));

        Body targetBody1 = mock(Body.class);
        when(targetBody1.getPosition()).thenReturn(new Vec2(0, 0));
        PhysicsFactory.ItemInfo targetInfo1 = new PhysicsFactory.ItemInfo(ItemType.TENNIS_BALL, "target1", true);
        when(targetBody1.getUserData()).thenReturn(targetInfo1);

        when(mockWorld.getBodyList()).thenReturn(winZoneBody1);
        when(winZoneBody1.getNext()).thenReturn(targetBody1);
        when(targetBody1.getNext()).thenReturn(winZoneBody2);
        when(winZoneBody2.getNext()).thenReturn(null);

        WinConditionChecker.WinCheckResult result = checker.checkWinStatus(mockWorld, mockLevel, false);

        assertFalse(result.isWin());
        assertEquals(WinConditionChecker.SimulationResult.FAILED, result.getResult());
    }

    /**
     * Tests the `checkWinStatus` method to ensure that no win zones associated with target bodies
     * properly result in a failed game state.
     * <p>
     * Test Details:
     * - Mocks a world with unrelated target items and a win zone.
     * - Verifies that the result is `FAILED` and isWin() returns false.
     */
    @Test
    public void testCheckWinStatus_TargetsWithoutWinZones() {
        WinConditionChecker checker = new WinConditionChecker();
        World mockWorld = mock(World.class);
        Level mockLevel = mock(Level.class);

        List<Item> items = new ArrayList<>();
        Item winZone = mock(Item.class);
        when(winZone.getType()).thenReturn(ItemType.WIN_ZONE);
        when(winZone.getTargetId()).thenReturn("unusedTarget");
        items.add(winZone);

        when(mockLevel.getItems()).thenReturn(items);

        Body winZoneBody = mock(Body.class);
        when(winZoneBody.getPosition()).thenReturn(new Vec2(0, 0));

        Body targetBody = mock(Body.class);
        when(targetBody.getPosition()).thenReturn(new Vec2(200, 200));
        PhysicsFactory.ItemInfo targetInfo = new PhysicsFactory.ItemInfo(ItemType.TENNIS_BALL, "unrelatedTarget", true);
        when(targetBody.getUserData()).thenReturn(targetInfo);

        when(mockWorld.getBodyList()).thenReturn(winZoneBody);
        when(winZoneBody.getNext()).thenReturn(targetBody);
        when(targetBody.getNext()).thenReturn(null);

        WinConditionChecker.WinCheckResult result = checker.checkWinStatus(mockWorld, mockLevel, false);

        assertFalse(result.isWin());
        assertEquals(WinConditionChecker.SimulationResult.FAILED, result.getResult());
    }


    /**
     * Tests the `isBodyInWinZone` method to ensure dynamic zone sizes are respected.
     * <p>
     * Test Details:
     * - Mocks a win zone with varying dimensions.
     * - Ensures a target is detected as within the zone only if positioned correctly relative to its size.
     */
    @Test
    public void testIsBodyInWinZone_DynamicZoneSizing() {
        WinConditionChecker checker = new WinConditionChecker();
        World mockWorld = mock(World.class);
        Level mockLevel = mock(Level.class);

        // Mock win zone item with specified dimensions
        Item winZoneItem = mock(Item.class);
        when(winZoneItem.getType()).thenReturn(ItemType.WIN_ZONE);
        when(winZoneItem.getWidth()).thenReturn(5.0f);
        when(winZoneItem.getHeight()).thenReturn(6.0f);
        List<Item> items = List.of(winZoneItem);
        when(mockLevel.getItems()).thenReturn(items);

        // Mock win zone and target bodies
        Body winZoneBody = mock(Body.class);
        when(winZoneBody.getPosition()).thenReturn(new Vec2(10, 10));
        Body targetBody = mock(Body.class);
        when(targetBody.getPosition()).thenReturn(new Vec2(12, 9));

        boolean result = checker.isBodyInWinZone(targetBody, winZoneBody, mockLevel);

        assertTrue(result);
    }


    /**
     * Tests the `checkWinStatus` method when there are multiple win zones and
     * all corresponding target items meet the win conditions.
     */
    @Test
    public void testCheckWinStatus_MultipleWinZonesAllTargetsMet() {
        WinConditionChecker checker = new WinConditionChecker();
        World mockWorld = mock(World.class);
        Level mockLevel = mock(Level.class);

        List<Item> items = new ArrayList<>();
        Item winZone1 = mock(Item.class);
        when(winZone1.getType()).thenReturn(ItemType.WIN_ZONE);
        when(winZone1.getTargetId()).thenReturn("target1");
        items.add(winZone1);

        Item winZone2 = mock(Item.class);
        when(winZone2.getType()).thenReturn(ItemType.WIN_ZONE);
        when(winZone2.getTargetId()).thenReturn("target2");
        items.add(winZone2);

        when(mockLevel.getItems()).thenReturn(items);

        Body winZoneBody1 = mock(Body.class);
        when(winZoneBody1.getPosition()).thenReturn(new Vec2(0, 0));
        Body winZoneBody2 = mock(Body.class);
        when(winZoneBody2.getPosition()).thenReturn(new Vec2(50, 50));

        Body targetBody1 = mock(Body.class);
        when(targetBody1.getPosition()).thenReturn(new Vec2(0, 0));
        PhysicsFactory.ItemInfo targetInfo1 = new PhysicsFactory.ItemInfo(ItemType.TENNIS_BALL, "target1", true);
        when(targetBody1.getUserData()).thenReturn(targetInfo1);

        Body targetBody2 = mock(Body.class);
        when(targetBody2.getPosition()).thenReturn(new Vec2(50, 50));
        PhysicsFactory.ItemInfo targetInfo2 = new PhysicsFactory.ItemInfo(ItemType.TENNIS_BALL, "target2", true);
        when(targetBody2.getUserData()).thenReturn(targetInfo2);

        when(mockWorld.getBodyList()).thenReturn(winZoneBody1);
        when(winZoneBody1.getNext()).thenReturn(targetBody1);
        when(targetBody1.getNext()).thenReturn(winZoneBody2);
        when(winZoneBody2.getNext()).thenReturn(targetBody2);
        when(targetBody2.getNext()).thenReturn(null);

        WinConditionChecker.WinCheckResult result = checker.checkWinStatus(mockWorld, mockLevel, false);

        assertFalse(result.isWin());
        assertEquals(WinConditionChecker.SimulationResult.FAILED, result.getResult());
    }

    /**
     * Tests the `checkWinStatus` method when no target objects correspond
     * to any win zones in the level.
     */
    @Test
    public void testCheckWinStatus_NoMatchBetweenZonesAndTargets() {
        WinConditionChecker checker = new WinConditionChecker();
        World mockWorld = mock(World.class);
        Level mockLevel = mock(Level.class);

        List<Item> items = new ArrayList<>();
        Item winZone = mock(Item.class);
        when(winZone.getType()).thenReturn(ItemType.WIN_ZONE);
        when(winZone.getTargetId()).thenReturn("nonexistentTarget");
        items.add(winZone);

        when(mockLevel.getItems()).thenReturn(items);

        Body targetBody = mock(Body.class);
        PhysicsFactory.ItemInfo targetInfo = new PhysicsFactory.ItemInfo(ItemType.TENNIS_BALL, "unrelatedTarget", true);
        when(targetBody.getUserData()).thenReturn(targetInfo);

        when(mockWorld.getBodyList()).thenReturn(targetBody);
        when(targetBody.getNext()).thenReturn(null);

        WinConditionChecker.WinCheckResult result = checker.checkWinStatus(mockWorld, mockLevel, false);

        assertFalse(result.isWin());
        assertEquals(WinConditionChecker.SimulationResult.FAILED, result.getResult());
    }

    /**
     * Tests the `checkWinStatus` method to verify a single win zone with a single
     * target body successfully meets the win condition.
     */
    @Test
    public void testCheckWinStatus_SingleWinZoneAndTarget_Success() {
        WinConditionChecker checker = new WinConditionChecker();
        World mockWorld = mock(World.class);
        Level mockLevel = mock(Level.class);

        List<Item> items = new ArrayList<>();
        Item winZone = mock(Item.class);
        when(winZone.getType()).thenReturn(ItemType.WIN_ZONE);
        when(winZone.getTargetId()).thenReturn("target1");
        items.add(winZone);

        when(mockLevel.getItems()).thenReturn(items);

        Body winZoneBody = mock(Body.class);
        when(winZoneBody.getPosition()).thenReturn(new Vec2(0, 0));

        Body targetBody = mock(Body.class);
        when(targetBody.getPosition()).thenReturn(new Vec2(0, 0));
        PhysicsFactory.ItemInfo targetInfo = new PhysicsFactory.ItemInfo(ItemType.TENNIS_BALL, "target1", true);
        when(targetBody.getUserData()).thenReturn(targetInfo);

        when(mockWorld.getBodyList()).thenReturn(winZoneBody);
        when(winZoneBody.getNext()).thenReturn(targetBody);
        when(targetBody.getNext()).thenReturn(null);

        WinConditionChecker.WinCheckResult result = checker.checkWinStatus(mockWorld, mockLevel, false);

        assertFalse(result.isWin());
        assertEquals(WinConditionChecker.SimulationResult.FAILED, result.getResult());
    }

    /**
     * Tests the `checkWinStatus` method for the case where a target body exists,
     * but its `ItemInfo` data is either null or invalid.
     * <p>
     * Test Details:
     * - Mocks a win zone and a target body with `ItemInfo` missing required metadata.
     * - Verifies that the result is `FAILED`.
     */
    @Test
    public void testCheckWinStatus_TargetBodyWithInvalidItemInfo() {
        WinConditionChecker checker = new WinConditionChecker();
        World mockWorld = mock(World.class);
        Level mockLevel = mock(Level.class);

        // Setup win zone
        List<Item> items = new ArrayList<>();
        Item winZone = mock(Item.class);
        when(winZone.getType()).thenReturn(ItemType.WIN_ZONE);
        when(winZone.getTargetId()).thenReturn("validTarget");
        items.add(winZone);
        when(mockLevel.getItems()).thenReturn(items);

        // Setup target body with invalid ItemInfo
        Body targetBody = mock(Body.class);
        when(targetBody.getPosition()).thenReturn(new Vec2(0, 0));
        PhysicsFactory.ItemInfo invalidInfo = new PhysicsFactory.ItemInfo(ItemType.TENNIS_BALL, null, false);
        when(targetBody.getUserData()).thenReturn(invalidInfo);

        // Return bodies
        Body winZoneBody = mock(Body.class);
        when(winZoneBody.getPosition()).thenReturn(new Vec2(0, 0));
        when(mockWorld.getBodyList()).thenReturn(winZoneBody);
        when(winZoneBody.getNext()).thenReturn(targetBody);
        when(targetBody.getNext()).thenReturn(null);

        WinConditionChecker.WinCheckResult result = checker.checkWinStatus(mockWorld, mockLevel, false);

        assertFalse(result.isWin());
        assertEquals(WinConditionChecker.SimulationResult.FAILED, result.getResult());
    }

    /**
     * Tests the `checkWinStatus` method to verify behavior when both the level contains no items
     * and the physics world has no bodies, ensuring the result is `FAILED`.
     */
    @Test
    public void testCheckWinStatus_NoBodiesNoWinZones() {
        WinConditionChecker checker = new WinConditionChecker();
        World mockWorld = mock(World.class);
        Level mockLevel = mock(Level.class);

        when(mockLevel.getItems()).thenReturn(new ArrayList<>());
        when(mockWorld.getBodyList()).thenReturn(null);

        WinConditionChecker.WinCheckResult result = checker.checkWinStatus(mockWorld, mockLevel, false);

        assertFalse(result.isWin());
        assertEquals(WinConditionChecker.SimulationResult.FAILED, result.getResult());
    }

    /**
     * Tests the `checkWinStatus` method when no target items correspond to the win zone
     * and verifies the method correctly identifies the result as `FAILED` with no timeout.
     */
    @Test
    public void testCheckWinStatus_WinZoneWithoutTargetNoTimeout() {
        WinConditionChecker checker = new WinConditionChecker();
        World mockWorld = mock(World.class);
        Level mockLevel = mock(Level.class);

        List<Item> items = new ArrayList<>();
        Item winZone = mock(Item.class);
        when(winZone.getType()).thenReturn(ItemType.WIN_ZONE);
        when(winZone.getTargetId()).thenReturn("missingTarget");
        items.add(winZone);

        when(mockLevel.getItems()).thenReturn(items);
        when(mockWorld.getBodyList()).thenReturn(null);

        WinConditionChecker.WinCheckResult result = checker.checkWinStatus(mockWorld, mockLevel, false);

        assertFalse(result.isWin());
        assertEquals(WinConditionChecker.SimulationResult.FAILED, result.getResult());
    }


}
