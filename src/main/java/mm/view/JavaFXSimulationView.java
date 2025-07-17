package mm.view;

import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.canvas.Canvas;
import javafx.scene.control.*;
import javafx.scene.input.DragEvent;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Pane;
import javafx.util.Pair;
import mm.controller.SimulationController;
import mm.model.Item;

import java.util.List;
import java.util.Optional;
import java.util.function.BiConsumer;

/**
 * JavaFX-spezifische Implementierung des SimulationView-Interfaces.
 * Diese Klasse dient als Brücke zwischen der FXML-UI und dem SimulationController.
 */
public class JavaFXSimulationView implements SimulationView {
    /**
     * A Canvas object used for rendering the simulation view.
     * This component serves as the primary drawing surface for visualizing
     * and interacting with elements within the simulation.
     * It is part of the JavaFX UI and managed within the associated controller.
     */
    @FXML
    protected Canvas simulationCanvas;
    /**
     * Represents a transparent overlay layer used for managing drag-and-drop interactions
     * within the simulation view. This layer is placed on top of other UI components
     * to handle visual feedback and user interaction during drag-and-drop events.
     * <p>
     * The drag layer allows various components and items to visually appear as they
     * are being dragged or repositioned within the application interface.
     */
    @FXML
    private Pane dragLayer;
    /**
     * Represents a button in the user interface that is used to trigger the simulation process.
     * This button is typically responsible for starting, pausing, or resuming a simulation
     * in the context of the JavaFX-based simulation view.
     * <p>
     * The button's behavior and state (e.g., enabled/disabled) are managed by the controlling
     * class to reflect the current simulation state and user interactions.
     */
    @FXML
    private Button simulateButton;
    /**
     * Represents the reset button in the user interface.
     * This button is used to reset the current state or content of the application
     * to its initial or default configuration. It is part of the JavaFX UI components
     * and is referenced using the @FXML annotation for controller access.
     */
    @FXML
    private Button resetButton;
    /**
     * Button component used for navigating back within the user interface.
     * Typically associated with returning to a previous view or menu in the application.
     * Controlled and accessed as part of the JavaFXSimulationView.
     */
    @FXML
    private Button backButton;
    /**
     * Represents the "Undo" button in the user interface.
     * This button is typically used to reverse the last action performed by the user.
     * The button's state (enabled or disabled) may be updated dynamically
     * based on whether there are actions available to undo.
     */
    @FXML
    private Button undoButton;
    /**
     * The redoButton is a UI control element in the JavaFXSimulationView that enables
     * users to redo the most recently undone action within the application. It is
     * part of the undo-redo functionality, providing a way to restore a previously
     * undone state in the simulation or editor.
     */
    @FXML
    private Button redoButton;
    /**
     * A toggle button in the UI that enables or disables the "deletion mode".
     * When activated, this mode allows the user to delete elements or entities
     * from the simulation interface.
     * <p>
     * This button is linked to events and logic in the controller to reflect
     * and modify the current state of the simulation view, providing interactive
     * control over the deletion functionality.
     */
    @FXML
    private ToggleButton deletionModeToggle;

    /**
     * Reference to the simulation controller used to manage the interaction between
     * the user interface and the underlying simulation logic. This controller is
     * responsible for handling simulation-specific operations such as initializing
     * and updating the simulation state, processing user interactions, and managing
     * data flow between the UI and simulation back-end.
     * <p>
     * The controller must be explicitly set using the {@code setController(SimulationController)}
     * method before the view is fully functional. Once set, it enables proper interaction
     * with the simulation logic and facilitates coordinated updates to the view.
     */
    protected SimulationController controller;

    /**
     * Represents a string format specifier for floating-point numbers, ensuring they are formatted
     * to two decimal places when converted to a string.
     * This constant is primarily used to standardize numerical output formatting within the
     * simulation view, providing a consistent visual representation of floating-point values.
     */
    private final String runden = "%.2f";

    /**
     * Sets the controller for the simulation view, establishing the connection between the view and the controller.
     * It also sets this view as the controller's view and initializes event handlers for user interactions.
     *
     * @param controller the SimulationController instance to be associated with this view
     */
    public void setController(SimulationController controller) {
        this.controller = controller;
        controller.setView(this);
        setupEventHandlers();
    }

    /**
     * Sets up event handlers for various UI components and user interactions.
     * <p>
     * This method binds specific actions to the components in the view, enabling interaction
     * with the underlying controller. It includes event handlers for button actions, drag-and-drop
     * operations, and mouse events on the simulation canvas.
     * <p>
     * The following actions are set up:
     * - Simulation control buttons (simulate, reset, back, undo, redo) are connected to their respective
     * methods in the controller to toggle simulation state, reset or navigate the simulation, and manage
     * undo/redo actions.
     * - The deletion mode toggle is connected to enable toggling of the deletion mode.
     * - The drag-and-drop layer is equipped with handlers for drag-over and drag-dropped events.
     * - The canvas is assigned a mouse click handler to handle interactions specific to the simulation canvas.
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
     * Handles the click event on the simulation canvas.
     * <p>
     * This method is triggered when the user clicks on the canvas and delegates
     * the event to the controller's {@code onPlace} method, enabling actions
     * like placing components or interacting with the simulation environment.
     *
     * @param event the MouseEvent triggered by the user clicking on the canvas,
     *              containing information about the mouse position and button state
     */
    @Override
    public void handleCanvasClick(MouseEvent event) {
        if (controller != null) {
            controller.onPlace(event);
        }
    }

