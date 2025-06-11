package mm.controller;

import javafx.animation.AnimationTimer;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.canvas.Canvas;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ListView;
import mm.config.PhysicsConfig;
import mm.model.Item;
import mm.model.ItemType;
import mm.model.Level;
import mm.model.LevelProgress;
import mm.model.physics.PhysicsFactory;
import mm.service.CoordinateConverter;
import mm.service.LevelService;
import mm.service.NavigationService;
import mm.view.renderer.GridRenderer;
import mm.view.renderer.PhysicsRenderer;
import org.jbox2d.common.Vec2;
import org.jbox2d.dynamics.Body;
import org.jbox2d.dynamics.World;

import static mm.config.PhysicsConfig.PIXELS_PER_METER;

/**
 * The LevelController class is responsible for managing the logic and behavior of a single level
 * within the simulation, including rendering, simulation control, and user interactions.
 * This class handles the initialization of game components, physics simulation, user interface,
 * and interactions with services for navigation and level management.
 */
public class LevelController {
    @FXML
    private Canvas simulationCanvas;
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

    private World world;
    private boolean isSimulating = false;
    private AnimationTimer gameLoop;
    private PhysicsRenderer physicsRenderer;
    private PhysicsFactory physicsFactory;
    private GridRenderer gridRenderer;
    private String currentLevelName;
    private Level currentLevel;

    private static final long MAX_SIMULATION_TIME = 10_000; // 10 Sekunden
    private long simulationStartTime;
    private AnimationTimer timerAnimation;
    private static final long REST_DURATION = 1000; // 1 Sekunde Ruhezeit
    private Long restStartTime = null;


    /**
     * Initializes the LevelController and sets up the necessary components, bindings,
     * and configurations for the physics simulation and game logic.
     * <p>
     * This method performs the following tasks:
     * 1. Initializes the level service and win condition checker.
     * 2. Sets the default dimensions for the simulation canvas using predefined constants.
     * 3. Invokes the initialization methods for the physical simulation world,
     * user controls, game loop, and timer-based animation.
     * 4. Renders the initial state of the simulation.
     * <p>
     * If an error occurs during initialization, the exception is logged to the console.
     */
    @FXML
    private void initialize() {
        try {
            levelService = new LevelService();
            winConditionChecker = new WinConditionChecker();

            // Binde die Canvas-Größe an den Parent (StackPane) mit etwas Abstand
            simulationCanvas.setWidth(PhysicsConfig.CANVAS_WIDTH);
            simulationCanvas.setHeight(PhysicsConfig.CANVAS_HEIGHT);

            initializeWorld();
            initializeControls();
            setupPhysicsSimulationLoop();
            setupSimulationTimer();

            // Zeichne initial einmal
            renderWorld();
        } catch (Exception e) {
            System.err.println("Fehler in initialize(): " + e.getMessage());
            e.printStackTrace();
        }


    }

    /**
     * Initializes the physics simulation world and associated renderers and factories
     * necessary for rendering and managing physics objects in the simulation.
     * <p>
     * The method performs the following tasks:
     * <p>
     * 1. Creates a new instance of the physics simulation world with the gravity
     * configuration specified in the {@link PhysicsConfig}.
     * <p>
     * 2. Initializes the grid renderer and physics renderer using the graphics
     * context of the simulation canvas, enabling the rendering of visual elements
     * like the simulation grid and physics objects.
     * <p>
     * 3. Creates an instance of the {@code PhysicsFactory} for managing the creation
     * and setup of physics objects in the world.
     * <p>
     * 4. Sets up the ground object, which serves as the static base in the simulation.
     * This is achieved by invoking the {@code createGround()} method.
     */
    private void initializeWorld() {
        world = new World(PhysicsConfig.GRAVITY);

        // Renderer initialisieren
        gridRenderer = new GridRenderer(simulationCanvas.getGraphicsContext2D());
        physicsRenderer = new PhysicsRenderer(simulationCanvas.getGraphicsContext2D());
        physicsFactory = new PhysicsFactory(world);

        // Boden zeichnen
        createGround();
    }

