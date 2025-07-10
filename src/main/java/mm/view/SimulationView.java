package mm.view;

import javafx.scene.canvas.Canvas;
import javafx.scene.input.DragEvent;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Pane;

/**
 * Interface für die Simulation-Ansicht, das die Methoden definiert, die eine
 * Benutzeroberfläche implementieren muss, um mit dem SimulationController zu arbeiten.
 * Diese Trennung ermöglicht es, Controller ohne UI-Abhängigkeiten zu testen.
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

}