    /**
     * Enables or disables the simulate button, allowing or preventing user interaction.
     *
     * @param enabled true to enable the simulate button, false to disable it
     */
    @Override
    public void setSimulateButtonEnabled(boolean enabled) {
        simulateButton.setDisable(!enabled);
    }


    /**
     * Handles the drag-over event when an item is dragged over the simulation view.
     * Delegates the handling of the event to the associated controller if it is set.
     *
     * @param event The DragEvent containing details about the ongoing drag operation,
     *              including cursor position and transfer modes.
     */
    @Override
    public void handleDragOver(DragEvent event) {
        if (controller != null) {
            controller.handleDragOver(event);
        }
    }

    /**
     * Handles the drop event of a drag-and-drop operation.
     * Delegates the handling of this event to the controller if it is available.
     *
     * @param event The DragEvent containing details about the drag-and-drop operation.
     */
    public void handleDragDropped(DragEvent event) {
        if (controller != null) {
            controller.handleDragDropped(event);
        }
    }

    /**
     * Retrieves the canvas object used for simulation in the view.
     * This canvas is utilized for rendering and managing simulation visuals.
     *
     * @return the {@code Canvas} instance representing the simulation area.
     */
    @Override
    public Canvas getSimulationCanvas() {
        if (simulationCanvas == null) {
            return new Canvas();
        }
        return simulationCanvas;
    }

    /**
     * Returns the drag layer pane used for managing drag-and-drop operations
     * within the simulation view.
     *
     * @return the Pane instance representing the drag layer
     */
    @Override
    public Pane getDragLayer() {
        return dragLayer;
    }

    /**
     * Updates the text displayed on the simulation button.
     *
     * @param text the new text to be displayed on the simulation button
     */
    @Override
    public void updateSimulationButtonText(String text) {
        simulateButton.setText(text);
    }

    /**
     * Updates the state of the undo and redo buttons based on the provided parameters.
     * Enables or disables the buttons depending on the availability of undo or redo actions.
     *
     * @param canUndo a boolean indicating whether undo actions are available;
     *                if true, the undo button will be enabled, otherwise disabled.
     * @param canRedo a boolean indicating whether redo actions are available;
     *                if true, the redo button will be enabled, otherwise disabled.
     */
    @Override
    public void updateUndoRedoButtons(boolean canUndo, boolean canRedo) {
        undoButton.setDisable(!canUndo);
        redoButton.setDisable(!canRedo);
    }

    /**
     * Enables or disables specific UI controls based on the provided flag and
     * the current state of the controller's undo/redo functionality.
     *
     * @param enabled a boolean flag indicating whether the controls should be enabled.
     *                If true, the controls are enabled based on additional conditions,
     *                such as whether undo or redo operations are available.
     */
    @Override
    public void setControlsEnabled(boolean enabled) {
        undoButton.setDisable(!enabled || !controller.canUndo());
        redoButton.setDisable(!enabled || !controller.canRedo());
        deletionModeToggle.setDisable(!enabled);
    }

    /**
     * Toggles the deletion mode in the user interface to the specified state.
     *
     * @param selected true to enable deletion mode, false to disable it
     */
    @Override
    public void setDeletionModeToggle(boolean selected) {
        deletionModeToggle.setSelected(selected);
    }

    /**
     * Updates the state of editor-related buttons, including Undo, Redo, and Deletion Mode toggle,
     * based on the provided parameters.
     *
     * @param canUndo      indicates whether the undo action is available. If false, the Undo button will be disabled.
     * @param canRedo      indicates whether the redo action is available. If false, the Redo button will be disabled.
     * @param deletionMode indicates whether the deletion mode is active. This will toggle and style the Deletion Mode button accordingly.
     */
    @Override
    public void updateEditorButtonsState(boolean canUndo, boolean canRedo, boolean deletionMode) {
        undoButton.setDisable(!canUndo);
        redoButton.setDisable(!canRedo);
        deletionModeToggle.setSelected(deletionMode);

        // 2) Deletion-Toggle nur aktivieren, wenn es überhaupt etwas zu löschen gibt (canUndo == true)
        deletionModeToggle.setDisable(!canUndo);

        // 3) Toggle-Status setzen
        deletionModeToggle.setSelected(deletionMode);

        // 4) Visuelles Feedback: halbierte Opacity, wenn disabled
        deletionModeToggle.setOpacity(canUndo ? 1.0 : 0.5);

        // deletionModeToggle Button Toggle optisch anzeigen
        if (deletionMode) {
            // rot / halbtransparent
            deletionModeToggle.setStyle("-fx-background-color: rgba(255, 0, 0, 0.3);-fx-font-size:10;");
        } else {
            // leere Inline-Style => CSS-Klasse .game-button übernimmt
            deletionModeToggle.setStyle("-fx-background-color:white; -fx-font-size:10;");
        }
    }

