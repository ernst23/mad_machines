package mm.controller;

import mm.model.Action;
import mm.model.Item;
import mm.model.Level;

import java.util.ArrayList;
import java.util.List;

/**
 * The UndoRedoController class manages the undo and redo functionality using a list of actions.
 * It allows actions such as "place", "remove", and "move" to be reverted or reapplied.
 */
public class UndoRedoController {
    private List<Action> actions;
    private int pointer = 0;
    private SimulationController simulationController;
    Level currentLevel;
    private LevelController levelController;

    /**
     * Adds an action to the list of actions and updates the pointer.
     * Any actions following the current pointer are removed before
     * adding the new action.
     *
     * @param action the action to be added, providing details about
     *               the type of operation, and optionally the involved
     *               items, that should be recorded for undo/redo functionality
     */
    public void addAction(Action action) {
        // Entferne alle Aktionen nach dem aktuellen Pointer
        while (actions.size() > pointer) {
            actions.remove(pointer);
        }
        actions.add(action);
        pointer++;
    }

    /**
     * Retrieves the list of actions managed by the UndoRedoController.
     * These actions represent the operations performed, which can be undone or redone,
     * including details about the type of operation and the items involved.
     *
     * @return a list of actions representing the recorded operations in the controller
     */
    public List<Action> getActions() {
        return actions;
    }

    /**
     * Initializes a new instance of the UndoRedoController class with an empty list of actions.
     * This constructor sets up the initial state of the controller, allowing it to manage
     * undo and redo operations by tracking actions through the internal list.
     * <p>
     * Behavior:
     * - Initializes the `actions` list as an empty list to track actions performed in the system.
     * - Ensures the controller is ready to manage subsequent operations such as adding actions or
     * performing undo/redo operations.
     * <p>
     * Preconditions:
     * - None; this constructor can be called without any prerequisites.
     * <p>
     * Postconditions:
     * - An UndoRedoController object is created with a ready-to-use state.
     * - The internal list is prepared to store future actions.
     */
    public UndoRedoController() {
        this.actions = new ArrayList<>();  // Initialisiere die actions-Liste
    }


    /**
     * Reverts the last action performed, restoring the system to the state it was in
     * before the action occurred. This method reduces the pointer by one, retrieves
     * the corresponding action from the action list, and executes the necessary operations
     * to undo the action.
     * <p>
     * Functionality:
     * - Adjusts the pointer to point to the previous action in the stack.
     * - Fetches the action corresponding to the updated pointer.
     * - If the action has information about item amount, updates the allowed item amount
     * using the level controller.
     * - Based on the action type, performs the necessary operations:
     * - For "remove" actions: Calls the `place` method to place the item back.
     * - For "place" actions: Calls the `remove` method to remove the item.
     * - For "move" actions: Calls the `move` method to move the item back to its previous position.
     * <p>
     * Preconditions:
     * - The pointer must be greater than 1 to ensure there is an action to undo.
     * <p>
     * Behavior:
     * - Logs details of the undone action, including its type and position in the stack.
     * <p>
     * Postconditions:
     * - The system's state is reverted to correspond to the state before the action.
     * - The pointer is updated to reflect the position of the state after the undo operation.
     */
    public void undo() {
        if (pointer > 1) {
            pointer--;
            Action action = actions.get(pointer);

            if (action.hasAmountInfo()) {
                levelController.updateAllowedItemAmount(action.getItemType(), action.getPreviousAmount());
            }

            switch (action.getActionType()) {
                case "remove":
                    place(action.getItem());
                    break;
                case "place":
                    remove(action.getItem());
                    break;
                case "move":
                    move(action.getItem(), action.getItemBefore());
                    break;
            }
            System.out.println("Undo: " + action.getActionType() + " at " + pointer);
        }
    }


