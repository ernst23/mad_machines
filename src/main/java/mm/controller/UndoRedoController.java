package mm.controller;

import mm.model.Action;
import mm.model.Item;

import java.util.List;

/**
 * The UndoRedoController class manages the undo and redo functionality using a list of actions.
 * It allows actions such as "place", "remove", and "move" to be reverted or reapplied.
 */
public class UndoRedoController {
    private List<Action> actions;
    private int pointer = 0;
    private SimulationController Controller;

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
        System.out.println("Action " + action.getActionType() + " added at " + (pointer - 1));
    }

    /**
     * Reverts the last action if possible, ensuring any placed, removed, or moved
     * items are restored to their previous state. The method traverses the actions
     * list and reverses the operation at the current pointer position. Supported
     * action types include "remove", "place", and "move".
     *
     * Functionality:
     * - Decreases the pointer to reference the previous action in the stack.
     * - Executes the appropriate reversal operation (e.g., placing an item back if it was removed).
     *
     * Behavior:
     * - For "remove" actions: Calls the `place` method to restore the removed item.
     * - For "place" actions: Calls the `remove` method to revert the placed item.
     * - For "move" actions: Calls the `move` method to return the item to its previous position.
     *
     * Preconditions:
     * - Requires that `pointer > 1`, as the method does not revert initialization actions or actions
     *   when the pointer is at the beginning of the stack.
     *
     * Postconditions:
     * - Pointer is updated, reflecting the new position in the undo stack.
     * - The respective item is reverted to its prior state (e.g., removed, placed, or moved).
     */
    public void undo() {
       if (pointer > 1) {  // Änderung von 0 auf 1, da wir init nicht rückgängig machen wollen
            pointer--;
            Action action = actions.get(pointer);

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
     * Re-executes the most recently undone action if available.
     * The method moves the pointer forward, retrieves the current action at the pointer,
     * and applies the corresponding operation to reapply the action.
     *
     * Functionality:
     * - Processes the action at the current pointer in the actions list and increments the pointer.
     * - Executes the appropriate operation (e.g., placing an item back, removing an item, or moving an item).
     * - Outputs to the console for debugging purposes, including details about the redone action.
     *
     * Behavior:
     * - For "remove" actions: Calls the `remove` method to delete the item from the specified state.
     * - For "place" actions: Calls the `place` method to reposition or restore the item to the desired state.
     * - For "move" actions: Calls the `move` method with swapped items to redo a prior movement operation.
     *
     * Preconditions:
     * - Requires that the `pointer` is less than the size of the actions list, ensuring there are actions
     *   available to redo.
     *
     * Postconditions:
     * - Pointer is updated, reflecting the new position in the redo stack.
     * - The respective item is modified to match the operations defined in the redone action.
     */
    public void redo() {
        if (pointer < actions.size()) {
            Action action = actions.get(pointer);

            switch (action.getActionType()) {
                case "remove":
                    remove(action.getItem());
                    break;
                case "place":
                    place(action.getItem());
                    break;
                case "move":
                    //gleiche Methode wie bei undo, aber getauschte Items
                    move(action.getItemBefore(), action.getItem());
                    break;
            }
            pointer++;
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
        float x = item.getX();
        float y = item.getY();
        Controller.redoPhysicsItem(x, y, item.getAngle(), item.getType(), item.getId(), true);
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
        float x = item.getX();
        float y = item.getY();
        Controller.removePhysicsItem(x, y);
        System.out.println("Item " + item.getType() + " removed");
        System.out.println("Pointer: " + pointer + " Groesse Liste:" + actions.size());
    }

    /**
     * Moves the specified item to a new position in the system relative to another item.
     *
     * @param item the item to be moved, containing properties such as its position, type, and ID
     * @param itemBefore the item that serves as the reference point for the new position,
     *                   which helps determine where the specified item should be relocated
     */
    public void move(Item item, Item itemBefore) {
        Controller.moveItem(item, itemBefore);
    }

    /**
     * Sets the SimulationController for this UndoRedoController.
     *
     * @param Controller the SimulationController to be associated with this UndoRedoController
     */
    public void setController(SimulationController Controller) {
        this.Controller = Controller;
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
        return pointer > 1; // init-Action soll nicht rückgängig gemacht werden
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
}