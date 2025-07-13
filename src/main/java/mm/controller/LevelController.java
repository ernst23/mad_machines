package mm.controller;

import javafx.animation.AnimationTimer;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.*;
import javafx.scene.layout.Pane;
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
import mm.service.TextureService;
import mm.view.renderer.TransparentOverlay;
import org.jbox2d.common.Vec2;
import org.jbox2d.dynamics.Body;

import java.util.ArrayList;
import java.util.List;

import static mm.config.PhysicsConfig.PIXELS_PER_METER;

/**
 * The LevelController class extends the SimulationController and provides
 * functionalities related to managing, loading, and interacting with game levels.
 * This class handles the initialization and dynamic modifications of the levels,
 * including item placement and simulation controls.
 */
public class LevelController extends SimulationController {
    @FXML
    private ListView<ItemType> itemTypeList;
    @FXML
    private Pane dragLayer;


    private LevelService levelService;
    private NavigationService navigationService;
    private WinConditionChecker winConditionChecker;
    private DragAndDropController dragAndDropController;

    private String currentLevelName;
    private Level currentLevel;

    private static final long MAX_SIMULATION_TIME = GameConfig.MAX_SIMULATION_TIME;
    private static final long REST_DURATION = GameConfig.REST_DURATION;
    private long simulationStartTime;
    private AnimationTimer timerAnimation;
    private Long restStartTime = null;
    private List<Item> savedMutableItems = null;


    /**
     * Determines whether an undo action can be performed.
     *
     * @return true if an undo action is possible; false otherwise.
     */
    @Override
    protected boolean canUndo() {
        return undoRedoController.canUndo();
    }

    /**
     * Determines whether a redo action can be performed.
     *
     * @return true if a redo action is possible; false otherwise.
     */
    @Override
    protected boolean canRedo() {
        return undoRedoController.canRedo();
    }

    /**
     * Performs an undo operation by delegating the action to the underlying
     * undoRedoController. This method is called to reverse the last action
     * performed in the system, restoring the previous state if an undoable
     * action exists.
     */
    @Override
    protected void undo() {
        undoRedoController.undo();
    }

    /**
     * Performs a redo operation by delegating the action to the underlying
     * undoRedoController. This method re-applies the most recently undone action,
     * if such an action exists, effectively restoring the system to a more recent
     * state by incrementing the internal undo/redo pointer.
     */
    @Override
    protected void redo() {
        undoRedoController.redo();
    }

    /**
     * Handles the back navigation action in the LevelController. This method is
     * invoked when the user or system requests to return to the previous menu. It
     * utilizes the navigationService to transition back to the main menu screen.
     */
    @Override
    protected void onBack() {
        navigationService.showMenu();
    }

    /**
     * Handles the drag over event within the application, enabling the drag-and-drop
     * functionality. This method accepts the drag operation and consumes the event
     * to prevent further propagation.
     *
     * @param event the DragEvent object containing details about the drag gesture
     *              currently occurring within the associated UI component.
     */
    @FXML
    private void handleDragOver(DragEvent event) {
        event.acceptTransferModes(TransferMode.MOVE);
        event.consume();
    }

