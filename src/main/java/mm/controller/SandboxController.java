package mm.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ListView;
import mm.model.ItemType;
import mm.service.NavigationService;

public class SandboxController extends SimulationController {

    @FXML
    private Button simulateButton;
    @FXML
    private Button resetButton;
    @FXML
    private Button backButton;
    @FXML
    private ListView<ItemType> itemTypeList;

    private NavigationService navigationService;

    @FXML
    private void initialize() {
        try {
            // Basis-Initialisierung durch die Oberklasse
            initializeSimulation();
            initializeControls();
            initializeItemTypes();
        } catch (Exception e) {
            System.err.println("Fehler in initialize(): " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void initializeControls() {
        simulateButton.setOnAction(e -> toggleSimulation());
        resetButton.setOnAction(e -> resetSimulation());
        backButton.setOnAction(e -> navigationService.showMenu());

        simulationCanvas.setOnMouseClicked(this::handleCanvasClick);
    }

    private void initializeItemTypes() {
        itemTypeList.getItems().addAll(ItemType.values());
        itemTypeList.getSelectionModel().selectFirst();
    }

    @Override
    protected void toggleSimulation() {
        super.toggleSimulation();
        simulateButton.setText(isSimulating ? "Pause" : "Simulate");
    }

    @Override
    protected void resetSimulation() {
        super.resetSimulation();
        simulateButton.setText("Simulate");
        itemTypeList.getItems().clear();
        initializeItemTypes();
    }

    @Override
    protected void handleCanvasClick(javafx.scene.input.MouseEvent e) {
        if (!isSimulating) {
            ItemType selectedType = itemTypeList.getSelectionModel().getSelectedItem();
            if (selectedType != null) {
                String itemId = "sandbox_" + System.currentTimeMillis() + "_" + Math.random();
                createPhysicsObject(e.getX(), e.getY(), selectedType, itemId);
            }
        }
    }

    public void setNavigationService(NavigationService navigationService) {
        this.navigationService = navigationService;
    }
}