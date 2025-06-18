package mm.controller;

import mm.model.Action;
import mm.model.Item;

import java.util.List;

public class UndoRedoController {
    private List<Action> actions;
    private int pointer = 0;
    private SimulationController Controller;

    public void addAction(Action action) {
        // Entferne alle Aktionen nach dem aktuellen Pointer
        while (actions.size() > pointer) {
            actions.remove(pointer);
        }
        actions.add(action);
        pointer++;
        System.out.println("Action " + action.getActionType() + " added at " + (pointer - 1));
    }

    public void undo() {
        for (int i = 0; i < actions.size(); i++) {
            System.out.println("Undo ausführen, Listenelement: " + i + ", Aktion: " + actions.get(i).getActionType());
        }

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
                    // Erst neuen Zustand entfernen
                    move(action.getItem(), action.getItemBefore());
                    break;
            }
            System.out.println("Undo: " + action.getActionType() + " at " + pointer);
        }
    }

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

    private void place(Item item) {
        float x = item.getX();
        float y = item.getY();
        Controller.redoPhysicsItem(x, y, item.getAngle(), item.getType(), item.getId(), true);
        System.out.println("Item " + item.getType() + " placed");
        System.out.println("Pointer: " + pointer + " Groesse Liste:" + actions.size());
    }

    private void remove(Item item) {
        float x = item.getX();
        float y = item.getY();
        Controller.removePhysicsItem(x, y);
        System.out.println("Item " + item.getType() + " removed");
        System.out.println("Pointer: " + pointer + " Groesse Liste:" + actions.size());
    }

    public void move(Item item, Item itemBefore) {
        Controller.moveItem(item, itemBefore);
    }

    public void setLevelController(LevelController levelController) {
        this.Controller = levelController;
    }

    public void setSandboxController(SandboxController sandboxController) {
        this.Controller = sandboxController;
    }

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

    public void setPointer(int size) {
        this.pointer = size;
    }
}