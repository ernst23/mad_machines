package mm.controller;

import javafx.animation.AnimationTimer;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.input.DragEvent;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.TransferMode;
import mm.config.GameConfig;
import mm.config.PhysicsConfig;
import mm.model.Action;
import mm.model.Item;
import mm.model.ItemType;
import mm.model.Level;
import mm.model.physics.PhysicsFactory;
import mm.service.CoordinateConverter;
import mm.service.LevelService;
import mm.service.NavigationService;
import mm.view.renderer.TransparentOverlay;
import org.jbox2d.common.Vec2;
import org.jbox2d.dynamics.Body;
import org.jbox2d.dynamics.BodyType;

import java.util.ArrayList;
import java.util.List;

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
    @FXML
    private Button undoButton;
    @FXML
    private Button redoButton;


    private LevelService levelService;
    private NavigationService navigationService;
    private WinConditionChecker winConditionChecker;
    private UndoRedoController undoRedoController;

    private String currentLevelName;
    private Level currentLevel;

    private static final long MAX_SIMULATION_TIME = GameConfig.MAX_SIMULATION_TIME;
    private static final long REST_DURATION = GameConfig.REST_DURATION;
    private static final double TARGET_FPS = GameConfig.TARGET_FPS;
    private static final double TARGET_TIME_PER_FRAME = GameConfig.TARGET_TIME_PER_FRAME;
    private long simulationStartTime;
    private AnimationTimer timerAnimation;
    private Long restStartTime = null;
    private List<Action> actions = new ArrayList<>();

    @FXML
    private void handleDragOver(DragEvent event) {
        event.acceptTransferModes(TransferMode.MOVE);
        event.consume();
    }
    @FXML
    private void handleDragDropped(DragEvent event) {
        if (!isSimulating) {
            Node source = (Node) event.getGestureSource();
            if (source instanceof TransparentOverlay) {
                TransparentOverlay overlay = (TransparentOverlay) source;
                Body body = overlay.getBody();

                // Erstelle Item mit alter Position für itemBefore
                Vec2 oldPos = body.getPosition();
                ItemType type = PhysicsFactory.getItemType(body);
                Item itemBefore = new Item(type, oldPos.x, oldPos.y, body.getAngle(), body.getUserData().toString());
                float width = getItemDimensions(type)[0];
                float height = getItemDimensions(type)[1];

                if (!isInNoPlaceZone(event.getSceneX(), event.getSceneY(), width, height)) {
                    // Setze neue Position
                    float worldX = (float) (event.getSceneX() / PhysicsConfig.PIXELS_PER_METER);
                    float worldY = (float) ((simulationCanvas.getHeight() - event.getSceneY()) /
                            PhysicsConfig.PIXELS_PER_METER);

                    body.setTransform(new Vec2(worldX, worldY), body.getAngle());
                    body.setLinearVelocity(new Vec2(0, 0));
                    body.setAngularVelocity(0);

                    // Erstelle Item mit neuer Position
                    Item itemAfter = new Item(type, worldX, worldY, body.getAngle(), body.getUserData().toString());

                    // Füge Action hinzu
                    Action action = new Action(itemAfter, itemBefore, "move");
                    undoRedoController.addAction(action);

                    event.setDropCompleted(true);
                    renderWorld(); // Aktualisiere die Anzeige sofort
                }

            }
            event.consume();
        }
    }

    @FXML
    private void initialize() {
        try {
            levelService = new LevelService();
            winConditionChecker = new WinConditionChecker();
            undoRedoController = new UndoRedoController();
            undoRedoController.setLevelController(this);
            actions.add(new Action(null, "init"));
            undoRedoController.setActions(actions);
            // Basis-Initialisierung durch die Oberklasse
            initializeSimulation();
            initializeControls();
            setupSimulationTimer();
        } catch (Exception e) {
            System.err.println("Fehler in initialize(): " + e.getMessage());
            e.printStackTrace();
        }
    }

    public void loadLevel(String levelName) {
        try {
            this.currentLevelName = levelName;
            Level level = levelService.loadLevel(levelName);
            this.currentLevel = level;
            initializeAllowedItemsList();
            createLevelItems();
        } catch (Exception e) {
            System.err.println("Fehler beim Laden des Levels: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void initializeAllowedItemsList() {
        // Initialisiere die erlaubten Items in der ListView
        ObservableList<ItemType> itemChoices = FXCollections.observableArrayList();
        for (Item allowed : currentLevel.getAllowedItems()) {
            itemChoices.add(allowed.getType());
        }

        itemTypeList.setItems(itemChoices);

        //Damit wird den verbleibenden Amount dynamisch anzeigen lassen können
        itemTypeList.setCellFactory(listView -> new ListCell<ItemType>() {
            //Wird für jedes ItemType aufgerufen
            @Override
            protected void updateItem(ItemType itemType, boolean empty) {
                super.updateItem(itemType, empty);

                if (empty || itemType == null) {
                    setText(null);
                } else {
                    // Verwende die gleiche Logik wie in canPlaceMoreOfType
                    int allowedToPlace = 0; //Wie viele Items können platziert werden?
                    int alreadyPlaced = 0; //Wie viele Items sind bereits platziert?

                    // Hole den ursprünglichen amount
                    for (Item allowed : currentLevel.getAllowedItems()) {
                        if (allowed.getType() == itemType) {
                            allowedToPlace = allowed.getAmount();
                            break;
                        }
                    }

                    // Zähle bereits platzierte Items
                    if (currentLevel.getItems() != null) {
                        for (Item item : currentLevel.getItems()) {
                            if (item.getType() == itemType) {
                                alreadyPlaced++;
                            }
                        }
                    }

                    // Zeige verbleibende Anzahl an
                    int remaining = allowedToPlace - alreadyPlaced;
                    setText(itemType.name() + " (" + remaining + ")");
                }
            }
        });

    }



    private void createLevelItems() {
        if (currentLevel == null) return;

        for (Item item : currentLevel.getItems()) {
            createPhysicsItem(
                    item.getX() * PIXELS_PER_METER,
                    simulationCanvas.getHeight() - (item.getY() * PIXELS_PER_METER),
                    item.getAngle(),
                    item.getType(),
                    item.getId(),
                    false // LeveItems sind nicht modifizierbar
            );
        }
    }

    @Override
    protected void resetSimulation() {
        super.resetSimulation();
        restStartTime = null;

        currentLevel.getItems().clear();
        itemTypeList.getItems().clear();

        for (Item allowed : currentLevel.getAllowedItems()) {
            itemTypeList.getItems().add(allowed.getType());
        }

        loadLevel(currentLevelName);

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
        redoButton.setOnAction(e -> undoRedoController.redo());
        undoButton.setOnAction(e -> undoRedoController.undo());

        simulationCanvas.setOnMouseClicked(this::handleCanvasClick);
    }

    @Override
    public void handleCanvasClick(javafx.scene.input.MouseEvent e) {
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

        float[] dimensions = getItemDimensions(selectedType);
        float width = dimensions[0];
        float height = dimensions[1];
        double angle = 0;

        if (isInNoPlaceZone(e.getX(), e.getY(), width, height)) {
            System.out.println("Objekt kann nicht in der NoPlaceZone platziert werden!");
            return;
        }

        String itemId = "dynamic_" + System.currentTimeMillis() + "_" + Math.random();
        createUserPlacedItem(e.getX(), e.getY(), angle, selectedType, itemId);

        // Damit die Liste aktualisiert wird
        itemTypeList.refresh();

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

        if (currentLevel.getItems() != null) {
            for (Item item : currentLevel.getItems()) {
                if (item.getType() == type) {
                    alreadyPlaced++;
                }
            }
        }

        return alreadyPlaced < allowedToPlace;
    }

    private void createUserPlacedItem(double screenX, double screenY, double angle, ItemType type, String itemId) {
        createPhysicsItem(screenX, screenY, angle, type, itemId, true);

        Vec2 physicsPos = CoordinateConverter.screenToPhysicsCoordinates(screenX, screenY, simulationCanvas.getHeight());
        Item item = new Item(type, physicsPos.x, physicsPos.y, angle, itemId);
        currentLevel.addItem(item);
        Action action = new Action(item, "place");
        undoRedoController.addAction(action);
    }

    private void checkWinCondition(boolean isTimeout) {
        winConditionChecker.checkAndHandleWinCondition(world, currentLevel, isTimeout);
        resetSimulation();  // Nach dem Alert zurücksetzen
    }

    public void setNavigationService(NavigationService navigationService) {
        this.navigationService = navigationService;
        if (winConditionChecker != null) {
            winConditionChecker.setNavigationService(navigationService);
        }

    }

    @Override
    public void handleRightClick(MouseEvent event, double absolutX, double absolutY) {

        Vec2 worldPoint = CoordinateConverter.screenToPhysicsCoordinates(
                absolutX,
                absolutY,
                simulationCanvas.getHeight()
        );

        // Finden Sie den Body an dieser Position
        Body selectedBody = findBodyAtPoint(worldPoint);

        Vec2 oldPos = selectedBody.getPosition();
        ItemType type = PhysicsFactory.getItemType(selectedBody);
        Item itemBefore = new Item(type, oldPos.x, oldPos.y, selectedBody.getAngle(), selectedBody.getUserData().toString());

        if (!PhysicsFactory.isMutable(selectedBody)) {
            return; // Nur veränderbare Bodies können verschoben werden
        }

        selectedBody.setTransform(oldPos, selectedBody.getAngle() + (float)Math.toRadians(22.5));
        selectedBody.setLinearVelocity(new Vec2(0, 0));
        selectedBody.setAngularVelocity(0);

        // Erstelle Item mit neuer Position
        Item itemAfter = new Item(type, oldPos.x, oldPos.y, selectedBody.getAngle(), selectedBody.getUserData().toString());

        // Füge Action hinzu
        Action action = new Action(itemAfter, itemBefore, "move");
        undoRedoController.addAction(action);

        renderWorld(); // Aktualisiere die Anzeige sofort
        System.out.println("Right click in LevelController");
    }

    @Override
    public void handlePrimaryClick(MouseEvent event, double screenX, double screenY){

        Vec2 worldPoint = CoordinateConverter.screenToPhysicsCoordinates(
                screenX,
                screenY,
                simulationCanvas.getHeight()
        );

        // Finden Sie den Body an dieser Position
        Body selectedBody = findBodyAtPoint(worldPoint);
        ItemType type = PhysicsFactory.getItemType(selectedBody);
        if (type == ItemType.WIN_ZONE) {
            if (!isSimulating) {
                ItemType selectedType = itemTypeList.getSelectionModel().getSelectedItem();
                if (selectedType != null) {
                    double angle = 0; // baseline: place without rotation
                    String itemId = "sandbox_" + System.currentTimeMillis() + "_" + Math.random();
                    createPhysicsItem(screenX, screenY, angle, selectedType, itemId, true);
                    Vec2 physicsPos = CoordinateConverter.screenToPhysicsCoordinates(screenX, screenY, simulationCanvas.getHeight());
                    Item item = new Item(selectedType, physicsPos.x, physicsPos.y, angle, itemId);
                    Action action = new Action(item, "place");
                    undoRedoController.addAction(action);
                }
            }
        }
    }

}