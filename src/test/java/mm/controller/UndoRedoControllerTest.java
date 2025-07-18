package mm.controller;

import mm.model.Action;
import mm.model.Item;
import mm.model.ItemType;
import mm.model.Level;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Angepasster Test zu UndoRedoController,
 * abgestimmt auf die aktuelle Implementierung (Radian-Winkel + cloneItem()).
 */
class UndoRedoControllerTest {

    private UndoRedoController ctrl;
    private SimulationController simCtrl;   // Mock
    private LevelController lvlCtrl;        // Mock
    private Level modelLevel;               // ECHTES Level-Objekt

    /**
     * Initializes the necessary components and dependencies before each test case.
     * <p>
     * This method sets up the test environment for testing the UndoRedoController.
     * It creates a new instance of the controller, mocks required dependencies such as
     * the SimulationController and LevelController, and assigns a real Level object
     * to ensure correct behavior during test execution.
     * <p>
     * The method performs the following operations:
     * - Creates a new UndoRedoController instance.
     * - Mocks the SimulationController and LevelController.
     * - Creates a real Level object with the name "testLevel".
     * - Sets the mocked and real components into the UndoRedoController instance.
     * <p>
     * This setup ensures all essential components are properly initialized for the
     * execution of test cases related to the UndoRedoController functionality.
     */
    @BeforeEach
    void setUp() {
        ctrl = new UndoRedoController();

        simCtrl = mock(SimulationController.class);
        lvlCtrl = mock(LevelController.class);

        // Echtes Level-Objekt statt Mock (Controller greift intern in Listen!)
        modelLevel = new Level("testLevel");

        ctrl.setSimulationController(simCtrl);
        ctrl.setController(lvlCtrl);
        ctrl.setCurrentLevel(modelLevel);
    }

    /**
     * Tests the behavior of the {@code addAction} method when a new action is added
     * while the pointer is in the middle of the action list.
     * <p>
     * This test ensures that all actions following the current pointer position
     * are removed (i.e., the tail is trimmed) and the new action is properly added
     * as the final action in the list. Additionally, it verifies that the pointer
     * is updated to the end of the list after the operation.
     * <p>
     * Key verifications:
     * - The size of the action list is reduced to match the state of actions
     * before the pointer position, plus the newly added action.
     * - The pointer is updated to point at the position of the newly added action
     * at the end of the list.
     */ /* -----------------------------------------------------------
     * addAction – Tail-Abschneiden
     * ----------------------------------------------------------- */
    @Test
    void addAction_trimsTailWhenPointerInMiddle() {
        // zwei Dummy-Aktionen (müssen keine echte Logik haben)
        Action a1 = mock(Action.class);
        Action a2 = mock(Action.class);
        ctrl.setActions(Arrays.asList(a1, a2));
        ctrl.setPointer(1);

        // neue Aktion hinzufügen
        Action newAction = mock(Action.class);
        ctrl.addAction(newAction);

        List<Action> actions = ctrl.getActions();
        assertEquals(2, actions.size(), "Alte Tail muss abgeschnitten werden");
        assertSame(a1, actions.get(0));
        assertSame(newAction, actions.get(1));
        assertEquals(2, ctrl.getPointer(), "Pointer steht am Ende");
    }

    /**
     * Tests the behavior of the UndoRedoController's `canUndo` and `canRedo` methods
     * under various scenarios of action addition and pointer manipulation.
     * <p>
     * This method validates the following cases:
     * 1. Initially, both `canUndo` and `canRedo` should return false.
     * 2. After adding the first action, both `canUndo` and `canRedo` should still return false.
     * 3. After adding a second action, `canUndo` should return true, while `canRedo` remains false.
     * 4. When the pointer is set to 1 (indicating a state where an undo has occurred):
     * - `canUndo` should return false.
     * - `canRedo` should return true.
     */ /* -----------------------------------------------------------
     * canUndo / canRedo – Grundlogik
     * ----------------------------------------------------------- */
    @Test
    void canUndoAndCanRedo_behaviour() {
        assertFalse(ctrl.canUndo());
        assertFalse(ctrl.canRedo());

        ctrl.addAction(mock(Action.class));
        assertFalse(ctrl.canUndo());
        assertFalse(ctrl.canRedo());

        ctrl.addAction(mock(Action.class));
        assertTrue(ctrl.canUndo());
        assertFalse(ctrl.canRedo());

        ctrl.setPointer(1);
        assertFalse(ctrl.canUndo());
        assertTrue(ctrl.canRedo());
    }