    /**
     * Configures and initializes the physics simulation loop for the game.
     * The method sets up an animation timer that processes the physics simulation
     * and rendering periodically. The loop applies necessary forces to specific
     * objects in the physics world (e.g., balloons) and updates the simulation
     * state by stepping through the physics engine.
     * <p>
     * The following operations are performed within the loop:
     * - Iterates over all bodies in the physics world.
     * - Identifies balloon-type objects and applies an upward force based on their mass
     * and the gravity in the physics world.
     * - Advances the simulation by invoking the physics world step method with
     * predefined step, velocity iteration, and position iteration values.
     * - Calls the method to render the updated state of the physics world.
     * <p>
     * The simulation runs only when the `isSimulating` condition is true.
     */
    private long lastUpdateTime = 0;
    private static final double TARGET_FPS = 120.0;
    private static final double TARGET_TIME_PER_FRAME = 1000000000.0 / TARGET_FPS;

    private void setupPhysicsSimulationLoop() {
        gameLoop = new AnimationTimer() {
            @Override
            public void handle(long now) {
                if (!isSimulating) {
                    lastUpdateTime = 0;
                    return;
                }

                if (lastUpdateTime == 0) {
                    lastUpdateTime = now;
                    return;
                }

                double elapsedNanos = now - lastUpdateTime;
                if (elapsedNanos >= TARGET_TIME_PER_FRAME) {
                    int stepCount = (int) (elapsedNanos / TARGET_TIME_PER_FRAME);
                    // Limit steps to prevent spiral of death
                    stepCount = Math.min(stepCount, 3);

                    for (int i = 0; i < stepCount; i++) {
                        updateBalloons();
                        updatePhysics();
                    }

                    renderWorld();
                    lastUpdateTime = now;
                }

                // Temporärer Debug-Test: Prüfe Win-Bedingung direkt
                if (isSimulating && now % 60 == 0) { // Prüfe etwa jede Sekunde
                    System.out.println("DEBUG: Direkte Prüfung der Win-Bedingung");
                    boolean testWin = winConditionChecker.checkWinStatus(world, currentLevel, false).isWin();
                    System.out.println("DEBUG: Win-Bedingung erfüllt? " + testWin);
                }


            }
        };
    }

    private void updateBalloons() {
        Body body = world.getBodyList();
        while (body != null) {
            applyBalloonForceIfNeeded(body);
            body = body.getNext();
        }
    }

    private void applyBalloonForceIfNeeded(Body body) {
        ItemType type = PhysicsFactory.getItemType(body);
        if (type != ItemType.BALLOON) return;

        float mass = body.getMass();
        float upForce = calculateBalloonForce(mass);
        body.applyForceToCenter(new Vec2(0, upForce));
    }


    private float calculateBalloonForce(float mass) {
        return mass * Math.abs(world.getGravity().y) * 1.5f;
    }

    private void updatePhysics() {
        world.step(
                PhysicsConfig.PHYSICS_STEP,
                PhysicsConfig.VELOCITY_ITERATIONS,
                PhysicsConfig.POSITION_ITERATIONS
        );
    }


    /**
     * Sets up and initializes the timer-based animation that tracks the simulation progress,
     * updates the simulation button's text with remaining time, and checks specific conditions
     * such as timeout, resting state, or win conditions. This timer runs while the simulation
     * is active and performs the following tasks periodically:
     * <p>
     * 1. Calculates the elapsed time since the simulation started and updates the display text
     * of the simulation button with the remaining time.
     * 2. Stops the simulation and handles a timeout if the elapsed time exceeds the allowed maximum
     * simulation time.
     * 3. Monitors the "resting" state of the world by checking whether all physics objects have
     * stopped moving. If the world remains at rest for a predefined duration, it stops the
     * simulation and validates win conditions.
     * 4. Resets the resting state timer if the world is no longer at rest.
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

    private void updateSimulationTime() {
        long elapsedTime = System.currentTimeMillis() - simulationStartTime;
        long remainingTime = Math.max(0, (MAX_SIMULATION_TIME - elapsedTime) / 1000);
        simulateButton.setText("Simulation (" + remainingTime + "s)");
    }

    private void checkTimeoutCondition() {
        long elapsedTime = System.currentTimeMillis() - simulationStartTime;
        if (elapsedTime >= MAX_SIMULATION_TIME) {
            stopSimulation();
            checkWinCondition(true); // Timeout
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
            checkWinCondition(false); // Normale Überprüfung
        }
    }


    /**
     * Checks whether all bodies in the physics simulation world are at rest.
     * <p>
     * The method iterates through all the bodies in the simulation world and
     * determines if their linear and angular velocities are below a small threshold.
     * If any body is moving beyond the defined threshold, the world is considered
     * not at rest.
     *
     * @return {@code true} if all bodies in the world have linear and angular
     * velocities below the specified thresholds and are considered at rest;
     * {@code false} otherwise.
     */
    private boolean isWorldAtRest() {
        Body body = world.getBodyList();
        while (body != null) {
            if (body.getLinearVelocity().lengthSquared() > 0.01f ||
                    Math.abs(body.getAngularVelocity()) > 0.01f) {
                return false;
            }
            body = body.getNext();
        }
        return true;
    }

