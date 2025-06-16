package mm.controller;

import javafx.animation.AnimationTimer;
import javafx.animation.PauseTransition;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.ToggleButton;
import javafx.scene.input.DragEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.TransferMode;
import javafx.util.Duration;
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
    @FXML
    private ToggleButton deletionModeToggle;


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
            undoRedoController.setPointer(actions.size());
            updateUndoRedoButtons();
            initializeSimulation();
            initializeControls();
            setupSimulationTimer();

            deletionModeToggle.selectedProperty().addListener((obs, oldVal, newVal) -> {
                if (newVal) {
                    // aktiviert: rot
                    deletionModeToggle.setStyle(
                            "-fx-background-color: #ff6b6b; " +
                                    "-fx-text-fill: white;"
                    );
                } else {
                    // deaktiviert: weiß
                    deletionModeToggle.setStyle(
                            "-fx-background-color: white; " +
                                    "-fx-text-fill: black;"
                    );
                }
            });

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

        // 1) Level-Items und ListView neu laden
        currentLevel.getItems().clear();
        itemTypeList.getItems().clear();
        for (Item allowed : currentLevel.getAllowedItems()) {
            itemTypeList.getItems().add(allowed.getType());
        }
        loadLevel(currentLevelName);

        // 2) Undo/Redo-Historie komplett zurücksetzen
        actions.clear();
        actions.add(new Action(null, "init"));
        undoRedoController.setActions(actions);
        undoRedoController.setPointer(actions.size());

        // 3) Button-States und Löschmodus zurücksetzen
        updateUndoRedoButtons();
        deletionModeToggle.setSelected(false);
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

            undoButton.setDisable(true);
            redoButton.setDisable(true);
            deletionModeToggle.setDisable(true);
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

        undoButton.setOnAction(e -> {
            undoRedoController.undo();
            flashButton(undoButton);
            updateUndoRedoButtons();
        });
        redoButton.setOnAction(e -> {
            undoRedoController.redo();
            flashButton(redoButton);
            updateUndoRedoButtons();
        });

        simulationCanvas.setOnMouseClicked(this::handleCanvasClick);
    }

    @Override
    public void handleCanvasClick(MouseEvent e) {
        if (isSimulating) {
            return;
        }

        // Rechtsklick → Rotation
        if (e.getButton() == MouseButton.SECONDARY) {
            handleRightClick(e, e.getX(), e.getY());
            return;
        }

        // Linksklick + Löschmodus:
        if (e.getButton() == MouseButton.PRIMARY && deletionModeToggle.isSelected()) {
            handleDeletion(e.getX(), e.getY());
            // nach Löschung den Toggle zurücksetzen
            deletionModeToggle.setSelected(false);
            // style wird automatisch durch Deinen bestehenden listener aktualisiert
            updateUndoRedoButtons();
            return;
        }

        // Linksklick ohne Löschmodus → Platzieren
        if (e.getButton() == MouseButton.PRIMARY) {
            ItemType selectedType = itemTypeList.getSelectionModel().getSelectedItem();
            if (selectedType == null) {
                System.out.println("Kein Objekttyp ausgewählt.");
                return;
            }
            if (!canPlaceMoreOfType(selectedType)) {
                System.out.println("Maximale Anzahl für " + selectedType + " erreicht.");
                return;
            }

            float[] dims = getItemDimensions(selectedType);
            if (isInNoPlaceZone(e.getX(), e.getY(), dims[0], dims[1])) {
                System.out.println("Objekt kann nicht in der NoPlaceZone platziert werden!");
                return;
            }

            String itemId = "dynamic_" + System.currentTimeMillis() + "_" + Math.random();
            createUserPlacedItem(e.getX(), e.getY(), 0, selectedType, itemId);
            itemTypeList.refresh();

            if (!canPlaceMoreOfType(selectedType)) {
                itemTypeList.getItems().remove(selectedType);
                itemTypeList.getSelectionModel().clearSelection();
            }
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
        updateUndoRedoButtons();
    }

    private void handleDeletion(double screenX, double screenY) {
        Vec2 worldPoint = CoordinateConverter.screenToPhysicsCoordinates(
                screenX, screenY, simulationCanvas.getHeight()
        );
        Body b = findBodyAtPoint(worldPoint);
        if (b == null || !PhysicsFactory.isMutable(b)) return;

        // Bereite Undo-Action vor
        Vec2 pos = b.getPosition();
        ItemType type = PhysicsFactory.getItemType(b);
        Item deleted = new Item(type, pos.x, pos.y, b.getAngle(), b.getUserData().toString());
        undoRedoController.addAction(new Action(deleted, "remove"));
        updateUndoRedoButtons();

        // Entferne zentral über removePhysicsItem
        removePhysicsItem(pos.x, pos.y);
        itemTypeList.refresh();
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
    public void handleRightClick(MouseEvent event, double screenX, double screenY) {
        // 1) Bildschirm- → Physik-Koordinaten
        Vec2 worldPoint = CoordinateConverter.screenToPhysicsCoordinates(
                screenX,
                screenY,
                simulationCanvas.getHeight()
        );

        // 2) Body suchen
        Body selectedBody = findBodyAtPoint(worldPoint);
        if (selectedBody == null) {
            // kein Objekt unter dem Cursor → nichts tun
            return;
        }

        // 3) Nur veränderbare Bodies rotieren
        if (!PhysicsFactory.isMutable(selectedBody)) {
            return;
        }

        // 4) Vorherigen Zustand speichern
        Vec2 oldPos = selectedBody.getPosition();
        float oldAngle = selectedBody.getAngle();
        ItemType type = PhysicsFactory.getItemType(selectedBody);
        Item itemBefore = new Item(
                type,
                oldPos.x, oldPos.y,
                oldAngle,
                selectedBody.getUserData().toString()
        );

        // 5) Rotation um 22.5° (in Bogenmaß)
        float newAngle = (float) (oldAngle + Math.toRadians(22.5));
        selectedBody.setTransform(oldPos, newAngle);
        selectedBody.setLinearVelocity(new Vec2(0, 0));
        selectedBody.setAngularVelocity(0);

        // 6) Nachherigen Zustand speichern und Action anlegen
        Item itemAfter = new Item(type, oldPos.x, oldPos.y, newAngle, selectedBody.getUserData().toString());
        Action action = new Action(itemAfter, itemBefore, "move");
        undoRedoController.addAction(action);
        updateUndoRedoButtons();

        // 7) Welt neu zeichnen
        renderWorld();

        System.out.println("Right click rotated an item.");
    }


    @Override
    public void handlePrimaryClick(MouseEvent event, double screenX, double screenY) {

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

    /**
     * Lässt den Button kurz gedrückt aussehen.
     */
    private void flashButton(Button button) {
        // 1) aktuellen Style zwischenspeichern
        String originalStyle = button.getStyle();
        // 2) neuen Style setzen (hellgrauer Hintergrund)
        button.setStyle(originalStyle + "; -fx-background-color: lightgray;");
        // 3) nach 200 ms den Original-Style wiederherstellen
        PauseTransition pt = new PauseTransition(Duration.millis(200));
        pt.setOnFinished(evt -> button.setStyle(originalStyle));
        pt.play();
    }

    /**
     * Aktiviert oder deaktiviert undo/redo-Buttons je nach Möglichkeit.
     */
    private void updateUndoRedoButtons() {
        undoButton.setDisable(!undoRedoController.canUndo());
        redoButton.setDisable(!undoRedoController.canRedo());
    }

}