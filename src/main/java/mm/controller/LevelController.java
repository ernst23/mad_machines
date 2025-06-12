package mm.controller;

import javafx.animation.AnimationTimer;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ListView;
import mm.model.Item;
import mm.model.ItemType;
import mm.model.Level;
import mm.model.LevelProgress;
import mm.service.CoordinateConverter;
import mm.service.LevelService;
import mm.service.NavigationService;
import org.jbox2d.common.Vec2;

import static mm.config.PhysicsConfig.PIXELS_PER_METER;

public class LevelController extends SimulationController {
    @FXML
    private Button simulateButton;
    @FXML
    private Button resetButton;
    @FXML
    private Button backButton;
    @FXML
    private ListView<ItemType> itemTypeList;

    private LevelService levelService;
    private NavigationService navigationService;
    private WinConditionChecker winConditionChecker;

    private String currentLevelName;
    private Level currentLevel;

    private static final long MAX_SIMULATION_TIME = 10_000; // 10 Sekunden
    private long simulationStartTime;
    private AnimationTimer timerAnimation;
    private static final long REST_DURATION = 1000; // 1 Sekunde Ruhezeit
    private Long restStartTime = null;

    @FXML
    private void initialize() {
        try {
            levelService = new LevelService();
            winConditionChecker = new WinConditionChecker();

            // Basis-Initialisierung durch die Oberklasse
            initializeSimulation();
            initializeControls();
            setupSimulationTimer();
        } catch (Exception e) {
            System.err.println("Fehler in initialize(): " + e.getMessage());
            e.printStackTrace();
        }
    }