    /**
     * Handles the drag-and-drop operation upon completion of a drag gesture. This method
     * processes the drop event, updates the position of the dragged object in the simulation
     * if it is valid, and records the state changes for undo/redo functionality. The method
     * ensures the object is not placed within restricted zones and updates the display.
     *
     * @param event the DragEvent object representing the drop action, containing details
     *              about the source of the drag gesture and the target drop location.
     */
    @FXML
    private void handleDragDropped(DragEvent event) {
        if (!isSimulating) {
            Node source = (Node) event.getGestureSource();
            if (source instanceof TransparentOverlay) {
                TransparentOverlay overlay = (TransparentOverlay) source;
                Body body = overlay.getBody();

                // Prüfe ob Zielposition frei ist
                float worldX = (float) (event.getX() / PhysicsConfig.PIXELS_PER_METER);
                float worldY = (float) ((simulationCanvas.getHeight() - event.getY()) /
                        PhysicsConfig.PIXELS_PER_METER);

                ItemType type = PhysicsFactory.getItemType(body);
                if (!PhysicsFactory.isSpaceFree(worldX, worldY, type, body)) {
                    System.out.println("Hier ist kein Platz für dieses Objekt.");
                    return;
                }

                // Dimensionen prüfen
                List<Float> dims = PhysicsConfig.getItemSize(type);
                float width = dims.get(0);
                float height = dims.get(1);

                // Erstelle Item mit alter Position für itemBefore
                Vec2 oldPos = body.getPosition();
                String itemId = ((PhysicsFactory.ItemInfo) body.getUserData()).getId();
                Item itemBefore = new Item(type, oldPos.x, oldPos.y, body.getAngle(), itemId);

                if (!isInNoPlaceZone(event.getX(), event.getY(), width, height)) {
                    // Setze neue Position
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
                } else {
                    // Handling für neue Items aus dem Invebtar

                    Dragboard db = event.getDragboard();
                    boolean success = false;

                    if (db.hasString()) {
                        try {
                            type = ItemType.valueOf(db.getString());

                            // Prüfen ob noch Items dieses Typs verfügbar sind
                            for (Item allowed : currentLevel.getAllowedItems()) {
                                if (allowed.getType() == type && allowed.getAmount() > 0) {
                                    // Position für das neue Item
                                    double x = event.getX();
                                    double y = event.getY();
                                    worldX = (float) (event.getX() / PhysicsConfig.PIXELS_PER_METER);
                                    worldY = (float) ((simulationCanvas.getHeight() - event.getY()) / PhysicsConfig.PIXELS_PER_METER);
                                    String id = "sandbox_" + System.currentTimeMillis() + "_" + Math.random();

                                    if (!isInNoPlaceZone(x, y, width, height)) {
                                        itemId = "dynamic_" + System.currentTimeMillis() + "_" + Math.random();
                                        createUserPlacedItem(x, y, 0, type, itemId);
                                        Item placed = new Item(type, worldX, worldY, 0, id);
                                        undoRedoController.addAction(new Action(placed, "place"));
                                        success = true;
                                    }
                                    break;
                                }
                            }
                        } catch (IllegalArgumentException e) {
                            System.err.println("Ungültiger ItemType: " + db.getString());
                        }

                    }
                    updateEditorButtons();

                    event.consume();
                }
            }
        }
    }


    /**
     * Initializes the controller and sets up necessary components and services for the application.
     * This method is automatically invoked when the view is loaded.
     * Various essential components such as the LevelService, WinConditionChecker,
     * UndoRedoController, and others are instantiated and configured within this method.
     * Additionally, the method initializes the simulation, editor controls,
     * and the simulation timer to prepare the application for use.
     * <p>
     * Exceptions that occur during initialization are caught and logged to the console.
     */
    @FXML
    private void initialize() {
        try {
            levelService = new LevelService();
            winConditionChecker = new WinConditionChecker();
            undoRedoController = new UndoRedoController();
            undoRedoController.setController(this);  // Setze this als Controller
            actions.add(new Action(null, "init"));
            dragAndDropController = new DragAndDropController();

            initializeSimulation();
            initializeEditorControls();
            setupSimulationTimer();
            simulationCanvas.setOnDragOver(this::handleDragOver);
            simulationCanvas.setOnDragDropped(this::handleDragDropped);

        } catch (Exception e) {
            System.err.println("Fehler in initialize(): " + e.getMessage());
            e.printStackTrace();
        }
    }


    /**
     * Loads a specified level into the controller by its name.
     * This method performs the following actions:
     * 1. Sets the current level name to the provided name.
     * 2. Retrieves and loads the level data using the level service.
     * 3. Initializes the list of allowed items for the level.
     * 4. Creates the pre-configured level items within the simulation environment.
     * <p>
     * If an exception occurs during the process, it logs an error message to the console along with the exception stack trace.
     *
     * @param levelName the name of the level to be loaded, which corresponds to a predefined level file.
     */
    public void loadLevel(String levelName) {
        try {
            this.currentLevelName = levelName;
            Level level = levelService.loadLevel(levelName);
            this.currentLevel = level;
            setCurrentLevel(level);
            initializeAllowedItemsList();
            createLevelItems();
        } catch (Exception e) {
            System.err.println("Fehler beim Laden des Levels: " + e.getMessage());
            e.printStackTrace();
        }
    }


