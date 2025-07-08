package mm.controller;

import mm.TestBase;
import mm.model.Action;
import mm.model.Item;
import mm.model.ItemType;
import mm.model.Level;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.*;

class UndoRedoControllerTest extends TestBase {

    @Test
    void testUndoPlaceAction() {
        // Arrange
        UndoRedoController undoRedoController = new UndoRedoController();
        SimulationController mockSimulationController = mock(SimulationController.class);
        LevelController mockLevelController = mock(LevelController.class);
        undoRedoController.setSimulationController(mockSimulationController);
        undoRedoController.setController(mockLevelController);

        Item mockItem = mock(Item.class);
        Action placeAction = mock(Action.class);
        when(placeAction.getActionType()).thenReturn("place");
        when(placeAction.getItem()).thenReturn(mockItem);

        List<Action> actions = new ArrayList<>();
        actions.add(mock(Action.class)); // Placeholder for initial action
        actions.add(placeAction);

        undoRedoController.setActions(actions);
        undoRedoController.setPointer(actions.size());

        // Act
        undoRedoController.undo();

        // Assert
        verify(mockSimulationController, times(1)).removePhysicsItem(mockItem.getX(), mockItem.getY());
    }

    @Test
    void testUndoRemoveAction() {
        // Arrange
        UndoRedoController undoRedoController = new UndoRedoController();
        SimulationController mockSimulationController = mock(SimulationController.class);
        LevelController mockLevelController = mock(LevelController.class);
        undoRedoController.setSimulationController(mockSimulationController);
        undoRedoController.setController(mockLevelController);

        Item mockItem = mock(Item.class);
        Action removeAction = mock(Action.class);
        when(removeAction.getActionType()).thenReturn("remove");
        when(removeAction.getItem()).thenReturn(mockItem);

        List<Action> actions = new ArrayList<>();
        actions.add(mock(Action.class)); // Placeholder for initial action
        actions.add(removeAction);

        undoRedoController.setActions(actions);
        undoRedoController.setPointer(actions.size());

        // Act
        undoRedoController.undo();

        // Assert
        verify(mockSimulationController, times(1)).redoPhysicsItem(
                mockItem.getX(), mockItem.getY(), mockItem.getAngle(), mockItem.getType(), mockItem.getId(), true);
    }

    @Test
    void testUndoMoveAction() {
        // Arrange
        UndoRedoController undoRedoController = new UndoRedoController();
        SimulationController mockSimulationController = mock(SimulationController.class);
        LevelController mockLevelController = mock(LevelController.class);
        undoRedoController.setSimulationController(mockSimulationController);
        undoRedoController.setController(mockLevelController);

        Item mockItem = mock(Item.class);
        Item mockItemBefore = mock(Item.class);
        Action moveAction = mock(Action.class);
        when(moveAction.getActionType()).thenReturn("move");
        when(moveAction.getItem()).thenReturn(mockItem);
        when(moveAction.getItemBefore()).thenReturn(mockItemBefore);

        List<Action> actions = new ArrayList<>();
        actions.add(mock(Action.class)); // Placeholder for initial action
        actions.add(moveAction);

        undoRedoController.setActions(actions);
        undoRedoController.setPointer(actions.size());

        // Act
        undoRedoController.undo();

        // Assert
        verify(mockSimulationController, times(1)).moveItem(mockItem, mockItemBefore);
    }

    @Test
    void testUndoWithAmountInfoUpdatesAllowedItemAmount() {
        // Arrange
        UndoRedoController undoRedoController = new UndoRedoController();
        SimulationController mockSimulationController = mock(SimulationController.class);
        LevelController mockLevelController = mock(LevelController.class);
        undoRedoController.setSimulationController(mockSimulationController);
        undoRedoController.setController(mockLevelController);

        ItemType mockItemType = mock(ItemType.class);
        Action actionWithAmountInfo = mock(Action.class);
        when(actionWithAmountInfo.hasAmountInfo()).thenReturn(true);
        when(actionWithAmountInfo.getItemType()).thenReturn(mockItemType);
        when(actionWithAmountInfo.getPreviousAmount()).thenReturn(5);
        when(actionWithAmountInfo.getActionType()).thenReturn("place");

        List<Action> actions = new ArrayList<>();
        actions.add(mock(Action.class)); // Placeholder for initial action
        actions.add(actionWithAmountInfo);

        undoRedoController.setActions(actions);
        undoRedoController.setPointer(actions.size());

        // Act
        undoRedoController.undo();

        // Assert
        verify(mockLevelController, times(1)).updateAllowedItemAmount(mockItemType, 5);
    }

