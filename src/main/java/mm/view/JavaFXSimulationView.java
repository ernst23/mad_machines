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
     * Enables or disables the simulate button in the user interface.
     *
     * @param enabled true to enable the simulate button, false to disable it
     */
    @Override
    public void setSimulateButtonEnabled(boolean enabled) {
        simulateButton.setDisable(!enabled);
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

        // 2) Deletion-Toggle nur aktivieren, wenn es überhaupt etwas zu löschen gibt (canUndo == true)
        boolean toggleEnabled = canUndo;
        deletionModeToggle.setDisable(!toggleEnabled);

        // 3) Toggle-Status setzen
        deletionModeToggle.setSelected(deletionMode);

        // 4) Visuelles Feedback: halbierte Opacity, wenn disabled
        deletionModeToggle.setOpacity(toggleEnabled ? 1.0 : 0.5);

        // deletionModeToggle Button Toggle optisch anzeigen
        if (deletionMode) {
            // rot / halbtransparent
            deletionModeToggle.setStyle("-fx-background-color: rgba(255, 0, 0, 0.3);-fx-font-size:10;");
        } else {
            // leere Inline-Style => CSS-Klasse .game-button übernimmt
            deletionModeToggle.setStyle("-fx-background-color:white; -fx-font-size:10;");
        }
    }

    @Override
    public void showAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    public void showSaveLevelDialog(BiConsumer<String, String> callback) {

    }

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
        winZoneComboBox.setCellFactory(param -> new ListCell<Item>() {
            @Override
            protected void updateItem(Item item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText("WIN_ZONE bei (" + String.format("%.2f", item.getX()) +
                            ", " + String.format("%.2f", item.getY()) + ")");
                }
            }
        });

        targetComboBox.setCellFactory(param -> new ListCell<Item>() {
            @Override
            protected void updateItem(Item item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(item.getType() + " bei (" + String.format("%.2f", item.getX()) +
                            ", " + String.format("%.2f", item.getY()) + ")");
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
                        "WIN_ZONE bei (" + String.format("%.2f", winZone.getX()) +
                                ", " + String.format("%.2f", winZone.getY()) +
                                ") ist jetzt mit dem " + target.getType() +
                                " bei (" + String.format("%.2f", target.getX()) +
                                ", " + String.format("%.2f", target.getY()) + ") verknüpft.");
            }
        });
    }


}