    /**
     * Initializes the allowed items list for the current level by populating an ObservableList
     * with the item types allowed in the level. The method sets up the associated ListView
     * with item-specific visuals and additional information (e.g., amount) displayed next to
     * each item.
     * <p>
     * Key actions performed:
     * 1. Collects all allowed item types from the current level.
     * 2. Populates an ObservableList with the collected item types.
     * 3. Sets the ObservableList as the data source for the ListView.
     * 4. Configures a custom ListCell factory for the ListView to:
     * - Display an image associated with the item type (if available).
     * - Show the amount of each item next to its visual representation.
     * - Handle cases where no image is available by displaying the item type name and its amount.
     * <p>
     * This method assumes that each item allowed in the level has a valid item type, and optionally
     * an image representation retrievable via a texture service.
     */
    private void initializeAllowedItemsList() {
        ObservableList<ItemType> itemChoices = FXCollections.observableArrayList();
        for (Item allowed : currentLevel.getAllowedItems()) {
            itemChoices.add(allowed.getType());
        }

        itemTypeList.setItems(itemChoices);

        itemTypeList.setCellFactory(listView -> {
            ListCell<ItemType> cell = new ListCell<ItemType>() {

                @Override
                protected void updateItem(ItemType itemType, boolean empty) {
                    super.updateItem(itemType, empty);

                    if (empty || itemType == null) {
                        setGraphic(null);
                        setText(null);
                    } else {
                        Image image = TextureService.getImageOrNull(itemType);
                        if (image != null) {
                            ImageView imageView = new ImageView(image);
                            imageView.setFitWidth(50);
                            imageView.setFitHeight(50);
                            imageView.setPreserveRatio(true);
                            setGraphic(imageView);

                            // Zeige Amount neben dem Bild an
                            for (Item allowedItem : currentLevel.getAllowedItems()) {
                                if (allowedItem.getType() == itemType) {
                                    setText(" " + allowedItem.getAmount());
                                    break;
                                }
                            }
                        } else {
                            setGraphic(null);
                            for (Item allowedItem : currentLevel.getAllowedItems()) {
                                if (allowedItem.getType() == itemType) {
                                    setText(itemType.name() + " " + allowedItem.getAmount());
                                    break;
                                }
                            }
                        }
                    }
                }
            };
            dragAndDropController.setupDragDetection(cell);
            return cell;
        });
    }


    /**
     * Updates the allowed amount of a specific item type and manages the UI components
     * accordingly by adding or removing the item type from the list and refreshing the display.
     *
     * @param type      the item type whose allowed amount is to be updated
     * @param newAmount the new allowed amount to be set for the specified item type
     */
    public void updateAllowedItemAmount(ItemType type, int newAmount) {
        for (Item item : currentLevel.getAllowedItems()) {
            if (item.getType() == type) {
                // Setze direkt den neuen Amount aus der Action
                item.setAmount(newAmount);

                // Aktualisiere die ListView basierend auf dem neuen Amount
                if (newAmount == 0) {
                    itemTypeList.getItems().remove(type);
                } else if (!itemTypeList.getItems().contains(type)) {
                    itemTypeList.getItems().add(type);
                    itemTypeList.getSelectionModel().select(type);
                }
                break;
            }
        }
        // Aktualisiere die Anzeige
        itemTypeList.refresh();
        if (!itemTypeList.getItems().isEmpty() && itemTypeList.getSelectionModel().getSelectedItem() == null) {
            itemTypeList.getSelectionModel().selectFirst();
        }
    }


    /**
     * Creates the predefined items for the current level and places them within the simulation environment.
     * This method retrieves all items defined in the current level's configuration and instantiates them
     * with their specified properties such as position, angle, type, and ID.
     * <p>
     * If no current level is loaded, the method exits without performing any action.
     * <p>
     * The item placement follows these rules:
     * - The X-coordinate is determined by multiplying the item's X position by a constant pixel-to-meter ratio.
     * - The Y-coordinate is calculated by converting the item's Y position into screen coordinates
     * based on the canvas height and the pixel-to-meter ratio.
     * - Items are marked as non-modifiable within the simulation, ensuring they cannot be altered by the user.
     * <p>
     * This method interacts with the physics simulation by leveraging the createPhysicsItem method to
     * add the items into the environment. Each item is initialized with its specific properties, including
     * type and unique identifier.
     */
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