    /**
     * Stops the currently running simulation and resets the application to its pre-simulation state.
     * <p>
     * This method performs the following tasks:
     * 1. Sets the {@code isSimulating} flag to {@code false}, marking the simulation as stopped.
     * 2. Stops the game loop responsible for updating the physics simulation and rendering.
     * 3. Stops the timer-based animation that tracks simulation progress and state changes.
     * 4. Changes the text of the simulation button to indicate that the simulation is no longer running.
     */
    private void stopSimulation() {
        isSimulating = false;
        gameLoop.stop();
        timerAnimation.stop();
        simulateButton.setText("Simulate");
    }


    /**
     * Creates the ground object in the physics simulation world.
     * <p>
     * This method calculates the width of the ground based on the width of the
     * simulation canvas and a predefined scaling factor for converting pixels
     * to meters. The ground is placed at a fixed vertical position defined
     * in the {@link PhysicsConfig} and assigned a predefined height.
     * <p>
     * The ground object serves as a static base for the physics simulation
     * and prevents other physics entities from falling off the simulation space.
     * <p>
     * The ground is created using the {@code createGround()} method of the
     * {@code PhysicsFactory}, which defines its size and physical properties.
     */
    private void createGround() {
        float groundWidth = (float) (simulationCanvas.getWidth() / PIXELS_PER_METER);
        Body ground = physicsFactory.createGround(
                groundWidth / 2,
                PhysicsConfig.GROUND_Y_POSITION,
                groundWidth,
                PhysicsConfig.GROUND_HEIGHT
        );
    }

    /**
     * Creates a physics object at the specified screen coordinates with the given item type.
     * Converts the screen coordinates to physics simulation coordinates and assigns a unique
     * identifier to the created object. The object is added to the current level and rendered
     * in the simulation.
     *
     * @param screenX the X coordinate on the screen where the physics object is to be created
     * @param screenY the Y coordinate on the screen where the physics object is to be created
     * @param type    the type of the physics object to be created, defining its physical properties
     */
    private void createPhysicsObjectFixed(double screenX, double screenY, ItemType type, String itemId) {
        Vec2 physicsPos = CoordinateConverter.screenToPhysicsCoordinates(
                screenX,
                screenY,
                simulationCanvas.getHeight()
        );

        Body body = physicsFactory.createBody(
                physicsPos.x,
                physicsPos.y,
                simulationCanvas.getHeight(),
                type,
                itemId  // Übergabe der Item-ID
        );

        renderWorld();
    }

    // Update der createFixedItems-Methode
    private void createFixedItems() {
        if (currentLevelName == null) {
            throw new IllegalStateException("Levelname wurde nicht gesetzt");
        }
        Level level = levelService.loadLevel(currentLevelName);

        System.out.println("DEBUG: Lade fixe Items:");

        for (Item item : level.getFixedItems()) {
            System.out.println("DEBUG: Item: " + item.getItemType() +
                    " ID: " + item.getId() +
                    " TargetID: " + item.getTargetId());

            createPhysicsObjectFixed(
                    item.getPositionX() * PIXELS_PER_METER,
                    simulationCanvas.getHeight() - (item.getPositionY() * PIXELS_PER_METER),
                    item.getItemType(),
                    item.getId()
            );
        }
    }

    private void createPhysicsObjectPlaced(double screenX, double screenY, ItemType type, String itemId) {
        Vec2 physicsPos = CoordinateConverter.screenToPhysicsCoordinates(
                screenX,
                screenY,
                simulationCanvas.getHeight()
        );

        // Generiere eine eindeutige ID für das neue Item
        itemId = "dynamic_" + System.currentTimeMillis() + "_" + Math.random();


        Body body = physicsFactory.createBody(
                physicsPos.x,
                physicsPos.y,
                simulationCanvas.getHeight(),
                type,
                itemId  // Übergabe der Item-ID
        );

        // Füge das Item zum Level hinzu
        Item item = new Item(type, physicsPos.x, physicsPos.y, itemId);
        currentLevel.addPlacedItem(item);

        renderWorld();
    }


