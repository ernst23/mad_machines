package mm.controller;

import mm.model.Action;
import mm.model.Item;
import mm.model.ItemType;
import mm.model.Level;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class UndoRedoControllerTest {

    private UndoRedoController ctrl;
    private SimulationController simCtrl;
    private LevelController lvlCtrl;
    private Level modelLevel;

    @BeforeEach
    void setUp() {
        ctrl = new UndoRedoController();
        simCtrl = mock(SimulationController.class);
        lvlCtrl = mock(LevelController.class);
        modelLevel = mock(Level.class);

        ctrl.setSimulationController(simCtrl);
        ctrl.setController(lvlCtrl);
        ctrl.setCurrentLevel(modelLevel);
    }

    @Test
    void addAction_trimsTailWhenPointerInMiddle() {
        // zwei Dummy-Actions anlegen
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

    @Test
    void canUndoAndCanRedo_behaviour() {
        // ohne Actions
        assertFalse(ctrl.canUndo());
        assertFalse(ctrl.canRedo());

        // eine Action -> pointer==1
        ctrl.addAction(mock(Action.class));
        assertFalse(ctrl.canUndo());
        assertFalse(ctrl.canRedo());

        // zwei Actions -> pointer==2
        ctrl.addAction(mock(Action.class));
        assertTrue(ctrl.canUndo());
        assertFalse(ctrl.canRedo());

        // pointer manuell zurücksetzen -> redo möglich
        ctrl.setPointer(1);
        assertFalse(ctrl.canUndo());
        assertTrue(ctrl.canRedo());
    }

    @Test
    void undo_removeWithAmountInfo_updatesModelAndDoesPlaceAndNotify() {
        // Action1 nur Lückenfüller
        Action a1 = mock(Action.class, "a1");
        // Action2: remove mit AmountInfo
        Action a2 = mock(Action.class, "a2");
        when(a2.hasAmountInfo()).thenReturn(true);
        when(a2.getPreviousAmount()).thenReturn(42);
        when(a2.getItemType()).thenReturn(ItemType.BOX);

        // das zurückzusetzende Item
        Item item = new Item(ItemType.BOX, 1);
        item.setX(1.1f);
        item.setY(2.2f);
        item.setAngle(3.3f);
        item.setId("foo");
        when(a2.getItem()).thenReturn(item);
        when(a2.getActionType()).thenReturn("remove");

        // Liste zusammenbauen und pointer ans Ende
        ctrl.setActions(Arrays.asList(a1, a2));
        ctrl.setPointer(2);

        // ausführen
        ctrl.undo();

        InOrder ord = inOrder(lvlCtrl, simCtrl, modelLevel);
        // zuerst Model-Update
        ord.verify(lvlCtrl).updateAllowedItemAmount(ItemType.BOX, 42);
        // dann physics-Place
        ord.verify(simCtrl).redoPhysicsItem(1.1f, 2.2f, 3.3f, ItemType.BOX, "foo", true);
        // dann Level-Model bekommt item
        ord.verify(modelLevel).addItem(item);
        // und UI-Update
        ord.verify(lvlCtrl).updateUIAfterUndoRedo();

        assertEquals(1, ctrl.getPointer());
    }

    @Test
    void undo_move_invokesMoveAndNotifies() {
        Action filler = mock(Action.class);
        Action moveAction = mock(Action.class, "move");
        when(moveAction.hasAmountInfo()).thenReturn(false);
        when(moveAction.getActionType()).thenReturn("move");
        Item before = new Item(ItemType.PLANK, 0);
        Item after = new Item(ItemType.PLANK, 0);
        when(moveAction.getItem()).thenReturn(after);
        when(moveAction.getItemBefore()).thenReturn(before);

        ctrl.setActions(Arrays.asList(filler, moveAction));
        ctrl.setPointer(2);

        ctrl.undo();

        verify(simCtrl).moveItem(after, before);
        verify(lvlCtrl).updateUIAfterUndoRedo();
        assertEquals(1, ctrl.getPointer());
    }

    @Test
    void redo_placeWithAmountInfo_updatesModelAndDoesPlaceAndNotify() {
        Action filler = mock(Action.class);
        Action placeAction = mock(Action.class, "place");
        when(placeAction.hasAmountInfo()).thenReturn(true);
        when(placeAction.getNewAmount()).thenReturn(7);
        when(placeAction.getItemType()).thenReturn(ItemType.DOMINO);
        Item item = new Item(ItemType.DOMINO, 0);
        when(placeAction.getItem()).thenReturn(item);
        when(placeAction.getActionType()).thenReturn("place");

        ctrl.setActions(Arrays.asList(filler, placeAction));
        ctrl.setPointer(1);

        ctrl.redo();

        InOrder ord = inOrder(lvlCtrl, simCtrl, modelLevel);
        // Model-Update
        ord.verify(lvlCtrl).updateAllowedItemAmount(ItemType.DOMINO, 7);
        // physics-Place
        ord.verify(simCtrl).redoPhysicsItem(item.getX(), item.getY(), item.getAngle(),
                ItemType.DOMINO, item.getId(), true);
        // Level-Model
        ord.verify(modelLevel).addItem(item);
        // UI-Update
        ord.verify(lvlCtrl).updateUIAfterUndoRedo();

        assertEquals(2, ctrl.getPointer());
    }

    @Test
    void redo_whenPointerAtEnd_doesNothing() {
        Action only = mock(Action.class);
        ctrl.setActions(Collections.singletonList(only));
        ctrl.setPointer(1);

        ctrl.redo();

        verifyNoMoreInteractions(simCtrl, lvlCtrl);
    }
}