    /**
     * Resets the simulation to its initial state, preparing it for a fresh start.
     * This method overrides the parent class implementation to perform additional level-specific reset tasks.
     * <p>
     * Specifically, it resets:
     * 1. The rest start time to null.
     * 2. The internal item collections for the current level and the displayed list of item types.
     * <p>
     * The method clears the current level's item list and repopulates it based on
     * the allowed items for the level. Additionally, it reloads the level configuration
     * using the stored current level name.
     * <p>
     * Steps performed by this method:
     * - Clears the list of items for the current level (`currentLevel.getItems().clear()`).
     * - Clears the items displayed in the associated `itemTypeList`.
     * - Iterates through the allowed items of the current level and populates the item type list
     * with their respective types.
     * - Invokes the `loadLevel` method to reload the level configuration and its associated elements.
     * <p>
     * This method ensures that the simulation environment is refreshed and consistent with
     * the current level's configuration, while maintaining compatibility with the base class behavior.
     */
    @Override
    protected void resetSimulation() {
        stopSimulation();
        initializeWorld();
        dragLayer.getChildren().clear();

        // Level neu laden (enthält die vorplatzierten Items)
        currentLevel.getItems().clear();
        loadLevel(currentLevelName);

        // Wenn wir gespeicherte mutable Items haben, diese wiederherstellen
        if (savedMutableItems != null) {
            for (Item mutableItem : savedMutableItems) {
                // Item zur Level-Liste hinzufügen
                currentLevel.addItem(mutableItem);

                // Physics-Item erstellen
                createPhysicsItem(
                        mutableItem.getX() * PIXELS_PER_METER,
                        simulationCanvas.getHeight() - (mutableItem.getY() * PIXELS_PER_METER),
                        mutableItem.getAngle(),
                        mutableItem.getType(),
                        mutableItem.getId(),
                        true
                );
            }
        }

        // Inventar aktualisieren
        itemTypeList.getItems().clear();
        for (Item allowedItem : currentLevel.getAllowedItems()) {
            // Zähle wie viele Items dieses Typs bereits platziert sind
            long placedCount = (savedMutableItems != null) ?
                    savedMutableItems.stream()
                            .filter(item -> item.getType() == allowedItem.getType())
                            .count() : 0;

            // Wenn noch Items verfügbar sind, zum Inventar hinzufügen
            if (allowedItem.getAmount() > placedCount) {
                itemTypeList.getItems().add(allowedItem.getType());
            }
        }

        // Button-States aktualisieren
        updateEditorButtons();
        deletionModeToggle.setSelected(false);

        // Welt neu rendern
        renderWorld();
    }


    /**
     * Configures and initializes the simulation timer for the level controller.
     * This method sets up an {@link AnimationTimer} that executes a series of checks
     * and updates while the simulation is running. The timer continuously performs
     * its tasks on each frame update, ensuring that the simulation operates according
     * to the defined timing and state logic.
     * <p>
     * The following tasks are performed on each timer tick:
     * - Updates the simulation's elapsed time and remaining time display.
     * - Monitors and enforces the maximum simulation time, stopping the simulation
     * when the time limit is reached.
     * - Checks the resting state of the physics environment, stopping the simulation
     * and evaluating the win condition when the system remains stationary for the
     * specified duration.
     * <p>
     * The timer runs indefinitely once started and only performs its operations
     * when the simulation flag (`isSimulating`) is set to true. If this flag is
     * false, the timer effectively becomes passive and refrains from executing
     * any updates or checks.
     */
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

    /**
     * Updates the display of the remaining simulation time and updates the text
     * on the simulate button accordingly. This method calculates the elapsed time
     * since the simulation started and determines the remaining time based on the
     * maximum allowed simulation duration.
     * <p>
     * The remaining time is calculated by subtracting the elapsed time from the
     * maximum simulation time and converting the result into seconds. The text
     * on the simulate button is updated to show the remaining time in seconds.
     * <p>
     * This method ensures that the remaining time displayed never goes below zero
     * by applying a minimum value check.
     */
    private void updateSimulationTime() {
        long elapsedTime = System.currentTimeMillis() - simulationStartTime;
        long remainingTime = Math.max(0, (MAX_SIMULATION_TIME - elapsedTime) / 1000);
        simulateButton.setText("Simulation (" + remainingTime + "s)");
    }

    /**
     * Checks if the simulation has exceeded the maximum allowed execution time.
     * If the elapsed time since the simulation started is greater than or equal to the defined maximum simulation time,
     * the simulation is stopped and the win condition is evaluated.
     */
    private void checkTimeoutCondition() {
        long elapsedTime = System.currentTimeMillis() - simulationStartTime;
        if (elapsedTime >= MAX_SIMULATION_TIME) {
            stopSimulation();
            checkWinCondition(true);
        }
    }

    /**
     * Evaluates the resting state of the system and performs corresponding actions.
     * <p>
     * The method checks if the system is in a "resting state" by invoking the `isWorldAtRest()` method.
     * If the world is not at rest, it resets the `restStartTime` to null and exits.
     * <p>
     * If the system enters a resting state and the `restStartTime` is null, it initializes
     * the `restStartTime` with the current system time.
     * <p>
     * If the system remains in a resting state, it calculates the elapsed resting duration.
     * If the elapsed resting duration exceeds or equals the defined `REST_DURATION`,
     * the simulation is stopped by invoking the `stopSimulation()` method and a win
     * condition check is executed by calling `checkWinCondition(false)`.
     */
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

