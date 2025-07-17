package mm.controller;

import mm.model.Action;
import mm.model.Item;
import mm.model.Level;

import java.util.ArrayList;
import java.util.List;

/**
 * Controller für die Verwaltung von Undo/Redo-Operationen im Spiel.
 * Verwaltet eine Liste von Aktionen und ermöglicht das Rückgängigmachen (Undo)
 * und Wiederherstellen (Redo) von Aktionen.
 */
public class UndoRedoController {
    /**
     * The `simulationController` is responsible for managing and executing
     * the physical operations within the simulation. It serves as the primary
     * controller for handling changes and updates to the state of the simulation
     * environment.
     * <p>
     * This variable is used internally by the `UndoRedoController` to interact with
     * the simulation during undo and redo operations, ensuring consistent updates to
     * the simulation state in response to user actions.
     */
    // Simulationszustand-Controller, der die physikalischen Operationen ausführt
    private SimulationController simulationController;

    /**
     * A reference to the parent controller, typically an instance of
     * LevelController or a similar simulation controller. Used to delegate
     * and coordinate undo and redo operations within the simulation.
     */
    // Referenz auf den übergeordneten Controller (typischerweise LevelController)
    private SimulationController controller;

    /**
     * Represents the currently active level in the {@code UndoRedoController}.
     * It is used to perform operations related to the actions within the active level
     * such as undoing or redoing user actions.
     */
    // Aktuelles Level
    public Level currentLevel;

    /**
     * A list of actions managed by the UndoRedoController. This list serves as the
     * history of all actions performed within the context of the controller.
     * The actions stored in this list enable undo and redo operations to be
     * performed.
     */
    // Liste der ausgeführten Aktionen
    private List<Action> actions = new ArrayList<>();

    /**
     * Tracks the current position in the action list of the {@code UndoRedoController}.
     * This pointer indicates the position where the next undo or redo operation
     * would occur and provides control over navigation within the action history.
     */
    // Zeiger auf die aktuelle Position in der Aktionsliste
    private int pointer = 0;

    /**
     * Fügt eine neue Aktion zur Aktionsliste hinzu.
     * Wenn der Zeiger nicht am Ende der Liste ist, werden alle nachfolgenden Aktionen entfernt.
     *
     * @param action Die hinzuzufügende Aktion
     */
    public void addAction(Action action) {
        // Wenn der Zeiger nicht am Ende der Liste ist, entferne alle nachfolgenden Aktionen
        if (pointer < actions.size()) {
            actions = new ArrayList<>(actions.subList(0, pointer));
        }
        actions.add(action);
        pointer = actions.size();
    }