    public void setCurrentLevelName(String levelName) {
        try {
            this.currentLevelName = levelName;
            Level level = levelService.loadLevel(levelName);
            this.currentLevel = level;
            initializeLevelItems();
        } catch (Exception e) {
            System.err.println("Fehler beim Laden des Levels: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void initializeLevelItems() {
        // Initialisiere die erlaubten Items in der ListView
        ObservableList<ItemType> itemChoices = FXCollections.observableArrayList();
        for (Item allowed : currentLevel.getAllowedItems()) {
            itemChoices.add(allowed.getType());
        }
        itemTypeList.setItems(itemChoices);

        // Erstelle die festen Level-Objekte
        createFixedItems();
    }

    
    private void setupSimulationTimer() {
        timerAnimation = new AnimationTimer() {
            @Override
            public void handle(long now) {
                if (!isSimulating) return;

                updateSimulationTime();
                checkTimeoutCondition();
                checkRestingState();
            }
        };
    }

    private void updateSimulationTime() {
        long elapsedTime = System.currentTimeMillis() - simulationStartTime;
        long remainingTime = Math.max(0, (MAX_SIMULATION_TIME - elapsedTime) / 1000);
        simulateButton.setText("Simulation (" + remainingTime + "s)");
    }

    private void checkTimeoutCondition() {
        long elapsedTime = System.currentTimeMillis() - simulationStartTime;
        if (elapsedTime >= MAX_SIMULATION_TIME) {
            stopSimulation();
            checkWinCondition(true);
        }
    }

    private void checkRestingState() {
        if (!isWorldAtRest()) {
            restStartTime = null;
            return;
        }

        if (restStartTime == null) {
            restStartTime = System.currentTimeMillis();
            return;
        }

        long restingDuration = System.currentTimeMillis() - restStartTime;
        if (restingDuration >= REST_DURATION) {
            stopSimulation();
            checkWinCondition(false);
        }
    }

    @Override
    protected void toggleSimulation() {
        isSimulating = !isSimulating;
        if (isSimulating) {
            simulationStartTime = System.currentTimeMillis();
            restStartTime = null;
            simulateButton.setText("Simulation (10s)");
            gameLoop.start();
            timerAnimation.start();
        } else {
            simulateButton.setText("Simulate");
            gameLoop.stop();
            timerAnimation.stop();
        }
    }

    @Override
    protected void stopSimulation() {
        super.stopSimulation();
        timerAnimation.stop();
        simulateButton.setText("Simulate");
    }

    private void initializeControls() {
        simulateButton.setOnAction(e -> toggleSimulation());
        resetButton.setOnAction(e -> resetSimulation());
        backButton.setOnAction(e -> navigationService.showMenu());

        simulationCanvas.setOnMouseClicked(this::handleCanvasClick);
    }

    private void handleCanvasClick(javafx.scene.input.MouseEvent e) {
        if (isSimulating) {
            return;
        }

        ItemType selectedType = itemTypeList.getSelectionModel().getSelectedItem();
        if (selectedType == null) {
            System.out.println("Kein Objekttyp ausgewählt.");
            return;
        }

        if (!canPlaceMoreOfType(selectedType)) {
            System.out.println("Maximale Anzahl für " + selectedType + " erreicht.");
            return;
        }

        float[] dimensions = getObjectDimensions(selectedType);
        float width = dimensions[0];
        float height = dimensions[1];

        if (isInNoPlaceZone(e.getX(), e.getY(), width, height)) {
            System.out.println("Objekt kann nicht in der NoPlaceZone platziert werden!");
            return;
        }

        String itemId = "dynamic_" + System.currentTimeMillis() + "_" + Math.random();
        createPhysicsObjectPlaced(e.getX(), e.getY(), selectedType, itemId);

        if (!canPlaceMoreOfType(selectedType)) {
            itemTypeList.getItems().remove(selectedType);
            itemTypeList.getSelectionModel().clearSelection();
        }
    }

    private boolean canPlaceMoreOfType(ItemType type) {
        int allowedToPlace = 0;
        int alreadyPlaced = 0;

        for (Item allowed : currentLevel.getAllowedItems()) {
            if (allowed.getType() == type) {
                allowedToPlace = allowed.getAmount();
                break;
            }
        }

        if (currentLevel.getPlacedItems() != null) {
            for (Item item : currentLevel.getPlacedItems()) {
                if (item.getItemType() == type) {
                    alreadyPlaced++;
                }
            }
        }

        return alreadyPlaced < allowedToPlace;
    }

    private void createPhysicsObjectPlaced(double screenX, double screenY, ItemType type, String itemId) {
        createPhysicsObject(screenX, screenY, type, itemId);

        Vec2 physicsPos = CoordinateConverter.screenToPhysicsCoordinates(screenX, screenY, simulationCanvas.getHeight());
        Item item = new Item(type, physicsPos.x, physicsPos.y, itemId);
        currentLevel.addPlacedItem(item);
    }


    private void initializeItemTypes() {
        if (currentLevelName == null) {
            throw new IllegalStateException("Levelname wurde nicht gesetzt");
        }

        Level level = levelService.loadLevel(currentLevelName);
        this.currentLevel = level;

        ObservableList<ItemType> itemChoices = FXCollections.observableArrayList();
        for (Item allowed : level.getAllowedItems()) {
            itemChoices.add(allowed.getType());
        }

        itemTypeList.setItems(itemChoices);
    }

    private void createFixedItems() {
        if (currentLevel == null) return;

        for (Item item : currentLevel.getFixedItems()) {
            createPhysicsObject(
                    item.getPositionX() * PIXELS_PER_METER,
                    simulationCanvas.getHeight() - (item.getPositionY() * PIXELS_PER_METER),
                    item.getItemType(),
                    item.getId()
            );
        }
    }

    @Override
    protected void resetSimulation() {
        super.resetSimulation();
        restStartTime = null;

        if (currentLevel.getPlacedItems() != null) {
            currentLevel.getPlacedItems().clear();
        }

        itemTypeList.getItems().clear();
        for (Item allowed : currentLevel.getAllowedItems()) {
            itemTypeList.getItems().add(allowed.getType());
        }

        createFixedItems();
    }

    private void checkWinCondition(boolean isTimeout) {
        WinConditionChecker.WinCheckResult result = winConditionChecker.checkWinStatus(world, currentLevel, isTimeout);

        Platform.runLater(() -> {
            Alert alert = new Alert(Alert.AlertType.INFORMATION);

            switch (result.getResult()) {
                case WIN:
                    handleWinCondition(alert);
                    break;
                case TIMEOUT:
                    handleTimeoutCondition(alert);
                    break;
                case FAILED:
                    handleFailedCondition(alert);
                    break;
            }
        });
    }

    private void handleWinCondition(Alert alert) {
        alert.setTitle("Level geschafft!");
        alert.setHeaderText("Glückwunsch!");
        alert.setContentText("Du hast das Level erfolgreich abgeschlossen!");
        LevelProgress.getInstance().unlockNextLevel(currentLevel.getLevelId());
        alert.setOnHidden(dialogEvent -> navigationService.showMenu());
        alert.showAndWait();
    }

    private void handleTimeoutCondition(Alert alert) {
        alert.setTitle("Zeit abgelaufen");
        alert.setHeaderText("Leider nicht geschafft");
        alert.setContentText("Die Zeit ist abgelaufen. Versuche es noch einmal!");
        alert.showAndWait();
        resetSimulation();
    }

    private void handleFailedCondition(Alert alert) {
        alert.setTitle("Nicht geschafft");
        alert.setHeaderText("Leider nicht gewonnen");
        alert.setContentText("Versuch es noch einmal!");
        alert.showAndWait();
        resetSimulation();
    }

    public void setNavigationService(NavigationService navigationService) {
        this.navigationService = navigationService;
    }
}