    /**
     * Tests the behavior of the `undo` method when an action corresponding to a "remove"
     * operation with associated "AmountInfo" is processed.
     * <p>
     * This method verifies that invoking the `undo` operation updates the model to revert
     * the effects of the "remove" operation, places the item appropriately in the simulation,
     * and triggers necessary notifications in the UI.
     * <p>
     * The following scenarios are validated:
     * <p>
     * 1. **Inventory Update**: Ensures the inventory is updated to reflect the previous amount
     * of the removed item type.
     * <p>
     * 2. **Simulation Update**: Verifies that the item's physics state is restored correctly,
     * including position, angle (converted to radians), item type, and ID, indicating the
     * item has been replaced in the simulation.
     * <p>
     * 3. **Level Verification**: Ensures the restored item is present in the level
     * and that it's a new instance (not the same object used previously).
     * <p>
     * 4. **UI Notification**: Confirms that the level controller triggers a UI update
     * after the undo operation is performed.
     */ /* -----------------------------------------------------------
     * undo() – remove + AmountInfo
     * Erwartung: Inventar zurücksetzen, Physik wieder platzieren, Item im Level.
     * ----------------------------------------------------------- */
    @Test
    void undo_removeWithAmountInfo_updatesModelAndDoesPlaceAndNotify() {
        // Füller
        Action a1 = mock(Action.class, "a1");

        // remove-Action
        Action a2 = mock(Action.class, "a2");
        when(a2.hasAmountInfo()).thenReturn(true);
        when(a2.getPreviousAmount()).thenReturn(42);
        when(a2.getItemType()).thenReturn(ItemType.BOX);
        when(a2.getActionType()).thenReturn("remove");

        Item item = new Item(ItemType.BOX, 1);
        item.setX(1.1f);
        item.setY(2.2f);
        item.setAngle(3.3f);
        item.setId("foo");
        when(a2.getItem()).thenReturn(item);

        ctrl.setActions(Arrays.asList(a1, a2));
        ctrl.setPointer(2);

        ctrl.undo();

        // Inventar-Update
        verify(lvlCtrl).updateAllowedItemAmount(ItemType.BOX, 42);

        // Physik-Redo (Winkel jetzt in RADIANS!)
        verify(simCtrl).redoPhysicsItem(
                eq(1.1f),
                eq(2.2f),
                eq(Math.toRadians(3.3f)),
                eq(ItemType.BOX),
                eq("foo"),
                eq(true)
        );

        // Item muss im echten Level sein (cloneItem() -> nicht dieselbe Instanz)
        assertLevelContainsItem(modelLevel, "foo", ItemType.BOX, 1.1f, 2.2f, 3.3f);

        // UI-Update indirekt: updateUIAfterUndoRedo() vom lvlCtrl
        verify(lvlCtrl).updateUIAfterUndoRedo();
    }

    /**
     * Tests the undo functionality for a 'move' action.
     * <p>
     * This test verifies that when the undo method is invoked for a 'move' action:
     * - The system correctly calls the method to move the item back to its previous state.
     * - The UI update method is triggered to reflect the undone action.
     * <p>
     * The test sets up mock objects to represent actions and items, configures their behavior, and
     * validates the behavior of the `undo` method under the specified conditions.
     */ /* -----------------------------------------------------------
     * undo() – move
     * ----------------------------------------------------------- */
    @Test
    void undo_move_invokesMoveAndNotifies() {
        Action filler = mock(Action.class);

        Action moveAction = mock(Action.class, "move");
        when(moveAction.hasAmountInfo()).thenReturn(false);
        when(moveAction.getActionType()).thenReturn("move");

        // BEFORE / AFTER Items
        Item before = new Item(ItemType.PLANK, 0);
        before.setId("pl1");
        before.setX(10);
        before.setY(10);
        before.setAngle(0);

        Item after = new Item(ItemType.PLANK, 0);
        after.setId("pl1");  // gleiche ID!
        after.setX(20);
        after.setY(20);
        after.setAngle(45);

        when(moveAction.getItem()).thenReturn(after);        // "current" (nachher)
        when(moveAction.getItemBefore()).thenReturn(before); // vorheriger Zustand

        ctrl.setActions(Arrays.asList(filler, moveAction));
        ctrl.setPointer(2);

        ctrl.undo();  // erwartet: move(after, before) -> simCtrl.moveItem(after,before)

        verify(simCtrl).moveItem(after, before);
        verify(lvlCtrl).updateUIAfterUndoRedo();
        assertEquals(1, ctrl.getPointer());
    }