    /**
     * Macht die letzte Aktion rückgängig, indem der Zeiger um eins reduziert und die
     * entsprechende Aktion aus der Liste ausgeführt wird.
     */
    public void undo() {
        if (pointer > 1) {
            pointer--;
            Action action = actions.get(pointer);

            // Aktualisiere zuerst das Modell (für Inventar)
            if (action.hasAmountInfo()) {
                updateModelForUndo(action);
            }

            // Führe die entsprechende Operation aus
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
     * Führt die nächste Aktion erneut aus, indem der Zeiger um eins erhöht und die
     * entsprechende Aktion aus der Liste ausgeführt wird.
     */
    public void redo() {
        if (pointer < actions.size()) {
            Action action = actions.get(pointer);

            // Aktualisiere zuerst das Modell (für Inventar)
            if (action.hasAmountInfo()) {
                updateModelForRedo(action);
            }

            // Führe die entsprechende Operation aus
            switch (action.getActionType()) {
                case "place":
                    place(action.getItem());
                    break;
                case "remove":
                    remove(action.getItem());
                    break;
                case "move":
                    move(action.getItemBefore(), action.getItem());
                    break;
            }

            pointer++;
            System.out.println("Redo: " + action.getActionType() + " at " + pointer);
        }
    }

    /**
     * Aktualisiert das Modell für eine Undo-Operation.
     *
     * @param action Die Aktion, deren Modell aktualisiert werden soll
     */
    private void updateModelForUndo(Action action) {
        if (controller instanceof LevelController) {
            ((LevelController) controller).updateAllowedItemAmount(
                    action.getItemType(),
                    action.getPreviousAmount()
            );
        }
    }

    /**
     * Aktualisiert das Modell für eine Redo-Operation.
     *
     * @param action Die Aktion, deren Modell aktualisiert werden soll
     */
    private void updateModelForRedo(Action action) {
        if (controller instanceof LevelController) {
            ((LevelController) controller).updateAllowedItemAmount(
                    action.getItemType(),
                    action.getNewAmount()
            );

        }
    }

    /**
     * Platziert ein Item in der Simulation.
     *
     * @param item Das zu platzierende Item
     */
    private void place(Item item) {
        // 1) Physik-Objekt neu erstellen
        simulationController.redoPhysicsItem(
                item.getX(),
                item.getY(),
                Math.toRadians(item.getAngle()), // interne Physik erwartet Radian
                item.getType(),
                item.getId(),
                true
        );

        // 2) Modell aktualisieren (ID-basiert, Duplikate vermeiden)
        if (currentLevel != null) {
            currentLevel.getItems().removeIf(i -> item.getId().equals(i.getId()));
            currentLevel.addItem(cloneItem(item));
        }

        // 3) UI
        notifyControllerOfChange();
    }

    /**
     * Entfernt ein Item aus der Simulation.
     *
     * @param item Das zu entfernende Item
     */
    private void remove(Item item) {
        if (item == null) {
            System.err.println("Warnung: Versuch, ein nicht existierendes Item zu entfernen");
            return;
        }

        // 1) Physik entfernen (Koords in Welt-Metern → passt zur Methode)
        simulationController.removePhysicsItem(item.getX(), item.getY());

        // 2) Modell: ID-basiert löschen
        if (currentLevel != null) {
            currentLevel.getItems().removeIf(i -> item.getId().equals(i.getId()));
        }

        // 3) UI
        notifyControllerOfChange();
    }


    /**
     * Undo/Redo MOVE: verschiebt den Body (über SimulationController) und aktualisiert das Modell in-place.
     *
     * @param from Zustand VOR der Bewegung
     * @param to   Zustand NACH der Bewegung
     */
    private void move(Item from, Item to) {
        if (simulationController == null) {
            System.err.println("Fehler: simulationController ist nicht initialisiert");
            return;
        }
        if (from == null || to == null) {
            System.err.println("Fehler: Eines der Items ist null");
            return;
        }

        // 1) Physik verschieben (SimulationController macht screen->phys selber? Nein:
        //    SimulationController.moveItem erwartet 'to' als Ziel im FROM-Param; dort werden
        //    phys-Koords direkt verwendet. Wir nutzen SimulationController.moveItem(from, to).)
        simulationController.moveItem(from, to);

        // 2) Modell aktualisieren
        if (currentLevel != null) {
            currentLevel.getItems().stream()
                    .filter(i -> i.getId().equals(from.getId()))
                    .findFirst()
                    .ifPresent(i -> {
                        i.setX(to.getX());
                        i.setY(to.getY());
                        i.setAngle(to.getAngle());
                        i.setTargetId(to.getTargetId());
                    });
        }

        // 3) UI
        notifyControllerOfChange();
    }


    /**
     * Zentrale UI-Aktualisierung nach Undo/Redo/Modelländerungen.
     * - LevelController: delegiere an updateUIAfterUndoRedo()
     * - SandboxController: render + Buttons
     * - Fallback: render
     * - IMMER: JsonEditor refreshen (falls View vorhanden)
     */
    private void notifyControllerOfChange() {
        if (controller == null) {
            System.err.println("Warnung: Controller ist nicht gesetzt, kann UI nicht aktualisieren");
            return;
        }

        try {
            if (controller instanceof LevelController) {
                ((LevelController) controller).updateUIAfterUndoRedo();
            } else if (controller instanceof SandboxController) {
                if (simulationController != null) {
                    simulationController.renderWorld();
                    controller.updateEditorButtons();
                }
            } else {
                if (simulationController != null) {
                    simulationController.renderWorld();
                }
            }

            // --- NEU: Json-Editor IMMER refreshen (FX-Thread!) ---
            if (simulationController != null && simulationController.view != null) {
                // Wir wissen nicht in welchem Thread wir sind → sicherheitshalber FX-Dispatch.
                javafx.application.Platform.runLater(() -> {
                    try {
                        simulationController.view.updateJsonEditor();
                    } catch (Exception ex) {
                        System.err.println("Fehler beim Json-Refresh nach Undo/Redo: " + ex.getMessage());
                    }
                });
            }
            // ----------------------------------------------------

        } catch (Exception e) {
            System.err.println("Fehler beim Aktualisieren der UI: " + e.getMessage());
        }
    }

    /**
     * Hilfsfunktion: tiefe Kopie eines Items (verhindert Referenz-Sharing)
     */
    private Item cloneItem(Item src) {
        Item copy = new Item(
                src.getType(),
                src.getX(),
                src.getY(),
                src.getAngle(),
                src.getId()
        );
        copy.setIsMutable(src.isMutable());
        copy.setAmount(src.getAmount());
        copy.setTargetId(src.getTargetId());
        return copy;
    }


    /**
     * Gibt zurück, ob eine Undo-Operation möglich ist.
     *
     * @return true, wenn eine Undo-Operation möglich ist, sonst false
     */
    public boolean canUndo() {
        return pointer > 1;
    }

    /**
     * Gibt zurück, ob eine Redo-Operation möglich ist.
     *
     * @return true, wenn eine Redo-Operation möglich ist, sonst false
     */
    public boolean canRedo() {
        return pointer < actions.size();
    }

    // Getter und Setter

    /**
     * Setzt den simulationController und stellt sicher, dass er korrekt initialisiert ist.
     *
     * @param simulationController Der zu verwendende SimulationController
     */
    public void setSimulationController(SimulationController simulationController) {
        if (simulationController == null) {
            System.err.println("Warnung: Versuch, simulationController auf null zu setzen");
            return;
        }

        this.simulationController = simulationController;
        System.out.println("SimulationController erfolgreich gesetzt");
    }

    /**
     * Sets the controller for managing undo and redo operations.
     *
     * @param controller The SimulationController to be set as the controller
     */
    public void setController(SimulationController controller) {
        this.controller = controller;
    }

    /**
     * Retrieves the list of actions managed by the UndoRedoController.
     *
     * @return a list of Action objects representing the actions managed by the controller
     */
    public List<Action> getActions() {
        return actions;
    }

    /**
     * Sets the list of actions to be managed by the UndoRedoController.
     *
     * @param actions the list of Action objects to be set
     */
    public void setActions(List<Action> actions) {
        this.actions = actions;
    }

    /**
     * Retrieves the current pointer value that represents the position of the pointer
     * in the list of actions managed by the UndoRedoController.
     *
     * @return the current pointer value as an integer
     */
    public int getPointer() {
        return pointer;
    }

    /**
     * Sets the pointer value, which represents the current position in the list
     * of actions managed by the UndoRedoController.
     *
     * @param pointer the new position of the pointer as an integer
     */
    public void setPointer(int pointer) {
        this.pointer = pointer;
    }

    /**
     * Sets the current level for the {@code UndoRedoController}. This method updates
     * the internal reference to the active level being managed, allowing the controller
     * to perform operations related to the specified level.
     *
     * @param level the {@code Level} object to set as the current level
     */
    public void setCurrentLevel(Level level) {
        this.currentLevel = level;
    }
}