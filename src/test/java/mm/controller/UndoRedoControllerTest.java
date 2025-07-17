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

    /* -----------------------------------------------------------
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

    /* -----------------------------------------------------------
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

    /* -----------------------------------------------------------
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

    /* -----------------------------------------------------------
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

    /* -----------------------------------------------------------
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

    /* -----------------------------------------------------------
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

    /* ===========================================================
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
