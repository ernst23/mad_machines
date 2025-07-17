package mm.view;

import javafx.scene.canvas.Canvas;
import javafx.scene.input.DragEvent;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Pane;
import mm.model.Item;

import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * This interface defines the view-related operations and interactions within a simulation.
 * It provides methods for UI updates, dialog handling, and user input processing.
 */
public interface SimulationView {
    /**
     * Gibt das Canvas-Element der Simulation zurück.
     *
     * @return Das Canvas-Element, auf dem die Simulation gezeichnet wird
     */
    Canvas getSimulationCanvas();

    /**
     * Gibt das Pane-Element zurück, das für Drag-and-Drop-Operationen verwendet wird.
     *
     * @return Das Pane-Element für Drag-and-Drop
     */
    Pane getDragLayer();

    /**
     * Aktualisiert den Text des Simulation-Buttons.
     *
     * @param text Der neue Text für den Button
     */
    void updateSimulationButtonText(String text);

    /**
     * Aktualisiert den Zustand der Undo- und Redo-Buttons.
     *
     * @param canUndo Ob der Undo-Button aktiviert sein soll
     * @param canRedo Ob der Redo-Button aktiviert sein soll
     */
    void updateUndoRedoButtons(boolean canUndo, boolean canRedo);

    /**
     * Aktiviert oder deaktiviert die Steuerelemente der Simulation.
     *
     * @param enabled Ob die Steuerelemente aktiviert sein sollen
     */
    void setControlsEnabled(boolean enabled);

    /**
     * Setzt den Zustand des Löschmodus-Toggles.
     *
     * @param selected Ob der Toggle ausgewählt sein soll
     */
    void setDeletionModeToggle(boolean selected);

    /**
     * Aktualisiert den Zustand der Editor-Buttons wie Undo, Redo und Löschmodus.
     */
    void updateEditorButtonsState(boolean canUndo, boolean canRedo, boolean deletionMode);

    /**
     * Verarbeitet einen Mausklick auf dem Canvas.
     *
     * @param event Das MouseEvent
     */
    default void handleCanvasClick(MouseEvent event) {
        // Default-Implementierung - wird von den Unterklassen überschrieben
    }

    /**
     * Verarbeitet Drag-Over-Events.
     *
     * @param event Das DragEvent
     */
    default void handleDragOver(DragEvent event) {
        // Default-Implementierung - wird von den Unterklassen überschrieben
    }

    /**
     * Zeigt einen Dialog zur Auswahl eines Targets für eine WIN_ZONE an.
     *
     * @param winZones         Liste der verfügbaren WIN_ZONEs
     * @param potentialTargets Liste der potentiellen Zielobjekte
     * @param targetCallback   Callback-Funktion, die aufgerufen wird, wenn ein Target ausgewählt wurde
     */
    void showTargetSelectionDialog(List<Item> winZones, List<Item> potentialTargets, BiConsumer<String, String> targetCallback);

    /**
     * Zeigt einen Alert-Dialog mit den angegebenen Informationen an.
     *
     * @param title   Titel des Dialogs
     * @param message Nachricht im Dialog
     */
    void showAlert(String title, String message);

    /**
     * Aktiviert oder deaktiviert den Simulate-Button.
     *
     * @param enabled true, wenn der Button aktiviert werden soll
     */
    void setSimulateButtonEnabled(boolean enabled);

    /**
     * Zeigt einen Dialog zum Speichern eines Levels.
     * Callback erhält (levelName, levelDescription).
     */
    void showSaveLevelDialog(BiConsumer<String, String> callback);

    /**
     * Sandbox-spezifisch: Dialog zum Laden anzeigen
     */
    default void showLoadLevelDialog(List<String> availableLevels, Consumer<String> callback) {
    }

    /**
     * Sandbox-spezifisch: Fehlermeldung anzeigen
     */
    default void showErrorMessage(String message) {
    }

    /**
     * Sandbox-spezifisch: Erfolgsmeldung anzeigen
     */
    default void showSuccessMessage(String message) {
    }

    /**
     * Updates the JSON editor view to reflect any changes in the application state.
     * This method is typically invoked to ensure that the JSON editor is synchronized
     * with the current state of the simulation or editor, providing an accurate and
     * up-to-date representation of underlying data.
     */
    default void updateJsonEditor() {
    }


}