    /**
     * Toggles the simulation state between active and inactive. When the simulation is activated,
     * it starts the game loop, initializes the simulation start time, and disables certain UI
     * components. When the simulation is stopped, the game loop and associated animations are
     * halted, and the UI components are re-enabled.
     * <p>
     * The method performs the following actions based on the simulation state:
     * - If the simulation is toggled to active:
     * - Updates the simulation start time to the current system time.
     * - Resets the rest start time.
     * - Updates the text of the simulation button to indicate its active state.
     * - Starts the game loop and the timer animation.
     * - Disables the Undo, Redo, and deletion mode toggle buttons.
     * - If the simulation is toggled to inactive:
     * - Updates the text of the simulation button to indicate its inactive state.
     * - Stops the game loop and the timer animation.
     */
    @Override
    protected void toggleSimulation() {
        isSimulating = !isSimulating;
        if (isSimulating) {
            // erstmal alle veränderbaren Items wegspeichern
            savedMutableItems = new ArrayList<>();
            for (Body body = world.getBodyList(); body != null; body = body.getNext()) {
                if (PhysicsFactory.isMutable(body)) {
                    Vec2 pos = body.getPosition();
                    ItemType type = PhysicsFactory.getItemType(body);
                    String id = ((PhysicsFactory.ItemInfo) body.getUserData()).getId();

                    Item item = new Item(
                            type,
                            pos.x,
                            pos.y,
                            body.getAngle(),
                            id
                    );
                    item.setMutable(true);
                    savedMutableItems.add(item);
                }
            }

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

    /**
     * Stops the simulation by halting the timer animation and updating the UI state.
     * <p>
     * This method overrides the stopSimulation method from the superclass. It
     * stops the timer animation responsible for managing the simulation's timing
     * and resets the label text of the simulate button to "Simulate". This ensures
     * that the UI reflects the state of a halted simulation.
     * <p>
     * It is recommended to call this method when the simulation needs to be
     * terminated or paused.
     */
    @Override
    protected void stopSimulation() {
        super.stopSimulation();
        timerAnimation.stop();
        simulateButton.setText("Simulate");
    }

    /**
     * Handles the placement of an item on a field or canvas in response to a mouse event.
     * Performs checks to ensure the item can be placed based on the selection,
     * placement rules, and constraints such as maximum allowed item count and restricted zones.
     * This method is triggered when the user interacts with the primary mouse button.
     *
     * @param e the MouseEvent that triggers this handler, containing information such as the
     *          mouse button used and the cursor's coordinates on the screen.
     */
    @Override
    protected void onPlace(MouseEvent e) {
        if (isSimulating) {
            return;
        }

        if (e.getButton() == MouseButton.PRIMARY) {
            ItemType selectedType = itemTypeList.getSelectionModel().getSelectedItem();
            if (selectedType == null) {
                System.out.println("Kein Objekttyp ausgewählt.");
                return;
            }

            // Prüfe zuerst, ob der Typ in allowedItems existiert
            boolean isAllowed = false;
            int currentAmount = 0;
            for (Item allowed : currentLevel.getAllowedItems()) {
                if (allowed.getType() == selectedType) {
                    isAllowed = true;
                    currentAmount = allowed.getAmount();
                    break;
                }
            }

            if (!isAllowed || currentAmount <= 0) {
                System.out.println("Keine weiteren Objekte dieses Typs verfügbar.");
                return;
            }

            // Konvertiere Bildschirmkoordinaten in Physik-Koordinaten
            Vec2 physicsPos = CoordinateConverter.screenToPhysicsCoordinates(
                    e.getX(), e.getY(), simulationCanvas.getHeight()
            );

            // Prüfe, ob der Platz frei ist
            if (!PhysicsFactory.isSpaceFree(physicsPos.x, physicsPos.y, selectedType, null)) {
                System.out.println("Hier ist kein Platz für dieses Objekt.");
                return;
            }


            List<Float> dims = PhysicsConfig.getItemSize(selectedType);
            float width = dims.get(0);
            float height = dims.get(1);
            if (isInNoPlaceZone(e.getX(), e.getY(), width, height)) {
                System.out.println("Objekt kann nicht in der NoPlaceZone platziert werden!");
                return;
            }

            String itemId = "dynamic_" + System.currentTimeMillis() + "_" + Math.random();
            createPhysicsItem(e.getX(), e.getY(), 0, selectedType, itemId, true);

            physicsPos = CoordinateConverter.screenToPhysicsCoordinates(e.getX(), e.getY(), simulationCanvas.getHeight());


            Item placed = new Item(selectedType, physicsPos.x, physicsPos.y, 0, itemId);
            currentLevel.addItem(placed);

            // Action mit Amount-Informationen erstellen
            Action action = new Action(
                    placed,
                    "place",
                    selectedType,
                    currentAmount,
                    currentAmount - 1
            );

            undoRedoController.addAction(action);
            updateAllowedItemAmount(selectedType, currentAmount - 1);
            updateEditorButtons();
        }
    }

    @Override
    protected void onDelete(MouseEvent e) {
        if (isSimulating) return;

        Vec2 wp = CoordinateConverter.screenToPhysicsCoordinates(
                e.getX(), e.getY(), simulationCanvas.getHeight()
        );
        Body b = findBodyAtPoint(wp);
        if (b == null || !PhysicsFactory.isMutable(b)) return;

        Vec2 p = b.getPosition();
        ItemType type = PhysicsFactory.getItemType(b);

        // Hole den aktuellen Amount für diesen ItemType
        int currentAmount = getCurrentAmount(type);

        Item del = new Item(
                type,
                p.x, p.y, b.getAngle(),
                b.getUserData().toString()
        );

        // Erstelle Action mit Amount-Information
        Action action = new Action(
                del,
                "remove",
                type,
                currentAmount,      // alter Amount
                currentAmount + 1   // neuer Amount nach dem Löschen
        );

        undoRedoController.addAction(action);
        removePhysicsItem(p.x, p.y);

        // Aktualisiere die Anzeige der verfügbaren Items
        updateAllowedItemAmount(type, currentAmount + 1);

        updateEditorButtons();
    }


    /**
     * Retrieves the current amount of items of a specified type.
     *
     * @param type The type of item for which the amount is to be retrieved.
     * @return The amount of items matching the specified type, or 0 if no matching items are found.
     */
    private int getCurrentAmount(ItemType type) {
        for (Item allowedItem : currentLevel.getAllowedItems()) {
            if (allowedItem.getType() == type) {
                return allowedItem.getAmount();
            }
        }
        return 0;
    }


    /**
     * Creates a user-placed item on the screen and updates the relevant systems.
     *
     * @param screenX the x-coordinate on the screen where the item is placed
     * @param screenY the y-coordinate on the screen where the item is placed
     * @param angle   the rotation angle of the item in degrees
     * @param type    the type of the item being placed
     * @param itemId  the unique identifier for the item
     */
    private void createUserPlacedItem(double screenX, double screenY, double angle, ItemType type, String itemId) {
        createPhysicsItem(screenX, screenY, angle, type, itemId, true);

        Vec2 physicsPos = CoordinateConverter.screenToPhysicsCoordinates(screenX, screenY, simulationCanvas.getHeight());
        Item placed = new Item(type, physicsPos.x, physicsPos.y, angle, itemId);
        currentLevel.addItem(placed);

        // Neue Action mit Amount-Informationen
        int currentAmount = getCurrentAmount(type);
        Action action = new Action(placed, "place", type, currentAmount, currentAmount - 1);
        undoRedoController.addAction(action);
        updateEditorButtons();
    }


    /**
     * Checks and handles the win condition of the current level and resets the simulation if necessary.
     *
     * @param isTimeout indicates whether the check is being performed due to a timeout
     */
    private void checkWinCondition(boolean isTimeout) {
        winConditionChecker.checkAndHandleWinCondition(world, currentLevel, isTimeout);
        resetSimulation();  // Nach dem Alert zurücksetzen
    }

    /**
     * Sets the navigation service to be used by this component and updates the navigation service
     * for the win condition checker if it is already initialized.
     *
     * @param navigationService the NavigationService instance to be set
     */
    public void setNavigationService(NavigationService navigationService) {
        this.navigationService = navigationService;
        if (winConditionChecker != null) {
            winConditionChecker.setNavigationService(navigationService);
        }

    }

    /**
     * Sets the current level for the controller.
     * This method is used to update the level that will be
     * managed and modified by the controller.
     *
     * @param level the Level object to be set as the current level
     */

    public void setCurrentLevel(Level level) {
    }


}