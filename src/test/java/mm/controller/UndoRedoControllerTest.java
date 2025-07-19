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
 * Test-Suite für den {@link UndoRedoController} in seiner vereinheitlichten Variante
 * (nur noch ein zentrales Controller-Feld). Die Tests prüfen:
 * <ul>
 *   <li>Tail-Abschneiden beim Einfügen neuer Aktionen</li>
 *   <li>Logik von {@code canUndo()} / {@code canRedo()}</li>
 *   <li>Undo-Verarbeitung für "remove" mit Mengen-Info</li>
 *   <li>Undo-Verarbeitung für "move"</li>
 *   <li>Redo-Verarbeitung für "place" mit Mengen-Info</li>
 *   <li>Kein Effekt bei Redo am Listenende</li>
 * </ul>
 */
class UndoRedoControllerTest {

    /**
     * Unter Test stehende Instanz.
     */
    private UndoRedoController ctrl;

    /**
     * Gemockter LevelController, der sowohl Physik- als auch UI-Methoden simuliert.
     * (Wird als einziger Controller injiziert.)
     */
    private LevelController controller;

    /**
     * Echtes Level-Modell (nicht gemockt), da interne Listen-Manipulation getestet wird.
     */
    private Level modelLevel;

    /**
     * Initialisiert vor jedem Test eine frische Controller-Instanz,
     * einen gemockten {@link LevelController} und ein reales {@link Level}.
     * Stellt außerdem die Referenzen im {@link UndoRedoController} ein.
     */
    @BeforeEach
    void setUp() {
        ctrl = new UndoRedoController();
        controller = mock(LevelController.class);
        modelLevel = new Level("testLevel");

        ctrl.setController(controller);      // zentrale Controller-Referenz
        // ctrl.setSimulationController(controller); // optionaler Legacy-Alias – nicht nötig hier
        ctrl.setCurrentLevel(modelLevel);
    }

    /**
     * Prüft, dass beim Einfügen einer neuen Aktion in der Mitte der Historie
     * der Redo-Zweig (Tail) abgeschnitten wird und der Pointer anschließend
     * am Ende steht.
     */
    @Test
    void addAction_trimsTailWhenPointerInMiddle() {
        Action a1 = mock(Action.class);
        Action a2 = mock(Action.class);
        ctrl.setActions(Arrays.asList(a1, a2));
        ctrl.setPointer(1); // "cursor" in der Mitte

        Action newAction = mock(Action.class);
        ctrl.addAction(newAction);

        List<Action> actions = ctrl.getActions();
        assertEquals(2, actions.size(), "Tail muss abgeschnitten werden");
        assertSame(a1, actions.get(0));
        assertSame(newAction, actions.get(1));
        assertEquals(2, ctrl.getPointer(), "Pointer am Ende");
    }

    /**
     * Testet die Grundlogik von {@link UndoRedoController#canUndo()} und
     * {@link UndoRedoController#canRedo()} in verschiedenen Zuständen:
     * <ol>
     *   <li>Leere Historie</li>
     *   <li>Eine Aktion</li>
     *   <li>Zwei Aktionen</li>
     *   <li>Pointer zurück auf 1 → Redo möglich, Undo nicht</li>
     * </ol>
     */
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
     * Prüft {@code undo()} für eine "remove"-Aktion mit Mengen-Info:
     * <ul>
     *   <li>Inventar (Allowed Item Amount) wird auf vorherigen Wert zurückgesetzt</li>
     *   <li>Physik-Objekt wird via {@code redoPhysicsItem(...)} neu platziert</li>
     *   <li>Item erscheint (als Klon) im Level-Modell</li>
     *   <li>UI-Update wird ausgelöst</li>
     * </ul>
     */
    @Test
    void undo_removeWithAmountInfo_updatesModelAndDoesPlaceAndNotify() {
        Action a1 = mock(Action.class);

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

        verify(controller).updateAllowedItemAmount(ItemType.BOX, 42);
        verify(controller).redoPhysicsItem(
                eq(1.1f),
                eq(2.2f),
                eq(Math.toRadians(3.3f)),
                eq(ItemType.BOX),
                eq("foo"),
                eq(true)
        );
        assertLevelContainsItem(modelLevel, "foo", ItemType.BOX, 1.1f, 2.2f, 3.3f);
        verify(controller).updateUIAfterUndoRedo();
    }

