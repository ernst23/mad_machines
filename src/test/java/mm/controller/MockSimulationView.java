package mm.controller;

import javafx.scene.canvas.Canvas;
import javafx.scene.layout.Pane;
import mm.view.SimulationView;

/**
 * Mock-Implementierung des SimulationView-Interfaces für Testzwecke.
 * Diese Klasse ermöglicht das Testen von Controllern ohne JavaFX-Abhängigkeiten.
 */
public class MockSimulationView implements SimulationView {
    private Canvas canvas = new Canvas(800, 600);
    private Pane dragLayer = new Pane();

    private String simulationButtonText;
    private boolean controlsEnabled;
    private boolean undoEnabled;
    private boolean redoEnabled;
    private boolean deletionModeSelected;

    @Override
    public Canvas getSimulationCanvas() {
        return canvas;
    }

    @Override
    public Pane getDragLayer() {
        return dragLayer;
    }

    @Override
    public void updateSimulationButtonText(String text) {
        this.simulationButtonText = text;
    }

    @Override
    public void updateUndoRedoButtons(boolean canUndo, boolean canRedo) {
        this.undoEnabled = canUndo;
        this.redoEnabled = canRedo;
    }

    @Override
    public void setControlsEnabled(boolean enabled) {
        this.controlsEnabled = enabled;
    }

    @Override
    public void setDeletionModeToggle(boolean selected) {
        this.deletionModeSelected = selected;
    }

    @Override
    public void updateEditorButtonsState(boolean canUndo, boolean canRedo, boolean deletionMode) {
        this.undoEnabled = canUndo;
        this.redoEnabled = canRedo;
        this.deletionModeSelected = deletionMode;
    }

    // Getter für Tests
    public String getSimulationButtonText() {
        return simulationButtonText;
    }

    public boolean isControlsEnabled() {
        return controlsEnabled;
    }

    public boolean isUndoEnabled() {
        return undoEnabled;
    }

    public boolean isRedoEnabled() {
        return redoEnabled;
    }

    public boolean isDeletionModeSelected() {
        return deletionModeSelected;
    }
}