    /**
     * Displays an informational alert dialog with the specified title and message.
     * The alert is shown with a "Wait" button, and it blocks until the user dismisses it.
     *
     * @param title   the title text for the alert dialog
     * @param message the content message to display within the alert dialog
     */
    @Override
    public void showAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    /**
     * Displays a dialog to save a level. This method allows the user to provide
     * input, such as a name and description for the level, and passes that input
     * to the specified callback function for further processing.
     *
     * @param callback a BiConsumer that processes the user inputs from the dialog,
     *                 where the first parameter is the level name and the second
     *                 parameter is the level description
     */
    @Override
    public void showSaveLevelDialog(BiConsumer<String, String> callback) {

    }

    /**
     * Displays a dialog to select a target for a specific WIN_ZONE from the provided lists.
     * The selection is processed through a callback function if both WIN_ZONE and target are selected.
     *
     * @param winZones         the list of WIN_ZONE items available for selection
     * @param potentialTargets the list of potential target items to be associated with a WIN_ZONE
     * @param targetCallback   the callback function to handle the selected WIN_ZONE ID and target object ID
     */
    @Override
    public void showTargetSelectionDialog(List<Item> winZones, List<Item> potentialTargets, BiConsumer<String, String> targetCallback) {
        // Dialog erstellen
        Dialog<Pair<Item, Item>> dialog = new Dialog<>();
        dialog.setTitle("WIN_ZONE Target setzen");
        dialog.setHeaderText("Wählen Sie eine WIN_ZONE und ein Zielobjekt aus");

        // Buttons konfigurieren
        ButtonType setTargetButtonType = new ButtonType("Target setzen", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelButtonType = new ButtonType("Abbrechen", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().addAll(setTargetButtonType, cancelButtonType);

        // Layout erstellen
        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20, 150, 10, 10));

        // ComboBoxen für WIN_ZONE und Target
        ComboBox<Item> winZoneComboBox = new ComboBox<>();
        winZoneComboBox.setPromptText("WIN_ZONE auswählen");
        winZoneComboBox.getItems().addAll(winZones);

        ComboBox<Item> targetComboBox = new ComboBox<>();
        targetComboBox.setPromptText("Zielobjekt auswählen");
        targetComboBox.getItems().addAll(potentialTargets);

        // Cell Factories für schönere Darstellung
        winZoneComboBox.setCellFactory(param -> new ListCell<>() {
            @Override
            protected void updateItem(Item item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText("WIN_ZONE bei (" + String.format( runden, item.getX()) +
                            ", " + String.format(runden, item.getY()) + ")");
                }
            }
        });

        targetComboBox.setCellFactory(param -> new ListCell<>() {
            @Override
            protected void updateItem(Item item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(item.getType() + " bei (" + String.format(runden, item.getX()) +
                            ", " + String.format(runden, item.getY()) + ")");
                }
            }
        });

        // Gleiche Darstellung für die selektierten Items
        winZoneComboBox.setButtonCell(winZoneComboBox.getCellFactory().call(null));
        targetComboBox.setButtonCell(targetComboBox.getCellFactory().call(null));

        // Zum Grid hinzufügen
        grid.add(new Label("WIN_ZONE:"), 0, 0);
        grid.add(winZoneComboBox, 1, 0);
        grid.add(new Label("Zielobjekt:"), 0, 1);
        grid.add(targetComboBox, 1, 1);

        dialog.getDialogPane().setContent(grid);

        // Ergebnis-Konverter setzen
        dialog.setResultConverter(dialogButton -> {
            if (dialogButton == setTargetButtonType) {
                return new Pair<>(winZoneComboBox.getValue(), targetComboBox.getValue());
            }
            return null;
        });

        // Dialog anzeigen und Ergebnis verarbeiten
        Optional<Pair<Item, Item>> result = dialog.showAndWait();
        result.ifPresent(pair -> {
            Item winZone = pair.getKey();
            Item target = pair.getValue();

            if (winZone != null && target != null) {
                // Target-ID über Callback setzen
                targetCallback.accept(winZone.getId(), target.getId());

                // Benutzer informieren
                showAlert("Target gesetzt",
                        "WIN_ZONE bei (" + String.format(runden, winZone.getX()) +
                                ", " + String.format(runden, winZone.getY()) +
                                ") ist jetzt mit dem " + target.getType() +
                                " bei (" + String.format(runden, target.getX()) +
                                ", " + String.format(runden, target.getY()) + ") verknüpft.");
            }
        });
    }

}
