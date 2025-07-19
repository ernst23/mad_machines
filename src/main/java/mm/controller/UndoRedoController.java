package mm.controller;

import mm.model.Action;
import mm.model.Item;
import mm.model.Level;

import java.util.ArrayList;
import java.util.List;

/**
 * Verwaltet Undo/Redo-Operationen über eine lineare Aktions-Historie.
 * <p>
 * Modell: Cursor-/Pointer-Prinzip:
 * <ul>
 *   <li>Aktionen in {@code [0, pointer)} gelten als ausgeführt.</li>
 *   <li>{@code pointer} zeigt auf die nächste Redo-Aktion.</li>
 *   <li>Undo dekrementiert {@code pointer} und kehrt Aktion an {@code pointer} (nach Dekrement) um.</li>
 *   <li>Redo führt Aktion an {@code pointer} aus und inkrementiert danach.</li>
 *   <li>Wird nach einem Undo eine neue Aktion hinzugefügt (Pointer nicht am Ende), wird der Redo-Zweig abgeschnitten.</li>
 * </ul>
 * Nebenwirkungen (Physik / Modell / UI) werden über den gesetzten {@link SimulationController}
 * (bzw. dessen Subklassen wie {@link LevelController} oder {@link SandboxController}) ausgeführt.
 */
public class UndoRedoController {

    // ==================================================
    // Felder
    // ==================================================

    /**
     * Zentraler Controller für Physik, Rendering und UI-Aktualisierungen.
     * Kann eine Instanz von {@link SimulationController}, {@link LevelController} oder
     * {@link SandboxController} sein. Darf zu Beginn null sein.
     */
    private SimulationController controller;

    /**
     * Aktuell aktives Level (für Modell-Updates wie Items-Liste).
     * Ist öffentlich wie in deiner ursprünglichen Struktur; kann später gekapselt werden.
     */
    public Level currentLevel;

    /**
     * Liste aller bisher hinzugefügten Aktionen (Undo/Redo-Historie).
     * Gültiger „ausgeführter“ Bereich ist {@code [0, pointer)}.
     * Wird in der Mitte eine neue Aktion eingetragen, werden Elemente
     * ab {@code pointer} entfernt (Redo-Zweig abgeschnitten).
     */
    private List<Action> actions = new ArrayList<>();

    /**
     * Zeigt auf die nächste Redo-Aktion:
     * <ul>
     *   <li>0 ≤ pointer ≤ actions.size()</li>
     *   <li>Aktuelle Implementierung macht Undo nur möglich, wenn {@code pointer > 1}
     *       (erste Aktion ist damit nicht rückgängig machbar).</li>
     * </ul>
     */
    private int pointer = 0;

    // ==================================================
    // Öffentliche API
    // ==================================================

    /**
     * Fügt eine neue Aktion hinzu. Befindet sich der Pointer nicht am Ende,
     * wird der (potentielle) Redo-Zweig abgeschnitten.
     *
     * @param action hinzuzufügende Aktion (ignoriert {@code null})
     */
    public void addAction(Action action) {
        if (action == null) return;
        if (pointer < actions.size()) {
            actions = new ArrayList<>(actions.subList(0, pointer));
        }
        actions.add(action);
        pointer = actions.size();
    }