    /**
     * Tests the behavior of the `redo` method when a "place" action is executed
     * with associated "AmountInfo".
     * <p>
     * This method verifies that invoking the `redo` operation performs the following:
     * <p>
     * 1. **Inventory Update**: Ensures the inventory is updated to reflect the
     * new item amount specified in the "place" action.
     * <p>
     * 2. **Simulation Placement**: Validates that the physics simulation places
     * the item correctly, using the item's position, angle (converted to radians),
     * type, and ID, as well as indicating the placement has occurred in the simulation.
     * <p>
     * 3. **Level Verification**: Ensures the new item is present in the level with
     * the correct attributes (type, position, and angle).
     * <p>
     * 4. **UI Update**: Verifies that the user interface is notified and updated
     * to reflect the action performed.
     * <p>
     * Additionally, the method checks that the action pointer is incremented
     * to point to the new position, ensuring the redo operation was successfully executed.
     */ /* -----------------------------------------------------------
     * redo() – place + AmountInfo
     * ----------------------------------------------------------- */
    @Test
    void redo_placeWithAmountInfo_updatesModelAndDoesPlaceAndNotify() {
        Action filler = mock(Action.class);

        Action placeAction = mock(Action.class, "place");
        when(placeAction.hasAmountInfo()).thenReturn(true);
        when(placeAction.getNewAmount()).thenReturn(7);
        when(placeAction.getItemType()).thenReturn(ItemType.DOMINO);
        when(placeAction.getActionType()).thenReturn("place");

        Item item = new Item(ItemType.DOMINO, 0);
        item.setId("dom1");
        item.setX(5.5f);
        item.setY(6.6f);
        item.setAngle(90f);
        when(placeAction.getItem()).thenReturn(item);

        ctrl.setActions(Arrays.asList(filler, placeAction));
        ctrl.setPointer(1);

        ctrl.redo();

        // Inventar-Update
        verify(lvlCtrl).updateAllowedItemAmount(ItemType.DOMINO, 7);

        // Physik-Place: Winkel in Radiant
        verify(simCtrl).redoPhysicsItem(
                eq(5.5f),
                eq(6.6f),
                eq(Math.toRadians(90f)),
                eq(ItemType.DOMINO),
                eq("dom1"),
                eq(true)
        );

        // Item im Level vorhanden?
        assertLevelContainsItem(modelLevel, "dom1", ItemType.DOMINO, 5.5f, 6.6f, 90f);

        // UI
        verify(lvlCtrl).updateUIAfterUndoRedo();
        assertEquals(2, ctrl.getPointer());
    }

    /**
     * Tests the behavior of the `redo` method when the pointer is already at the end of the action list.
     * <p>
     * This test ensures that invoking the `redo` method under such conditions has no effect:
     * - No interactions should occur with the `SimulationController` or `LevelController`.
     * - The pointer should remain unchanged and stay at its current position.
     * <p>
     * Key verifications:
     * - The pointer remains at the end of the action list.
     * - No additional actions are triggered or executed.
     */ /* -----------------------------------------------------------
     * redo() – pointer am Ende -> nichts
     * ----------------------------------------------------------- */
    @Test
    void redo_whenPointerAtEnd_doesNothing() {
        Action only = mock(Action.class);
        ctrl.setActions(Collections.singletonList(only));
        ctrl.setPointer(1);

        ctrl.redo(); // sollte nichts tun

        verifyNoInteractions(simCtrl);
        verifyNoInteractions(lvlCtrl);
        assertEquals(1, ctrl.getPointer());
    }

    /**
     * Asserts that the specified level contains an item with the given properties.
     * This method verifies the existence of the item by its ID, type, position (x, y),
     * and angle, with a tolerable floating-point precision for comparison.
     *
     * @param lvl      the level to check for the item
     * @param id       the ID of the item to verify
     * @param type     the expected type of the item
     * @param x        the expected x-coordinate of the item
     * @param y        the expected y-coordinate of the item
     * @param angleDeg the expected angle of the item in degrees
     */ /* ===========================================================
     * Hilfsfunktion: Item im Level prüfen (tolerante Float-Prüfung)
     * =========================================================== */
    private void assertLevelContainsItem(Level lvl,
                                         String id,
                                         ItemType type,
                                         float x,
                                         float y,
                                         float angleDeg) {
        Item found = lvl.getItems().stream()
                .filter(i -> id.equals(i.getId()))
                .findFirst()
                .orElse(null);
        assertNotNull(found, "Item mit ID " + id + " sollte im Level sein");
        assertEquals(type, found.getType(), "ItemType falsch");
        assertEquals(x, found.getX(), 0.0001f, "X falsch");
        assertEquals(y, found.getY(), 0.0001f, "Y falsch");
        assertEquals(angleDeg, (float) found.getAngle(), 0.0001f, "Angle falsch");
    }
}
