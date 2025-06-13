package mm.controller;

import javafx.fxml.FXML;
import javafx.scene.control.*;
import mm.model.Item;
import mm.model.ItemType;
import mm.model.Level;
import mm.service.LevelService;
import mm.service.NavigationService;

import java.util.List;
import java.util.Optional;

import static mm.config.PhysicsConfig.PIXELS_PER_METER;

public class SandboxController extends SimulationController {

    @FXML
    private Button simulateButton;
    @FXML
    private Button resetButton;
    @FXML
    private Button backButton;
    @FXML
    private Button saveButton;
    @FXML
    private Button loadButton;
    @FXML
    private ListView<ItemType> itemTypeList;

    private NavigationService navigationService;
    private LevelService levelService;
    private static final String LEVEL_FOLDER = "src/main/resources/level";

    @FXML
    private void initialize() {
        try {
            // Basis-Initialisierung durch die Oberklasse
            initializeSimulation();
            initializeControls();
            initializeItemTypes();
            levelService = new LevelService();
        } catch (Exception e) {
            System.err.println("Fehler in initialize(): " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void initializeControls() {
        simulateButton.setOnAction(e -> toggleSimulation());
        resetButton.setOnAction(e -> resetSimulation());
        backButton.setOnAction(e -> navigationService.showMenu());
        saveButton.setOnAction(e -> saveLevelDialog());
        loadButton.setOnAction(e -> showLevelLoadDialog());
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
                double angle = 0; // baseline: place without rotation
                String itemId = "sandbox_" + System.currentTimeMillis() + "_" + Math.random();
                createPhysicsItem(e.getX(), e.getY(), angle, selectedType, itemId, true);
            }
        }
    }

    private void saveLevelDialog() {
        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle("Level speichern");
        dialog.setHeaderText("Geben Sie einen Namen für das Level ein");
        dialog.setContentText("Level-Name:");

        Optional<String> result = dialog.showAndWait();
        result.ifPresent(name -> {
            try {

                levelService.saveLevel(name, world);
            } catch (Exception e) {
                System.err.println("Fehler beim Speichern: " + e.getMessage());
            }
        });
    }


    private void showLevelLoadDialog() {
        levelService = new LevelService(); // Neue Instanz für frische Liste
        List<String> levelNames = levelService.getAvailableLevels();
        if (levelNames.isEmpty()) {
            System.out.println("Keine Level verfügbar");
            return;
        }

        // Dialog erstellen
        Dialog<String> dialog = new Dialog<>();
        dialog.setTitle("Level laden");
        dialog.setHeaderText("Wählen Sie ein Level aus");

        // Buttons konfigurieren
        ButtonType loadButtonType = new ButtonType("Laden", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelButtonType = new ButtonType("Abbrechen", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().addAll(loadButtonType, cancelButtonType);

        // ListView erstellen und konfigurieren
        ListView<String> listView = new ListView<>();
        listView.getItems().addAll(levelNames);
        listView.setPrefWidth(200);
        listView.setPrefHeight(300);

        // ListView dem Dialog hinzufügen
        dialog.getDialogPane().setContent(listView);

        // Ergebnis-Konverter setzen
        dialog.setResultConverter(dialogButton -> {
            if (dialogButton == loadButtonType) {
                return listView.getSelectionModel().getSelectedItem();
            }
            return null;
        });

        // Dialog anzeigen und Ergebnis verarbeiten
        Optional<String> result = dialog.showAndWait();
        result.ifPresent(levelName -> {
            try {
                resetSimulation();
                Level level = levelService.loadLevel(levelName);
                for (Item item : level.getItems()) {
                    createPhysicsItem(
                            item.getX() * PIXELS_PER_METER,
                            simulationCanvas.getHeight() - (item.getY() * PIXELS_PER_METER),
                            item.getAngle(),
                            item.getType(),
                            item.getId(),
                            true
                    );
                }
            } catch (Exception e) {
                System.err.println("Fehler beim Laden des Levels: " + e.getMessage());
            }
        });
    }

    public void setNavigationService(NavigationService navigationService) {
        this.navigationService = navigationService;
    }
}