    /**
     * Prüft {@code undo()} für eine "move"-Aktion:
     * <ul>
     *   <li>Physik-Verschiebung wird mit (after,before)-Parametern aufgerufen</li>
     *   <li>UI-Update erfolgt</li>
     *   <li>Pointer dekrementiert korrekt</li>
     * </ul>
     */
    @Test
    void undo_move_invokesMoveAndNotifies() {
        Action filler = mock(Action.class);

        Action moveAction = mock(Action.class, "move");
        when(moveAction.hasAmountInfo()).thenReturn(false);
        when(moveAction.getActionType()).thenReturn("move");

        Item before = new Item(ItemType.PLANK, 0);
        before.setId("pl1");
        before.setX(10);
        before.setY(10);
        before.setAngle(0);

        Item after = new Item(ItemType.PLANK, 0);
        after.setId("pl1");
        after.setX(20);
        after.setY(20);
        after.setAngle(45);

        when(moveAction.getItem()).thenReturn(after);
        when(moveAction.getItemBefore()).thenReturn(before);

        ctrl.setActions(Arrays.asList(filler, moveAction));
        ctrl.setPointer(2);

        ctrl.undo();

        verify(controller).moveItem(after, before);
        verify(controller).updateUIAfterUndoRedo();
        assertEquals(1, ctrl.getPointer());
    }

    /**
     * Prüft {@code redo()} für eine "place"-Aktion mit Mengen-Info:
     * <ul>
     *   <li>Inventar wird auf neuen Wert gesetzt</li>
     *   <li>Physik-Platzierung (redoPhysicsItem) mit Radiant-Winkel</li>
     *   <li>Item im Level vorhanden (Klon mit richtigen Werten)</li>
     *   <li>UI-Update ausgelöst</li>
     *   <li>Pointer inkrementiert</li>
     * </ul>
     */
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

        verify(controller).updateAllowedItemAmount(ItemType.DOMINO, 7);
        verify(controller).redoPhysicsItem(
                eq(5.5f),
                eq(6.6f),
                eq(Math.toRadians(90f)),
                eq(ItemType.DOMINO),
                eq("dom1"),
                eq(true)
        );
        assertLevelContainsItem(modelLevel, "dom1", ItemType.DOMINO, 5.5f, 6.6f, 90f);
        verify(controller).updateUIAfterUndoRedo();
        assertEquals(2, ctrl.getPointer());
    }

    /**
     * Verifiziert, dass {@code redo()} nichts tut, wenn der Pointer bereits
     * am Ende der Historie steht (keine ausstehende Redo-Aktion).
     */
    @Test
    void redo_whenPointerAtEnd_doesNothing() {
        Action only = mock(Action.class);
        ctrl.setActions(Collections.singletonList(only));
        ctrl.setPointer(1); // pointer == actions.size()

        ctrl.redo();

        verifyNoInteractions(controller);
        assertEquals(1, ctrl.getPointer());
    }

    /**
     * Hilfsmethode zur Prüfung, dass ein Item mit erwarteten Eigenschaften
     * im Level vorhanden ist (inkl. toleranter Float-Vergleiche).
     *
     * @param lvl      Level, das durchsucht wird
     * @param id       erwartete Item-ID
     * @param type     erwarteter {@link ItemType}
     * @param x        erwartete X-Position
     * @param y        erwartete Y-Position
     * @param angleDeg erwarteter Winkel in Grad
     */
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