    /**
     * Macht die zuletzt ausgeführte Aktion rückgängig (falls möglich).
     * Aktuell nur möglich, wenn mindestens zwei Aktionen ausgeführt wurden
     * ({@code pointer > 1}); dadurch bleibt die erste Aktion bestehen.
     * (Falls du die erste Aktion ebenfalls rückgängig machen möchtest,
     * Bedingung auf {@code pointer > 0} ändern.)
     */
    public void undo() {
        if (pointer > 1) {
            pointer--;
            Action action = actions.get(pointer);

            // Inventar / Mengen zuerst zurücksetzen
            if (action.hasAmountInfo()) {
                updateModelForUndo(action);
            }

            // Invertierte Operation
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
                default:
                    // Unbekannter Typ – kein Logging hier
            }
        }
    }

    /**
     * Führt die nächste Aktion erneut aus (Redo), sofern vorhanden.
     */
    public void redo() {
        if (pointer < actions.size()) {
            Action action = actions.get(pointer);

            if (action.hasAmountInfo()) {
                updateModelForRedo(action);
            }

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
                default:
                    // kein Logging
            }

            pointer++;
        }
    }

    /**
     * Prüft, ob aktuell ein Undo möglich ist.
     *
     * @return {@code true}, wenn Undo möglich
     */
    public boolean canUndo() {
        return pointer > 1;
    }

    /**
     * Prüft, ob aktuell ein Redo möglich ist.
     *
     * @return {@code true}, wenn Redo möglich
     */
    public boolean canRedo() {
        return pointer < actions.size();
    }

    /**
     * Setzt den zentralen Simulation-/Level-/Sandbox-Controller.
     *
     * @param controller Instanz oder {@code null}
     */
    public void setController(SimulationController controller) {
        if (controller == null) {
            return;
        }
        this.controller = controller;
    }

    /**
     * Legacy-Alias für {@link #setController(SimulationController)}.
     * <p>
     * Beibehaltung für ältere Code-Stellen, die noch {@code setSimulationController(...)}
     * aufrufen. Delegiert direkt an {@link #setController(SimulationController)}.
     *
     * @param simulationController der zu setzende Controller (bei {@code null} ignoriert)
     */
    public void setSimulationController(SimulationController simulationController) {
        setController(simulationController);
    }

    /**
     * Liefert die (mutable) interne Aktionsliste.
     * Direkte Änderungen können Invarianten verletzen – vorsichtig verwenden.
     *
     * @return Referenz auf die interne Liste
     */
    public List<Action> getActions() {
        return actions;
    }

    /**
     * Ersetzt die komplette Aktionsliste. Setzt den Pointer ans Ende
     * (alle Aktionen gelten als ausgeführt).
     *
     * @param actions neue Liste (bei {@code null} wird geleert)
     */
    public void setActions(List<Action> actions) {
        if (actions == null) {
            this.actions = new ArrayList<>();
            this.pointer = 0;
        } else {
            this.actions = new ArrayList<>(actions);
            this.pointer = this.actions.size();
        }
    }

    /**
     * Liefert den aktuellen Pointer (Index der nächsten Redo-Aktion).
     *
     * @return Pointer-Wert
     */
    public int getPointer() {
        return pointer;
    }

    /**
     * Setzt den Pointer direkt.
     * Achtung: Keine Validierung – sicherstellen, dass
     * {@code 0 ≤ pointer ≤ actions.size()} gilt.
     *
     * @param pointer neuer Wert
     */
    public void setPointer(int pointer) {
        this.pointer = pointer;
    }

    /**
     * Setzt das aktuelle Level (für Modell-Updates).
     *
     * @param level Level oder {@code null}
     */
    public void setCurrentLevel(Level level) {
        this.currentLevel = level;
    }

    // ==================================================
    // Private Hilfsmethoden (Modell / Inventar)
    // ==================================================

    /**
     * Aktualisiert Inventar/Mengen für eine Undo-Operation
     * (stellt vorherige Anzahl wieder her).
     *
     * @param action betroffene Aktion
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
     * Aktualisiert Inventar/Mengen für eine Redo-Operation
     * (stellt neue Anzahl erneut her).
     *
     * @param action betroffene Aktion
     */
    private void updateModelForRedo(Action action) {
        if (controller instanceof LevelController) {
            ((LevelController) controller).updateAllowedItemAmount(
                    action.getItemType(),
                    action.getNewAmount()
            );
        }
    }

    // ==================================================
    // Private Hilfsmethoden (Physik + Modell)
    // ==================================================

    /**
     * Stellt ein Item (physikalisch & modellseitig) wieder her und aktualisiert UI.
     *
     * @param item wiederherzustellendes Item
     */
    private void place(Item item) {
        if (controller == null || item == null) return;

        controller.redoPhysicsItem(
                item.getX(),
                item.getY(),
                Math.toRadians(item.getAngle()),
                item.getType(),
                item.getId(),
                true
        );

        if (currentLevel != null) {
            currentLevel.getItems().removeIf(i -> item.getId().equals(i.getId()));
            currentLevel.addItem(cloneItem(item));
        }

        notifyControllerOfChange();
    }

    /**
     * Entfernt ein Item (physikalisch & modellseitig) und aktualisiert UI.
     *
     * @param item zu entfernendes Item
     */
    private void remove(Item item) {
        if (controller == null || item == null) {
            return;
        }

        controller.removePhysicsItem(item.getX(), item.getY());

        if (currentLevel != null) {
            currentLevel.getItems().removeIf(i -> item.getId().equals(i.getId()));
        }

        notifyControllerOfChange();
    }

    /**
     * Verschiebt ein Item (Undo/Redo für MOVE-Aktionen) und synct Modell & UI.
     *
     * @param from Zustand vor der Bewegung
     * @param to   Zustand nach der Bewegung
     */
    private void move(Item from, Item to) {
        if (controller == null || from == null || to == null) {
            return;
        }

        controller.moveItem(from, to);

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

        notifyControllerOfChange();
    }

    // ==================================================
    // Private Hilfsmethoden (UI)
    // ==================================================

    /**
     * Aktualisiert die UI nach einer Undo/Redo-Operation oder einem Modell-Update.
     * Delegiert abhängig vom konkreten Controller-Typ und führt
     * einen sicheren Refresh des JSON-Editors (JavaFX Thread) aus.
     */
    private void notifyControllerOfChange() {
        if (controller == null) {
            return;
        }

        try {
            if (controller instanceof LevelController) {
                ((LevelController) controller).updateUIAfterUndoRedo();
            } else if (controller instanceof SandboxController) {
                controller.renderWorld();
                controller.updateEditorButtons();
            } else {
                controller.renderWorld();
            }

            if (controller.view != null) {
                javafx.application.Platform.runLater(() -> {
                    try {
                        controller.view.updateJsonEditor();
                    } catch (Exception ignored) {
                    }
                });
            }
        } catch (Exception ignored) {
        }
    }

    // ==================================================
    // Private Hilfsmethoden (Utility)
    // ==================================================

    /**
     * Erzeugt eine (flache) Kopie eines Items, um Referenz-Sharing zu vermeiden.
     *
     * @param src Quell-Item
     * @return Kopie des Items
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
}