    @Test
    void testUndoWhenPointerIsAtBoundaryDoesNothing() {
        // Arrange
        UndoRedoController undoRedoController = new UndoRedoController();
        SimulationController mockSimulationController = mock(SimulationController.class);
        LevelController mockLevelController = mock(LevelController.class);
        undoRedoController.setSimulationController(mockSimulationController);
        undoRedoController.setController(mockLevelController);

        List<Action> actions = new ArrayList<>();
        actions.add(mock(Action.class)); // Placeholder for initial action

        undoRedoController.setActions(actions);
        undoRedoController.setPointer(1);

        // Act
        undoRedoController.undo();

        // Assert
        verifyNoInteractions(mockSimulationController);
        verifyNoInteractions(mockLevelController);
    }

    /**
     * Tests that the addAction method in UndoRedoController correctly adds the provided action
     * to the actions list and increments the pointer.
     * <p>
     * Verifies:
     * 1. The size of the actions list increases by 1 after calling addAction.
     * 2. The pointer is incremented to reflect the new action.
     * 3. The newly added action is correctly stored in the actions list.
     */
    @Test
    void testAddActionAddsToActionsAndIncrementsPointer() {
        // Arrange
        UndoRedoController undoRedoController = new UndoRedoController();
        Action mockAction = mock(Action.class);

        // Act
        undoRedoController.addAction(mockAction);

        // Assert
        assertEquals(1, undoRedoController.getActions().size());
        assertEquals(1, undoRedoController.getPointer());
        assertEquals(mockAction, undoRedoController.getActions().get(0));
    }

    /**
     * Tests that the `addAction` method in `UndoRedoController` behaves correctly when the pointer
     * is not at the end of the actions list.
     * <p>
     * Verifies:
     * 1. Actions beyond the current pointer position are cleared when a new action is added.
     * 2. The size of the actions list is updated to remove the cleared future actions.
     * 3. The pointer is updated to reflect the addition of the new action.
     * 4. The newly added action is correctly stored in the actions list at the appropriate position.
     */
    @Test
    void testAddActionClearsFutureActionsWhenPointerNotAtEnd() {
        // Arrange
        UndoRedoController undoRedoController = new UndoRedoController();
        Action initialAction = mock(Action.class);
        Action futureAction = mock(Action.class);
        Action newAction = mock(Action.class);

        List<Action> actions = new ArrayList<>();
        actions.add(initialAction);
        actions.add(futureAction);

        undoRedoController.setActions(actions);
        undoRedoController.setPointer(1);

        // Act
        undoRedoController.addAction(newAction);

        // Assert
        assertEquals(2, undoRedoController.getActions().size());
        assertEquals(2, undoRedoController.getPointer());
        assertEquals(newAction, undoRedoController.getActions().get(1));
    }

    /**
     * Tests that the `getActions` method in `UndoRedoController` returns the correct list of actions.
     * <p>
     * Verifies:
     * 1. The returned list matches the list that was set using `setActions`.
     */
    @Test
    void testGetActionsReturnsCorrectList() {
        // Arrange
        UndoRedoController undoRedoController = new UndoRedoController();

        Action action1 = mock(Action.class);
        Action action2 = mock(Action.class);
        List<Action> actions = new ArrayList<>();
        actions.add(action1);
        actions.add(action2);

        undoRedoController.setActions(actions);

        // Act
        List<Action> result = undoRedoController.getActions();

        // Assert
        assertEquals(actions, result);
    }

    /**
     * Tests that the `setActions` method in `UndoRedoController` correctly sets the provided list of actions.
     * <p>
     * Verifies:
     * 1. The actions list in the controller equals the list set using `setActions`.
     */
    @Test
    void testSetActionsCorrectlySetsList() {
        // Arrange
        UndoRedoController undoRedoController = new UndoRedoController();
        Action action1 = mock(Action.class);
        Action action2 = mock(Action.class);
        List<Action> actions = new ArrayList<>();
        actions.add(action1);
        actions.add(action2);

        // Act
        undoRedoController.setActions(actions);

        // Assert
        assertEquals(actions, undoRedoController.getActions());
    }

