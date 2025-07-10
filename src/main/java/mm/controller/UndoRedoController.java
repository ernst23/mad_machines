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
    // Simulationszustand-Controller, der die physikalischen Operationen ausführt
    private SimulationController simulationController;

    // Referenz auf den übergeordneten Controller (typischerweise LevelController)
    private SimulationController controller;

    // Aktuelles Level
    public Level currentLevel;

    // Liste der ausgeführten Aktionen
    private List<Action> actions = new ArrayList<>();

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
        simulationController.redoPhysicsItem(
                item.getX(),
                item.getY(),
                item.getAngle(),
                item.getType(),
                item.getId(),
                true
        );

        // Aktualisiere das Modell
        if (currentLevel != null) {
            currentLevel.addItem(item);
        }

        // Benachrichtige den Controller, dass eine Änderung stattgefunden hat
        if (controller != null) {
            notifyControllerOfChange();
        }
    }

    /**
     * Entfernt ein Item aus der Simulation.
     *
     * @param item Das zu entfernende Item
     */
    private void remove(Item item) {
        // Null-Check hinzufügen
        if (item == null) {
            System.err.println("Warnung: Versuch, ein nicht existierendes Item zu entfernen");
            return;
        }

        simulationController.removePhysicsItem(item.getX(), item.getY());

        // Aktualisiere das Modell
        if (currentLevel != null) {
            currentLevel.removeItem(item);
        }

        // Benachrichtige den Controller, dass eine Änderung stattgefunden hat
        if (controller != null) {
            notifyControllerOfChange();
        }
    }


    /**
     * Bewegt ein Item in der Simulation.
     *
     * @param from Das Quell-Item (aktuelle Position)
     * @param to   Das Ziel-Item (neue Position)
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

        try {
            // Verwende die Methode des simulationControllers zum Bewegen des Items
            simulationController.moveItem(from, to);

            // Aktualisiere die UI nach der Änderung
            notifyControllerOfChange();
        } catch (Exception e) {
            System.err.println("Fehler beim Bewegen des Items: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Benachrichtigt den Controller über Änderungen, die durch Undo/Redo-Operationen entstanden sind.
     * Der Controller kann dann entscheiden, wie er die UI aktualisiert.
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
                // Für SandboxController aktualisieren wir die Welt und die Buttons
                if (simulationController != null) {
                    simulationController.renderWorld();
                    controller.updateEditorButtons();
                }
            } else {
                // Für andere Controller-Typen
                if (simulationController != null) {
                    simulationController.renderWorld();
                }
            }
        } catch (Exception e) {
            System.err.println("Fehler beim Aktualisieren der UI: " + e.getMessage());
            e.printStackTrace();
        }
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

        // Füge eventuell weitere Initialisierungsschritte hier ein
    }

    /**
     * Prüft, ob der simulationController korrekt initialisiert ist
     *
     * @return true, wenn der Controller gültig ist, sonst false
     */
    private boolean isControllerValid() {
        return simulationController != null;
    }

    public void setController(SimulationController controller) {
        this.controller = controller;
    }

    public List<Action> getActions() {
        return actions;
    }

    public void setActions(List<Action> actions) {
        this.actions = actions;
    }

    public int getPointer() {
        return pointer;
    }

    public void setPointer(int pointer) {
        this.pointer = pointer;
    }

    public void setCurrentLevel(Level level) {
        this.currentLevel = level;
    }
}