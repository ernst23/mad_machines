package mm.view;

import javafx.fxml.FXML;
import javafx.scene.canvas.Canvas;
import javafx.scene.control.Button;
import javafx.scene.control.ListView;
import javafx.scene.control.ToggleButton;
import javafx.scene.input.DragEvent;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Pane;
import mm.controller.InventoryController;
import mm.controller.SandboxController;
import mm.model.ItemType;
import mm.service.NavigationService;

/**
 * JavaFX-spezifische Implementierung der Sandbox-Ansicht.
 * Erweitert die JavaFXSimulationView und fügt Sandbox-spezifische UI-Elemente hinzu.
 */
public class JavaFXSandboxView extends JavaFXSimulationView implements InventoryView {
    @FXML
    private Button saveButton;
    @FXML
    private Button loadButton;
    @FXML
    private ListView<ItemType> itemTypeList;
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
    @FXML
    private Button setTargetButton;


    private SandboxController sandboxController;

    /**
     * Initialisiert die Ansicht und erstellt den SandboxController.
     */
    @FXML
    public void initialize() {
        sandboxController = new SandboxController();

        // Controller und View verknüpfen
        setController(sandboxController);
        sandboxController.setView(this);

        // Übergebe die UI-Elemente an den Controller
        sandboxController.setSimulateButton(simulateButton);
        sandboxController.setSimulationCanvas(simulationCanvas);
        sandboxController.setDragLayer(dragLayer);
        sandboxController.setSaveButton(saveButton);
        sandboxController.setLoadButton(loadButton);
        sandboxController.setSetTargetButton(setTargetButton);

        // Controller initialisieren
        sandboxController.initialize();

    }

    /**
     * Setzt den NavigationService für diese View.
     *
     * @param navigationService Der zu verwendende NavigationService
     */
    public void setNavigationService(NavigationService navigationService) {
        if (sandboxController != null) {
            sandboxController.setNavigationService(navigationService);
        }
    }

    @FXML
    private void handleSetTargetButtonClicked() {
        // Diese Methode wird durch die FXML-Bindung aufgerufen
        if (sandboxController != null) {
            sandboxController.showTargetSelectionDialog();
        }
    }


    @Override
    public void handleCanvasClick(MouseEvent e) {
        if (sandboxController != null) {
            sandboxController.handleCanvasClick(e);
        }
    }

    @Override
    public void handleDragOver(DragEvent event) {
        if (sandboxController != null) {
            sandboxController.handleDragOver(event);
        }
    }

    @Override
    public void handleDragDropped(DragEvent event) {
        if (sandboxController != null) {
            sandboxController.handleDragDropped(event);
        }
    }

    @Override
    public void updateItemAmount(ItemType itemType, int amount) {
        // Aktualisiere die Anzeige für das Item im itemTypeList
        itemTypeList.refresh();
    }

    @Override
    public void setAmountEditable(boolean editable) {
        // Im Sandbox-Modus immer editierbar
        // Hier könnten wir eine Flag setzen, die bei der Cell-Factory verwendet wird
    }

    @Override
    public void clearItems() {
        itemTypeList.getItems().clear();
    }

    @Override
    public void addItem(ItemType itemType) {
        itemTypeList.getItems().add(itemType);
    }

    @Override
    public void setCellFactory(ItemTypeCellFactory cellFactory) {
        itemTypeList.setCellFactory(cellFactory);
    }

    @Override
    public void refreshDisplay() {
        itemTypeList.refresh();
    }

    @Override
    public ItemType getSelectedItemType() {
        return itemTypeList.getSelectionModel().getSelectedItem();
    }

    @Override
    public void setOnSelectionChangedListener(InventoryController.OnSelectionChangedListener listener) {
        itemTypeList.getSelectionModel().selectedItemProperty().addListener(
                (observable, oldValue, newValue) -> {
                    if (listener != null) {
                        listener.onSelectionChanged(newValue);
                    }
                }
        );
    }


}