    /**
     * Tests that calling the `setActions` method overwrites any existing list of actions.
     * <p>
     * Verifies:
     * 1. The old actions list is replaced when `setActions` is called with a new list.
     */
    @Test
    void testSetActionsOverwritesExistingList() {
        // Arrange
        UndoRedoController undoRedoController = new UndoRedoController();
        Action oldAction = mock(Action.class);
        List<Action> oldActions = new ArrayList<>();
        oldActions.add(oldAction);

        Action newAction = mock(Action.class);
        List<Action> newActions = new ArrayList<>();
        newActions.add(newAction);

        undoRedoController.setActions(oldActions);

        // Act
        undoRedoController.setActions(newActions);

        // Assert
        assertEquals(1, undoRedoController.getActions().size());
        assertEquals(newAction, undoRedoController.getActions().get(0));
    }

    /**
     * Tests that the pointer remains unaffected when the `setActions` method is called.
     * <p>
     * Verifies:
     * 1. The pointer value remains unchanged after calling `setActions`.
     */
    @Test
    void testSetActionsDoesNotAffectPointer() {
        // Arrange
        UndoRedoController undoRedoController = new UndoRedoController();
        undoRedoController.setPointer(3);

        Action action1 = mock(Action.class);
        Action action2 = mock(Action.class);
        List<Action> actions = new ArrayList<>();
        actions.add(action1);
        actions.add(action2);

        // Act
        undoRedoController.setActions(actions);

        // Assert
        assertEquals(3, undoRedoController.getPointer());
    }

    /**
     * Tests that the `canUndo` method returns true when the pointer is greater than 1,
     * indicating that there are actions that can be undone.
     */
    @Test
    void testCanUndoWhenPointerIsGreaterThanOneReturnsTrue() {
        // Arrange
        UndoRedoController undoRedoController = new UndoRedoController();
        undoRedoController.setActions(new ArrayList<>());
        undoRedoController.setPointer(2);

        // Act
        boolean result = undoRedoController.canUndo();

        // Assert
        assertEquals(true, result);
    }

    /**
     * Tests that the `canUndo` method returns false when the pointer is exactly 1,
     * indicating that there are no actions that can be undone.
     */
    @Test
    void testCanUndoWhenPointerIsEqualToOneReturnsFalse() {
        // Arrange
        UndoRedoController undoRedoController = new UndoRedoController();
        undoRedoController.setActions(new ArrayList<>());
        undoRedoController.setPointer(1);

        // Act
        boolean result = undoRedoController.canUndo();

        // Assert
        assertEquals(false, result);
    }

    @Test
    void testRedoPlaceAction() {
        // Arrange
        UndoRedoController undoRedoController = new UndoRedoController();
        SimulationController mockSimulationController = mock(SimulationController.class);
        LevelController mockLevelController = mock(LevelController.class);
        undoRedoController.setSimulationController(mockSimulationController);
        undoRedoController.setController(mockLevelController);

        Item mockItem = mock(Item.class);
        Action placeAction = mock(Action.class);
        when(placeAction.getActionType()).thenReturn("place");
        when(placeAction.getItem()).thenReturn(mockItem);

        List<Action> actions = new ArrayList<>();
        actions.add(placeAction);

        undoRedoController.setActions(actions);
        undoRedoController.setPointer(0);

        // Act
        undoRedoController.redo();

        // Assert
        verify(mockSimulationController, times(1)).redoPhysicsItem(
                mockItem.getX(), mockItem.getY(), mockItem.getAngle(), mockItem.getType(), mockItem.getId(), true);
    }