    /**
     * Initializes the controls and their corresponding event handlers for the simulation interface.
     * <p>
     * This method sets up event listeners for the user interface components, enabling functionality
     * such as simulation control, resetting the simulation, and navigating back to the main menu.
     * <p>
     * The following controls are configured:
     * - The simulate button is linked to toggling the simulation state.
     * - The reset button is tied to resetting the simulation state.
     * - The back button navigates the user to the main menu via the navigation service.
     * - A mouse click event on the simulation canvas invokes the method responsible for handling
     * user interactions with the canvas.
     * <p>
     * The event handlers ensure that user actions on the graphical interface are correctly processed
     * and invoke the relevant logic for simulation and navigation.
     */
    private void initializeControls() {
        simulateButton.setOnAction(e -> toggleSimulation());
        resetButton.setOnAction(e -> resetSimulation());
        backButton.setOnAction(e -> navigationService.showMenu());

        simulationCanvas.setOnMouseClicked(this::handleCanvasClick);
    }

    /**
     * Sets the name of the current level and initializes associated items.
     * This method sets the current level's name, initializes the item types,
     * and creates fixed items for the level. These operations depend on the
     * level name being set.
     *
     * @param levelName The name of the current level to be set.
     */
    //Setter für currentLevelName
    public void setCurrentLevelName(String levelName) {
        this.currentLevelName = levelName;
        initializeItemTypes(); //kann erst ausgefuehrt werden, wenn der Levelname gesetzt ist
        createFixedItems();
    }

    /**
     * Initializes the item types for the current level. This method loads the level
     * configuration based on the current level name, retrieves the allowed items
     * for that level, and sets the corresponding item types into the itemTypeList.
     *
     * @throws IllegalStateException if the current level name has not been set.
     */
    private void initializeItemTypes() {
        if (currentLevelName == null) {
            throw new IllegalStateException("Levelname wurde nicht gesetzt");
        }

        Level level = levelService.loadLevel(currentLevelName);
        this.currentLevel = level; // merken fürs Platzieren

        ObservableList<ItemType> itemChoices = FXCollections.observableArrayList();
        for (Item allowed : level.getAllowedItems()) {
            itemChoices.add(allowed.getType());
        }

        itemTypeList.setItems(itemChoices);
    }

    /**
     * Creates fixed items for the current level based on the defined fixed items
     * in the level configuration. This method retrieves all fixed items from the
     * current level and creates their corresponding physics objects within the simulation.
     *
     * @throws IllegalStateException if the current level name is not set.
     */


    private void toggleSimulation() {
        isSimulating = !isSimulating;
        if (isSimulating) {
            simulationStartTime = System.currentTimeMillis();
            restStartTime = null;  // Reset der Ruhezeit
            simulateButton.setText("Simulation (10s)");
            gameLoop.start();
            timerAnimation.start();
        } else {
            simulateButton.setText("Simulate");
            gameLoop.stop();
            timerAnimation.stop();
        }
    }


    private void resetSimulation() {
        stopSimulation();
        restStartTime = null;

        // Welt zurücksetzen
        initializeWorld();

        // Platzierte Items zurücksetzen
        if (currentLevel.getPlacedItems() != null) {
            currentLevel.getPlacedItems().clear();
        }

        // ItemTypeList neu befüllen - nur ein Eintrag pro Typ
        itemTypeList.getItems().clear();
        for (Item allowed : currentLevel.getAllowedItems()) {
            itemTypeList.getItems().add(allowed.getType());
        }

        // Fixe Items neu erstellen
        createFixedItems();
        renderWorld();


    }

    private void renderWorld() {
        gridRenderer.render(simulationCanvas.getWidth(), simulationCanvas.getHeight());

        // Zeichne alle Körper in der Welt
        Body body = world.getBodyList();
        while (body != null) {
            physicsRenderer.render(body);
            body = body.getNext();
        }
    }