    /**
     * Re-executes the last undone action, if possible, by traversing the actions
     * list and applying the operation at the current pointer position. The pointer
     * is then advanced to the next position.
     * <p>
     * Functionality:
     * - Fetches the action at the current pointer and increments the pointer.
     * - Executes the appropriate operation based on the action type.
     * <p>
     * Behavior:
     * - For "remove" actions: Calls the `remove` method to remove the item again.
     * If the action contains amount information, updates the allowed item amount
     * in the level controller.
     * - For "place" actions: Calls the `place` method to place the item again.
     * If the action contains amount information, updates the allowed item amount
     * in the level controller.
     * - For "move" actions: Calls the `move` method to move the item to its current
     * position.
     * <p>
     * Preconditions:
     * - Requires that `pointer < actions.size()`, as the method does not redo actions
     * beyond the current stack limit.
     * <p>
     * Postconditions:
     * - Pointer is incremented by one, reflecting the next action index in the stack.
     * - The respective item is reinstated to its latest state (e.g., removed, placed, or moved).
     * <p>
     * Logging:
     * - Logs the type of action redone and its position in the stack.
     */
    public void redo() {
        if (pointer < actions.size()) {
            Action action = actions.get(pointer);
            pointer++;

            switch (action.getActionType()) {
                case "remove":
                    remove(action.getItem());
                    if (action.hasAmountInfo()) {
                        levelController.updateAllowedItemAmount(action.getItemType(), action.getNewAmount());
                    }
                    break;

                case "place":
                    place(action.getItem());
                    if (action.hasAmountInfo()) {
                        levelController.updateAllowedItemAmount(action.getItemType(), action.getNewAmount());
                    }
                    break;

                case "move":
                    move(action.getItemBefore(), action.getItem());
                    break;
            }
            System.out.println("Redo: " + action.getActionType() + " at " + (pointer - 1));
        }
    }


    /**
     * Places the provided item at its specified position in the system.
     * The item's position, angle, type, and ID are used to adjust the physics
     * and update the state accordingly.
     *
     * @param item the item to be placed, containing details such as its position (x, y), angle,
     *             type, and ID used for placement and physics adjustments in the system
     */
    private void place(Item item) {
        if (item == null) return;
        float x = item.getX();
        float y = item.getY();
        simulationController.redoPhysicsItem(x, y, item.getAngle(), item.getType(), item.getId(), true);
        System.out.println("Item " + item.getType() + " placed");
        System.out.println("Pointer: " + pointer + " Groesse Liste:" + actions.size());
    }

    /**
     * Removes the specified item from the system. This method utilizes the item's
     * position to remove it from the physics system and logs the removal details.
     *
     * @param item the item to be removed, which includes information such as its
     *             type and position (x, y) used for the removal operation
     */
    private void remove(Item item) {
        if (item == null) return;
        float x = item.getX();
        float y = item.getY();
        simulationController.removePhysicsItem(x, y);
        System.out.println("Item " + item.getType() + " removed");
        System.out.println("Pointer: " + pointer + " Groesse Liste:" + actions.size());
    }

    /**
     * Moves the specified item to a new position in the system relative to another item.
     *
     * @param item       the item to be moved, containing properties such as its position, type, and ID
     * @param itemBefore the item that serves as the reference point for the new position,
     *                   which helps determine where the specified item should be relocated
     */
    public void move(Item item, Item itemBefore) {
        if (item == null || itemBefore == null) return;
        simulationController.moveItem(item, itemBefore);
    }

    /**
     * Sets the SimulationController for this UndoRedoController.
     *
     * @param simulationController the SimulationController to be associated with this UndoRedoController
     */
    public void setSimulationController(SimulationController simulationController) {
        this.simulationController = simulationController;
    }

    /**
     * Sets the LevelController for this UndoRedoController.
     * The LevelController manages the current state and operations
     * associated with the specific level.
     *
     * @param levelController the LevelController to be associated with this UndoRedoController
     */
    public void setController(LevelController levelController) {
        this.levelController = levelController;
    }

    public void setController(SimulationController simulationController) {
        this.simulationController = simulationController;
    }


    /**
     * Sets the list of actions to be managed by the UndoRedoController.
     * The actions provide details about operations performed, such as placement,
     * removal, movement, or other applicable actions that can be undone or redone.
     * This method replaces the current list of actions with the given list.
     *
     * @param actions the list of actions to be set, each containing information
     *                like the item involved, the optional reference item, and the
     *                type of action performed
     */
    public void setActions(List<Action> actions) {
        this.actions = actions;
    }

    /**
     * Gibt true zurück, wenn eine Rückgängig-Aktion möglich ist.
     */
    public boolean canUndo() {
        return pointer > 1;
    }

    /**
     * Gibt true zurück, wenn eine Wiederholen-Aktion möglich ist.
     */
    public boolean canRedo() {

        return pointer < actions.size();
    }

    /**
     * Updates the current pointer to the specified position in the action stack.
     *
     * @param size the new position for the pointer, representing the current
     *             action index in the stack
     */
    public void setPointer(int size) {
        this.pointer = size;
    }

    public int getPointer() {
        return pointer;
    }


    /**
     * Sets the current level for the controller.
     * This method is used to update the level that will be
     * managed and modified by the controller.
     *
     * @param level the Level object to be set as the current level
     */

    public void setCurrentLevel(Level level) {
        this.currentLevel = level;
    }
}