    @Test
    void testRedoRemoveAction() {
        // Arrange
        UndoRedoController undoRedoController = new UndoRedoController();
        SimulationController mockSimulationController = mock(SimulationController.class);
        LevelController mockLevelController = mock(LevelController.class);
        undoRedoController.setSimulationController(mockSimulationController);
        undoRedoController.setController(mockLevelController);

        Item mockItem = mock(Item.class);
        Action removeAction = mock(Action.class);
        when(removeAction.getActionType()).thenReturn("remove");
        when(removeAction.getItem()).thenReturn(mockItem);

        List<Action> actions = new ArrayList<>();
        actions.add(removeAction);

        undoRedoController.setActions(actions);
        undoRedoController.setPointer(0);

        // Act
        undoRedoController.redo();

        // Assert
        verify(mockSimulationController, times(1)).removePhysicsItem(mockItem.getX(), mockItem.getY());
    }

    @Test
    void testRedoMoveAction() {
        // Arrange
        UndoRedoController undoRedoController = new UndoRedoController();
        SimulationController mockSimulationController = mock(SimulationController.class);
        LevelController mockLevelController = mock(LevelController.class);
        undoRedoController.setSimulationController(mockSimulationController);
        undoRedoController.setController(mockLevelController);

        Item mockItem = mock(Item.class);
        Item mockItemBefore = mock(Item.class);
        Action moveAction = mock(Action.class);
        when(moveAction.getActionType()).thenReturn("move");
        when(moveAction.getItem()).thenReturn(mockItem);
        when(moveAction.getItemBefore()).thenReturn(mockItemBefore);

        List<Action> actions = new ArrayList<>();
        actions.add(moveAction);

        undoRedoController.setActions(actions);
        undoRedoController.setPointer(0);

        // Act
        undoRedoController.redo();

        // Assert
        verify(mockSimulationController, times(1)).moveItem(mockItemBefore, mockItem);
    }

    @Test
    void testRedoWithAmountInfoUpdatesAllowedItemAmount() {
        // Arrange
        UndoRedoController undoRedoController = new UndoRedoController();
        SimulationController mockSimulationController = mock(SimulationController.class);
        LevelController mockLevelController = mock(LevelController.class);
        undoRedoController.setSimulationController(mockSimulationController);
        undoRedoController.setController(mockLevelController);

        ItemType mockItemType = mock(ItemType.class);
        Action actionWithAmountInfo = mock(Action.class);
        when(actionWithAmountInfo.hasAmountInfo()).thenReturn(true);
        when(actionWithAmountInfo.getItemType()).thenReturn(mockItemType);
        when(actionWithAmountInfo.getNewAmount()).thenReturn(10);
        when(actionWithAmountInfo.getActionType()).thenReturn("place");

        List<Action> actions = new ArrayList<>();
        actions.add(actionWithAmountInfo);

        undoRedoController.setActions(actions);
        undoRedoController.setPointer(0);

        // Act
        undoRedoController.redo();

        // Assert
        verify(mockLevelController, times(1)).updateAllowedItemAmount(mockItemType, 10);
    }

    @Test
    void testRedoWhenPointerAtEndDoesNothing() {
        // Arrange
        UndoRedoController undoRedoController = new UndoRedoController();
        SimulationController mockSimulationController = mock(SimulationController.class);
        LevelController mockLevelController = mock(LevelController.class);
        undoRedoController.setSimulationController(mockSimulationController);
        undoRedoController.setController(mockLevelController);

        List<Action> actions = new ArrayList<>();
        actions.add(mock(Action.class));

        undoRedoController.setActions(actions);
        undoRedoController.setPointer(1);

        // Act
        undoRedoController.redo();

        // Assert
        verifyNoInteractions(mockSimulationController);
        verifyNoInteractions(mockLevelController);
    }

    /**
     * Tests that the `canUndo` method returns false when the pointer is zero,
     * indicating that there are no actions that can be undone.
     */
    @Test
    void testCanUndoWhenPointerIsZeroReturnsFalse() {
        // Arrange
        UndoRedoController undoRedoController = new UndoRedoController();
        undoRedoController.setActions(new ArrayList<>());
        undoRedoController.setPointer(0);

        // Act
        boolean result = undoRedoController.canUndo();

        // Assert
        assertEquals(false, result);
    }

    /**
     * Tests that the `canRedo` method returns false when the pointer is equal to the size
     * of the actions list, indicating that there are no actions left to redo.
     */
    @Test
    void testCanRedoWhenPointerIsAtEndReturnsFalse() {
        // Arrange
        UndoRedoController undoRedoController = new UndoRedoController();
        undoRedoController.setActions(new ArrayList<>());
        undoRedoController.setActions(List.of(mock(Action.class)));
        undoRedoController.setPointer(1); // Pointer is at the end of the list

        // Act
        boolean result = undoRedoController.canRedo();

        // Assert
        assertEquals(false, result);
    }