    /**
     * Handles the logic for processing a click event on the canvas. Verifies if the selected item
     * type can be placed at the clicked position, checks boundaries and placement restrictions,
     * and creates the physics object at the specified location if placement is allowed.
     *
     * @param e the MouseEvent object containing details of the canvas click, including the
     *          position of the click.
     */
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

        if (isInNoPlaceZone(e.getX(), e.getY(), width * PIXELS_PER_METER, height * PIXELS_PER_METER)) {
            System.out.println("Objekt kann nicht in der NoPlaceZone platziert werden!");
            return;
        }

        // Generiere eine eindeutige ID für platzierte Objekte
        String itemId = "editor_" + System.currentTimeMillis() + "_" + Math.random();
        createPhysicsObjectPlaced(e.getX(), e.getY(), selectedType, itemId);


        // Aktualisiere Inventar
        if (!canPlaceMoreOfType(selectedType)) {
            itemTypeList.getItems().remove(selectedType);
            itemTypeList.getSelectionModel().clearSelection();
        }
    }

    /**
     * Determines the dimensions (width and height) of an object based on its type.
     *
     * @param type the type of the item (e.g., TENNIS_BALL, SOCCER_BALL, PLANK, etc.)
     * @return a float array where the first element is the width and the second element is the height
     */
    private float[] getObjectDimensions(ItemType type) {
        float width, height;

        switch (type) {
            case TENNIS_BALL:
                width = height = 2 * PhysicsConfig.TENNIS_BALL_RADIUS;
                break;
            case SOCCER_BALL:
                width = height = 2 * PhysicsConfig.SOCCER_BALL_RADIUS;
                break;
            case BOWLING_BALL:
                width = height = 2 * PhysicsConfig.BOWLING_BALL_RADIUS;
                break;
            case BALLOON:
                width = height = 2 * PhysicsConfig.BALLOON_RADIUS;
                break;
            case LOG:
                width = height = 2 * PhysicsConfig.LOG_RADIUS;
                break;
            case PLANK:
                width = PhysicsConfig.PLANK_WIDTH;
                height = PhysicsConfig.PLANK_HEIGHT;
                break;
            case BOX:
                width = height = PhysicsConfig.BOX_SIZE;
                break;
            case DOMINO:
                width = PhysicsConfig.DOMINO_WIDTH;
                height = PhysicsConfig.DOMINO_HEIGHT;
                break;
            case BUCKET:
                width = PhysicsConfig.BUCKET_WIDTH + (2 * PhysicsConfig.BUCKET_WALL_THICKNESS);
                height = PhysicsConfig.BUCKET_HEIGHT;
                break;
            default:
                width = height = PhysicsConfig.BOX_SIZE;
                break;
        }

        return new float[]{width, height};
    }

    /**
     * Determines whether more items of a specified type can be placed within the current level.
     * This method compares the number of items of the specified type already placed by the player
     * with the maximum allowable number of such items defined for the level.
     *
     * @param type the type of item to check
     * @return {@code true} if additional items of the specified type can still be placed;
     * {@code false} otherwise
     */
    private boolean canPlaceMoreOfType(ItemType type) {
        int allowedToPlace = 0;
        int alreadyPlaced = 0;

        // Finde die erlaubte Anzahl für diesen Typ
        for (Item allowed : currentLevel.getAllowedItems()) {
            if (allowed.getType() == type) {
                allowedToPlace = allowed.getAmount();
                break;
            }
        }

        // Zähle NUR die vom Spieler platzierten Items
        if (currentLevel.getPlacedItems() != null) {
            for (Item item : currentLevel.getPlacedItems()) {
                if (item.getItemType() == type) {
                    alreadyPlaced++;
                }
            }
        }

        System.out.println("Itemtyp: " + type +
                " | Noch platzierbar: " + allowedToPlace +
                " | Bereits platziert: " + alreadyPlaced);

        return alreadyPlaced < allowedToPlace;
    }

    /**
     * Checks whether a specified area intersects with a "no place zone" in the simulation.
     * This method evaluates the coordinates and dimensions of an element to determine
     * if it is within a restricted zone where placement is disallowed.
     *
     * @param x      the x-coordinate of the top-left corner of the element to be checked
     * @param y      the y-coordinate of the top-left corner of the element to be checked
     * @param width  the width of the element to be checked
     * @param height the height of the element to be checked
     * @return {@code true} if the specified area overlaps with a "no place zone"; {@code false} otherwise
     */
    private boolean isInNoPlaceZone(double x, double y, float width, float height) {
        Body body = world.getBodyList();

        while (body != null) {
            // Prüfe ob es sich um eine NoPlaceZone handelt
            ItemType type = PhysicsFactory.getItemType(body);
            if (type != ItemType.NO_PLACE_ZONE) {
                body = body.getNext();
                continue;
            }


            // Konvertiere Bildschirmkoordinaten in Physik-Koordinaten
            Vec2 position = body.getPosition();
            Vec2 worldPos = CoordinateConverter.screenToPhysicsCoordinates(x, y, simulationCanvas.getHeight());

            // Spezielle Behandlung für Eimer
            if (itemTypeList.getSelectionModel().getSelectedItem() == ItemType.BUCKET) {
                if (checkBucketCollision(worldPos, position)) {
                    return true;
                }
            } else {
                if (checkStandardCollision(worldPos, position, width, height)) {
                    return true;
                }
            }

            body = body.getNext();
        }
        return false;
    }

    // Prüft Kollision für einen Eimer
    private boolean checkBucketCollision(Vec2 worldPos, Vec2 zonePos) {
        float totalWidth = PhysicsConfig.BUCKET_WIDTH + (2 * PhysicsConfig.BUCKET_WALL_THICKNESS);
        float totalHeight = PhysicsConfig.BUCKET_HEIGHT;

        return Math.abs(worldPos.x - zonePos.x) < (PhysicsConfig.ZONE_SIZE + totalWidth / 2) &&
                Math.abs((worldPos.y + totalHeight / 2) - zonePos.y) < (PhysicsConfig.ZONE_SIZE + totalHeight / 2);
    }

    // Prüft Kollision für Standardobjekte
    private boolean checkStandardCollision(Vec2 worldPos, Vec2 zonePos, float width, float height) {
        float halfWidth = (width / PhysicsConfig.PIXELS_PER_METER) / 2;
        float halfHeight = (height / PhysicsConfig.PIXELS_PER_METER) / 2;

        return Math.abs(worldPos.x - zonePos.x) < (PhysicsConfig.ZONE_SIZE + halfWidth) &&
                Math.abs(worldPos.y - zonePos.y) < (PhysicsConfig.ZONE_SIZE + halfHeight);
    }

    /**
     * Checks whether the simulation has reached a win condition, a timeout, or a failure. Depending
     * on the result of the check, shows an appropriate alert to the user and provides feedback.
     * If the simulation is won, unlocks the next level. If the level is failed or times out,
     * allows the user to retry. Resets the simulation after the result is processed.
     *
     * @param isTimeout indicates whether the simulation ended due to a timeout
     */
    private void checkWinCondition(boolean isTimeout) {
        System.out.println("DEBUG: checkWinCondition wird aufgerufen. isTimeout=" + isTimeout);
        WinConditionChecker.WinCheckResult result = winConditionChecker.checkWinStatus(world, currentLevel, isTimeout);

        Platform.runLater(() -> {
            Alert alert = new Alert(Alert.AlertType.INFORMATION);

            switch (result.getResult()) {
                case WIN:
                    alert.setTitle("Level geschafft!");
                    alert.setHeaderText("Glückwunsch!");
                    alert.setContentText("Du hast das Level erfolgreich abgeschlossen!");

                    LevelProgress.getInstance().unlockNextLevel(currentLevel.getLevelId());

                    // Warte auf Benutzeraktion und navigiere dann
                    alert.setOnHidden(dialogEvent -> {
                        navigationService.showMenu();
                    });
                    alert.showAndWait();
                    return;
                case TIMEOUT:
                    alert.setTitle("Zeit abgelaufen");
                    alert.setHeaderText("Leider nicht geschafft");
                    alert.setContentText("Die Zeit ist abgelaufen. Versuche es noch einmal!");
                    break;
                case FAILED:
                    alert.setTitle("Nicht geschafft");
                    alert.setHeaderText("Leider nicht gewonnen");
                    alert.setContentText("Versuch es noch einmal!");
                    break;
            }

            alert.showAndWait();
            resetSimulation();
        });
    }

    /**
     * Sets navigation service.
     *
     * @param navigationService the navigation service
     */
    public void setNavigationService(NavigationService navigationService) {
        this.navigationService = navigationService;
    }
}