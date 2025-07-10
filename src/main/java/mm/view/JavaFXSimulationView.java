package mm.view;

import javafx.fxml.FXML;
import javafx.scene.canvas.Canvas;
import javafx.scene.control.Button;
import javafx.scene.control.ToggleButton;
import javafx.scene.input.DragEvent;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Pane;
import mm.controller.SimulationController;

/**
 * JavaFX-spezifische Implementierung des SimulationView-Interfaces.
 * Diese Klasse dient als Brücke zwischen der FXML-UI und dem SimulationController.
 */
public class JavaFXSimulationView implements SimulationView {
    @FXML
    private Canvas simulationCanvas;
    @FXML
    private Pane dragLayer;
    @FXML
    private Button simulateButton;
    @FXML
    private Button resetButton;
    @FXML
    private Button backButton;
    @FXML
    private Button undoButton;
    @FXML
    private Button redoButton;
    @FXML
    private ToggleButton deletionModeToggle;

    protected SimulationController controller;

    /**
     * Setzt den Controller für diese View und initialisiert die Benutzeroberfläche.
     *
     * @param controller Der zu verwendende SimulationController
     */
    public void setController(SimulationController controller) {
        this.controller = controller;
        controller.setView(this);
        setupEventHandlers();
    }

    /**
     * Initialisiert die Event-Handler für UI-Elemente.
     */
    private void setupEventHandlers() {
        simulateButton.setOnAction(e -> controller.toggleSimulation());
        resetButton.setOnAction(e -> controller.resetSimulation());
        backButton.setOnAction(e -> controller.onBack());
        undoButton.setOnAction(e -> controller.undo());
        redoButton.setOnAction(e -> controller.redo());
        deletionModeToggle.setOnAction(e -> controller.toggleDeletionMode());

        // Drag-and-Drop Event-Handler
        dragLayer.setOnDragOver(this::handleDragOver);
        dragLayer.setOnDragDropped(this::handleDragDropped);

        // Maus-Event-Handler für Canvas
        simulationCanvas.setOnMouseClicked(this::handleCanvasClick);
    }

    /**
     * Verarbeitet Mausklick-Events auf dem Canvas.
     *
     * @param event Das MouseEvent
     */
    @Override
    public void handleCanvasClick(MouseEvent event) {
        if (controller != null) {
            controller.onPlace(event);
        }
    }

    /**
     * Verarbeitet Drag-Over-Events.
     *
     * @param event Das DragEvent
     */
    @Override
    public void handleDragOver(DragEvent event) {
        if (controller != null) {
            controller.handleDragOver(event);
        }
    }

    /**
     * Verarbeitet Drag-Dropped-Events.
     *
     * @param event Das DragEvent
     */
    public void handleDragDropped(DragEvent event) {
        if (controller != null) {
            controller.handleDragDropped(event);
        }
    }

    @Override
    public Canvas getSimulationCanvas() {
        return simulationCanvas;
    }

    @Override
    public Pane getDragLayer() {
        return dragLayer;
    }

    @Override
    public void updateSimulationButtonText(String text) {
        simulateButton.setText(text);
    }

    @Override
    public void updateUndoRedoButtons(boolean canUndo, boolean canRedo) {
        undoButton.setDisable(!canUndo);
        redoButton.setDisable(!canRedo);
    }

    @Override
    public void setControlsEnabled(boolean enabled) {
        undoButton.setDisable(!enabled || !controller.canUndo());
        redoButton.setDisable(!enabled || !controller.canRedo());
        deletionModeToggle.setDisable(!enabled);
    }

    @Override
    public void setDeletionModeToggle(boolean selected) {
        deletionModeToggle.setSelected(selected);
    }

    @Override
    public void updateEditorButtonsState(boolean canUndo, boolean canRedo, boolean deletionMode) {
        undoButton.setDisable(!canUndo);
        redoButton.setDisable(!canRedo);
        deletionModeToggle.setSelected(deletionMode);
    }
}