    /**
     * Tests that the `canRedo` method returns true when the pointer is smaller than the size
     * of the actions list, indicating that there are actions that can be redone.
     */
    @Test
    void testCanRedoWhenPointerIsBeforeEndReturnsTrue() {
        // Arrange
        UndoRedoController undoRedoController = new UndoRedoController();
        undoRedoController.setActions(List.of(mock(Action.class), mock(Action.class)));
        undoRedoController.setPointer(1); // Pointer before the end of the list

        // Act
        boolean result = undoRedoController.canRedo();

        // Assert
        assertEquals(true, result);
    }

    /**
     * Tests that the `canRedo` method returns true when there are actions in the list,
     * but the pointer is at `0`, indicating redo is possible from the start.
     */
    @Test
    void testCanRedoWhenPointerIsZeroAndActionsExistReturnsTrue() {
        // Arrange
        UndoRedoController undoRedoController = new UndoRedoController();
        undoRedoController.setActions(List.of(mock(Action.class)));
        undoRedoController.setPointer(0); // Pointer at zero

        // Act
        boolean result = undoRedoController.canRedo();

        // Assert
        assertEquals(true, result);
    }

    /**
     * Tests that the `setPointer` method correctly updates the pointer value.
     */
    @Test
    void testSetPointerUpdatesValue() {
        // Arrange
        UndoRedoController undoRedoController = new UndoRedoController();

        // Act
        undoRedoController.setPointer(3);

        // Assert
        assertEquals(3, undoRedoController.getPointer());
    }

    /**
     * Tests that the `setCurrentLevel` method correctly updates the `currentLevel` field
     * with the provided level.
     */
    @Test
    void testSetCurrentLevelUpdatedCorrectly() {
        // Arrange
        UndoRedoController undoRedoController = new UndoRedoController();
        Level mockLevel = mock(Level.class);

        // Act
        undoRedoController.setCurrentLevel(mockLevel);

        // Assert
        assertEquals(mockLevel, undoRedoController.currentLevel);
    }

    /**
     * Tests that the `setCurrentLevel` method allows setting the `currentLevel` to null
     * without throwing exceptions.
     */
    @Test
    void testSetCurrentLevelAllowsNull() {
        // Arrange
        UndoRedoController undoRedoController = new UndoRedoController();
        Level mockLevel = mock(Level.class);
        undoRedoController.setCurrentLevel(mockLevel); // Set a level first

        // Act
        undoRedoController.setCurrentLevel(null);

        // Assert
        assertNull(undoRedoController.currentLevel);
    }

    /**
     * Tests that calling `setCurrentLevel` multiple times correctly updates the `currentLevel`
     * to the latest level provided.
     */
    @Test
    void testSetCurrentLevelPersistenceAcrossCalls() {
        // Arrange
        UndoRedoController undoRedoController = new UndoRedoController();
        Level mockLevel1 = mock(Level.class);
        Level mockLevel2 = mock(Level.class);

        // Act
        undoRedoController.setCurrentLevel(mockLevel1);
        undoRedoController.setCurrentLevel(mockLevel2);

        // Assert
        assertEquals(mockLevel2, undoRedoController.currentLevel);
    }

    /**
     * Tests that `getPointer` returns the correct value after using `setPointer`.
     */
    @Test
    void testGetPointerReturnsValueSetBySetPointer() {
        // Arrange
        UndoRedoController undoRedoController = new UndoRedoController();

        // Act
        undoRedoController.setPointer(5);

        // Assert
        assertEquals(5, undoRedoController.getPointer());
    }

    /**
     * Tests that the `setPointer` method allows setting the pointer to zero
     * without throwing exceptions or causing issues.
     */
    @Test
    void testSetPointerAllowsZeroValue() {
        // Arrange
        UndoRedoController undoRedoController = new UndoRedoController();

        // Act
        undoRedoController.setPointer(0);

        // Assert
        assertEquals(0, undoRedoController.getPointer());
    }
}