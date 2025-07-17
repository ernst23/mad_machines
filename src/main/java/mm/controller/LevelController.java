package mm.controller;

import javafx.animation.AnimationTimer;
import javafx.scene.canvas.Canvas;
import javafx.scene.input.DragEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import mm.config.GameConfig;
import mm.config.PhysicsConfig;
import mm.model.Action;
import mm.model.Item;
import mm.model.ItemType;
import mm.model.Level;
import mm.service.CoordinateConverter;
import mm.service.LevelService;
import mm.service.PhysicsFactory;
import mm.view.InventoryView;
import mm.view.NavigationService;
import mm.view.SimulationView;
import mm.view.renderer.TransparentOverlay;
import org.jbox2d.common.Vec2;
import org.jbox2d.dynamics.Body;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The LevelController class manages the core logic and functionality related to levels
 * within a simulation application. It extends the SimulationController class and
 * integrates various components such as the inventory, navigation, and simulation services.
 * It also provides methods for managing items, handling user interactions, and controlling
 * the simulation's lifecycle.
 * <p>
 * Fields:
 * - inventoryController: Handles inventory-related processes and management.
 * - levelService: Provides services related to level structure and data.
 * - navigationService: Manages navigation between levels or views.
 * - winConditionChecker: Evaluates and checks the win conditions for levels.
 * - currentLevelName: Stores the name of the current level.
 * - currentLevel: Maintains the current level's data and state.
 * - MAX_SIMULATION_TIME: The maximum simulation time allowed for a level.
 * - REST_DURATION: The resting period duration between simulations.
 * - simulationStartTime: Timestamp indicating when the simulation started.
 * - timerAnimation: Animation or UI element visualizing the simulation timer.
 * - restStartTime: Timestamp indicating the start of the resting period.
 * - savedMutableItems: Tracks items that are mutable and saved during gameplay.
 * - initialAllowedAmounts: Initial item quantities allowed for the current level.
 * <p>
 * Methods:
 * - setNavigationService: Injects the NavigationService instance.
 * - setInventoryView: Sets the InventoryView and initializes the InventoryController.
 * - setView: Sets the SimulationView (overridden from the superclass).
 * - canUndo: Checks if there are actions that can be undone (overridden from the superclass).
 * - canRedo: Checks if there are actions that can be redone (overridden from the superclass).
 * - undo: Undoes the last performed action (overridden from the superclass).
 * - redo: Redoes the last undone action (overridden from the superclass).
 * - onBack: Handles the back navigation action (overridden from the superclass).
 * - handleObjectDrop: Handles drop events for objects onto the simulation area (overridden from the superclass).
 * - handleInventoryDrop: Handles drop events for items into the inventory (overridden from the superclass).
 * - initialize: Initializes the controller and prepares required components.
 * - loadLevel: Loads a specific level by its name.
 * - initializeAllowedItemsList: Initializes allowable items in the view based on the current level.
 * - createLevelItems: Creates and sets up items for the level.
 * - toggleSimulation: Toggles the simulation's running state (overridden from the superclass).
 * - startLevelSimulation: Starts the simulation for the current level.
 * - stopLevelSimulation: Stops the current level's simulation.
 * - setupSimulationTimer: Configures the timer for the simulation.
 * - updateSimulationTime: Updates and manages the simulation time progress.
 * - checkTimeoutCondition: Checks if the simulation time has exceeded the allowed limit.
 * - checkRestingState: Monitors and handles the resting state between simulations.
 * - stopSimulation: Stops the simulation (overridden and enhanced from the superclass).
 * - checkWinCondition: Determines if the win condition is met (based on timeout).
 * - resetSimulation: Resets the simulation to its initial state (overridden from the superclass).
 * - updateUIAfterUndoRedo: Updates the UI following an undo or redo action.
 * - onPlace: Handles the placement of items on the simulation screen (overridden from the superclass).
 * - placeItem: Places a specific type of item on the simulation screen at given coordinates.
 * - onDelete: Handles the deletion of items within the simulation (overridden from the superclass).
 */
@SuppressWarnings({
        "PMD.TooManyMethods",          // Zentraler Spiel-/UI-Controller: viele Event-Hooks bewusst gebündelt.
        "PMD.CyclomaticComplexity",   // Komplexe Level-Logik (Timer, Win-Check, Undo/Redo) muss zusammenbleiben;
        "PMD.TooManyFields"           // Aggregiert Subsysteme (Inventory, WinCheck, Timer, LevelModel, View...).
})
public class LevelController extends SimulationController {

    private final String simu = "Simulate";
    /**
     * The InventoryController is responsible for managing the inventory within the LevelController.
     * It handles operations related to inventory management, interacting with the inventory view,
     * and coordinating inventory-related logic for the current level.
     * <p>
     * This controller is initialized and set through the LevelController's methods and contributes
     * to maintaining synchronization between the inventory state and the gameplay requirements.
     * <p>
     * It ensures that the inventory operates within the allowed constraints and integrates with
     * other components of the simulation lifecycle.
     */
    private InventoryController inventoryController;
    /**
     * A reference to the {@code LevelService} used for managing level data and operations.
     * This service handles functionalities such as loading, saving, and listing level configurations.
     * It provides access to predefined level data stored in resources or an exploded classpath,
     * with a fallback mechanism to a legacy location if necessary.
     */
    private LevelService levelService;
    /**
     * Represents an instance of the NavigationService class, which is responsible
     * for managing navigation between different scenes within the application.
     * The NavigationService provides methods to transition to various views such as
     * the start screen, menu, level editor, and individual levels.
     * <p>
     * This variable is utilized primarily within the LevelController class and allows
     * for consistent and centralized control over scene navigation.
     */
    private NavigationService navigationService;
    /**
     * A private field responsible for checking the win condition for the current level.
     * This component evaluates whether the criteria for successfully completing
     * a level have been met during the simulation.
     */
    private WinConditionChecker winConditionChecker;

    /**
     * Holds the name of the currently active level in the simulation.
     * The name is used to reference and manage the state,
     * configuration, and progress of the active level.
     */
    private String currentLevelName;
    /**
     * Represents the currently active game level in the simulation. This field holds
     * a reference to a {@link Level} object, which contains details such as its name,
     * description, unique identifier, and associated items.
     * <p>
     * The {@code currentLevel} value is updated or manipulated during the course of
     * the simulation, reflecting the player's progression or actions within the level.
     */
    private Level currentLevel;

    /**
     * The maximum duration, in milliseconds, for which a level's simulation can run before it is automatically
     * stopped. This value is sourced from {@link GameConfig#MAX_SIMULATION_TIME}.
     * <p>
     * It defines the upper time limit for simulation execution and is intended to ensure that
     * simulations do not exceed the preconfigured duration.
     */
    private static final long MAX_SIMULATION_TIME = GameConfig.MAX_SIMULATION_TIME;
    /**
     * Defines the duration of the resting state between simulation iterations.
     * This value is used to impose a delay or pause during simulation, allowing
     * events or states to stabilize before proceeding further. The value is
     * retrieved from the {@link GameConfig#REST_DURATION}.
     */
    private static final long REST_DURATION = GameConfig.REST_DURATION;
    /**
     * Represents the timestamp marking the start time of a simulation.
     * This value is used to determine the elapsed simulation time and manage various
     * simulation-related events such as timeouts and status updates.
     * The timestamp is typically recorded when a new simulation begins.
     */
    private long simulationStartTime;
    /**
     * The `timerAnimation` variable is an instance of `AnimationTimer` that is used to handle
     * real-time animation updates within the simulation. It facilitates frame-based updates, typically
     * for managing time-sensitive operations like periodic checks or UI updates during the simulation.
     * The timer runs continuously once started and can be stopped as needed.
     * It is primarily utilized to ensure smooth and efficient execution of operations tied to the
     * simulation's active state.
     */
    private AnimationTimer timerAnimation;
    /**
     * Stores the start time of the rest period during the level simulation.
     * <p>
     * This variable is used to keep track of the time when the rest phase begins, allowing the
     * appropriate calculation of elapsed time or the remaining duration of the rest period within
     * the simulation. It is initialized as null and expected to be set to a valid timestamp (in
     * milliseconds since epoch) when the rest period starts.
     */
    private Long restStartTime = null;
    /**
     * A list that stores mutable items associated with the current level.
     * Mutable items can be modified during the simulation. This list is used
     * to store these items for further processing, manipulation, or serialization.
     * The variable is initialized as null and expected to be populated with
     * {@code Item} objects as needed during the level setup or runtime.
     */
    List<Item> savedMutableItems = null;
    /**
     * Stores the initial allowed quantities for each {@link ItemType} in the current game level.
     * This map determines the maximum number of specific item types that the player is permitted
     * to use or place during the level. The mapping is defined as {@code ItemType} keys with
     * corresponding integer values representing the allowable count for each item type.
     */
    Map<ItemType, Integer> initialAllowedAmounts = new HashMap<>();

    /**
     * A reference to the InventoryView instance used to present and manage the
     * user interface related to inventory functionality. This variable serves as the
     * connection point between the application's logic and the visual representation
     * of inventory data and interactions.
     */
    private InventoryView inventoryView;

    // Geschützte Instanzvariablen für Tests
    protected Canvas simulationCanvas;

    /**
     * Sets the {@code NavigationService} for the current {@code LevelController}.
     * The {@code NavigationService} is responsible for managing navigation between
     * different scenes within the application. Additionally, if the win condition
     * checker is already initialized, this method configures it to use the same
     * {@code NavigationService}.
     *
     * @param navigationService the {@code NavigationService} instance to be used
     *                          for managing scene transitions within the application
     */
    public void setNavigationService(NavigationService navigationService) {
        this.navigationService = navigationService;
        if (winConditionChecker != null) {
            winConditionChecker.setNavigationService(navigationService);
        }
    }

    /**
     * Sets the specified inventory view for this controller.
     *
     * @param inventoryView the InventoryView instance to be associated with this controller
     */
    public void setInventoryView(InventoryView inventoryView) {
        this.inventoryView = inventoryView;
        this.inventoryController = new InventoryController(inventoryView, false);
    }

    public InventoryView getInventoryView() {
        return inventoryView;
    }


    /**
     * Sets the view for the controller.
     *
     * @param view the SimulationView implementation to be used by the controller
     */
    @Override
    public void setView(SimulationView view) {
        super.setView(view);
        this.simulationCanvas = view.getSimulationCanvas();
    }


    /**
     * Determines if an undo operation can be performed.
     *
     * @return true if an undo operation is possible, false otherwise.
     */
    @Override
    public boolean canUndo() {
        return undoRedoController.canUndo();
    }

    /**
     * Determines if a redo operation can be performed.
     *
     * @return true if a redo operation is possible, false otherwise
     */
    @Override
    public boolean canRedo() {
        return undoRedoController.canRedo();
    }

    /**
     * Reverts the last performed action if an undo operation is possible.
     * This method checks whether an undo operation can be performed by
     * evaluating the state of the undoRedoController. If undo is allowed, it
     * invokes the undo method of the undoRedoController to reverse the last action
     * and subsequently updates the user interface to reflect the changes.
     */
    @Override
    public void undo() {
        if (undoRedoController.canUndo()) {
            undoRedoController.undo();
            updateUIAfterUndoRedo();
        }
    }

    /**
     * Redoes the last undone action if a redo operation is possible.
     * <p>
     * This method checks whether a redo operation is allowed by using the
     * {@code undoRedoController.canRedo()} method. If a redo is possible, it performs
     * the redo operation using {@code undoRedoController.redo()} and then invokes
     * {@code updateUIAfterUndoRedo()} to refresh the UI and update the state
     * of the application accordingly.
     */
    @Override
    public void redo() {
        if (undoRedoController.canRedo()) {
            undoRedoController.redo();
            updateUIAfterUndoRedo();
        }
    }

    /**
     * Handles the back navigation action in the application. This method ensures
     * proper teardown of any ongoing simulation before transitioning back to the
     * main menu.
     * <p>
     * If a simulation is currently running, it performs the following actions:
     * - Stops the simulation loop.
     * - Updates the simulation button text to "Simulate".
     * - Re-enables the simulation button and other controls for user interaction.
     * <p>
     * After handling these tasks, the method invokes the navigation service to
     * display the main menu screen.
     */
    @Override
    public void onBack() {
        if (isitSimulating) {
            // Laufende Simulation abbrechen
            isitSimulating = false;
            gameLoop.stop();
            view.updateSimulationButtonText(simu);
            view.setSimulateButtonEnabled(true);
            view.setControlsEnabled(true);
        }

        navigationService.showMenu();
    }

    /**
     * Handles the dropping of an object in the simulation when a drag-and-drop action completes.
     * This method verifies the placement rules and ensures the new position of the object
     * adheres to the simulation constraints before updating the simulation state.
     * <p>
     * The following operations are performed:
     * 1. Validates that the drop position is not within a restricted (NoPlaceZone) area.
     * 2. Checks if the targeted position is available, avoiding overlaps with other objects.
     * 3. Updates the object's position, records the change as an undoable action, and applies it.
     * 4. Marks the drop event as successfully completed and triggers a re-render of the simulation.
     *
     * @param overlay the {@code TransparentOverlay} instance associated with the object being dropped,
     *                which contains the body entity and visual data of the object.
     * @param event   the {@code DragEvent} containing details about the drag-and-drop interaction,
     *                including the drop location and state of the event.
     */
    @Override
    public void handleObjectDrop(TransparentOverlay overlay, DragEvent event) { // NOPMD - CyclomaticComplexity: Regel-Checks + Undo-Setup bewusst inline
        if (isitSimulating) return;

        Body body = overlay.getBody();
        ItemType type = PhysicsFactory.getItemType(body);

        // --- Screen→Physics Koordinaten ---
        float wx = (float) (event.getX() / PhysicsConfig.PIXELS_PER_METER);
        float wy = (float) ((simulationCanvas.getHeight() - event.getY()) / PhysicsConfig.PIXELS_PER_METER);

        // --- NoPlaceZone-Check (Screen-Koords, wie bisher) ---
        List<Float> dims = PhysicsConfig.getItemSize(type);
        float width = dims != null ? dims.get(0) : 0;
        float height = dims != null ? dims.get(1) : 0;
        if (isInNoPlaceZone(event.getX(), event.getY(), width, height)) {
            System.out.println("[LevelController] Cannot move into NoPlaceZone.");
            event.setDropCompleted(false);
            return;
        }

        // --- Kollision / Platzprüfung (Body ausklammern) ---
        if (simulationModel.isSpaceUsedByOtherObject(wx, wy, type, body)) {
            System.out.println("[LevelController] Space occupied at (" + wx + "," + wy + ").");
            event.setDropCompleted(false);
            return;
        }

        // --- ID sichern ---
        String id;
        Object ud = body.getUserData();
        if (ud instanceof PhysicsFactory.ItemInfo) {
            id = ((PhysicsFactory.ItemInfo) ud).getId();
        } else {
            id = String.valueOf(ud);
        }

        // --- Snapshot vorher (Grad!) ---
        Vec2 oldPos = body.getPosition();
        double oldDeg = Math.toDegrees(body.getAngle());
        Item before = new Item(type, oldPos.x, oldPos.y, oldDeg, id);

        // --- Physikalisch verschieben, Winkel unverändert ---
        simulationModel.moveBody(body, wx, wy, body.getAngle());

        // --- Snapshot nachher (Grad!) ---
        double newDeg = Math.toDegrees(body.getAngle());
        Item after = new Item(type, wx, wy, newDeg, id);

        // --- Level-Modell IN-PLACE updaten (ID-basiert) ---
        if (currentLevel != null && currentLevel.getItems() != null) {
            currentLevel.getItems().stream()
                    .filter(it -> id.equals(it.getId()))
                    .findFirst()
                    .ifPresent(it -> {
                        it.setX(wx);
                        it.setY(wy);
                        it.setAngle(newDeg);
                    });
        }

        // --- Undo/Redo ---
        undoRedoController.addAction(new Action(after, before, "move"));

        // --- UI ---
        event.setDropCompleted(true);
        renderWorld();
        updateEditorButtons();
        // Level-Ansicht zeigt i.d.R. kein JSON; falls doch:
        try {
            view.updateJsonEditor(); // optional, nicht jede Level-View hat einen JSON-Editor
        } catch (Throwable t) { // NOPMD - EmptyCatchBlock: UI optional, Failure ignorierbar
            // Optionales Feature fehlt -> ignorieren (kein Fehlerpfad für Gameplay).
        }
    }


    /**
     * Handles the dropping of an inventory item during a drag-and-drop event in the level controller.
     * <p>
     * This method is responsible for managing the placement of an item dragged from the inventory
     * onto the game level. When an item is dropped, it validates the dragged data, determines
     * the item type, and attempts to place it at the drop location. If the item type is invalid
     * or there is an issue during placement, the drop action is ignored.
     *
     * @param event the {@code DragEvent} triggered by the drop action, which contains information
     *              about the drag-and-drop gesture, including the dragboard data, drop location,
     *              and associated context.
     */
    @Override
    public void handleInventoryDrop(DragEvent event) {
        if (isitSimulating) return;
        if (!event.getDragboard().hasString()) return;
        try {
            ItemType type = ItemType.valueOf(event.getDragboard().getString());
            placeItem(type, event.getX(), event.getY());
            event.setDropCompleted(true);
        } catch (IllegalArgumentException ignore) {
            throw ignore;
        }
    }

    /**
     * Initializes the LevelController by setting up required services,
     * establishing connections between the controller and sub-components,
     * and preparing the simulation environment.
     * <p>
     * This method performs the following operations:
     * 1. Instantiates a new instance of the {@code LevelService} to manage level-related operations.
     * 2. Initializes the {@code WinConditionChecker} responsible for validating win conditions.
     * 3. Configures the {@code UndoRedoController} to interface with this controller by
     * setting the simulation controller and the controller itself.
     * 4. Calls {@code initializeSimulation()} to set initial simulation settings.
     * 5. Prepares the editor controls via {@code initializeEditorControls()}.
     * 6. Sets up a simulation timer using {@code setupSimulationTimer()} to manage time-related functionality.
     */
    public void initialize() {
        levelService = new LevelService();
        winConditionChecker = new WinConditionChecker();
        undoRedoController.setSimulationController(this);
        undoRedoController.setController(this);
        initializeSimulation();
        initializeEditorControls();
        setupSimulationTimer();
    }


    /**
     * Loads a specified level by its name and performs necessary initialization for the game state.
     * This method updates the current level details, initializes allowed items, configures undo/redo,
     * and prepares the UI for the newly loaded level.
     *
     * @param levelName the name of the level to load. This parameter specifies the unique identifier
     *                  of the level that needs to be loaded and initialized.
     */
    public void loadLevel(String levelName) {
        try {
            this.currentLevelName = levelName;
            Level level = levelService.loadLevel(levelName);
            this.currentLevel = level;
            undoRedoController.setCurrentLevel(currentLevel);

            // Puffer für initiale Mengen …
            initialAllowedAmounts.clear();
            for (Item allowed : level.getAllowedItems()) {
                initialAllowedAmounts.put(allowed.getType(), allowed.getAmount());
            }

            undoRedoController.setCurrentLevel(level);

            inventoryController.initializeAllowedItemsList(level.getAllowedItems());
            // neu: direkte Weiterleitung an die InventoryView für die Tests
            initializeAllowedItemsList(level.getAllowedItems());

            createLevelItems();
        } catch (Exception e) {
            e.printStackTrace();   // ① komplette Spur in die Konsole
            throw e;               // ② Programm knallt absichtlich ab
        }

        // ── NEU: Deletion-Mode ausschalten ──
        if (dragDropManager != null) {
            dragDropManager.setDeletionMode(false);
        }
        view.setDeletionModeToggle(false);
        updateEditorButtons();

    }

    /**
     * Initializes the allowed items list for the inventory system in the current level context.
     * <p>
     * This method retrieves the list of allowed items from the current level and uses it to configure
     * the inventory by delegating the initialization process to the inventory controller.
     * <p>
     * Prerequisite: {@code currentLevel} must not be null before this method is invoked.
     */
    void initializeAllowedItemsList() {
        // currentLevel muss vorher nicht-null sein
        inventoryController.initializeAllowedItemsList(currentLevel.getAllowedItems());
    }


    /**
     * Generates and initializes the necessary items for the current game level.
     * <p>
     * This method iterates through all items in the current level's item list and creates
     * their corresponding physics representations. For each item, it computes the position
     * and orientation based on the physics configuration and the dimensions of the simulation
     * canvas. The logic ensures that items are properly placed and oriented within the physics
     * simulation.
     * <p>
     * The creation process involves:
     * - Converting the item's position from level coordinates into physics simulation coordinates
     * using the defined pixels-per-meter ratio.
     * - Adjusting the y-coordinate to account for the canvas height, ensuring proper placement.
     * - Creating the physics representation for each item using attributes like position,
     * angle, type, and ID.
     */
    void createLevelItems() {
        for (Item item : currentLevel.getItems()) {
            createPhysicsItem(
                    item.getX() * PhysicsConfig.PIXELS_PER_METER,
                    simulationCanvas.getHeight() - (item.getY() * PhysicsConfig.PIXELS_PER_METER),
                    item.getAngle(), item.getType(), item.getId(), false);
        }
    }

    /**
     * Toggles the current simulation state between running and stopped. When the simulation
     * starts, the simulation loop is activated, appropriate UI elements are updated, and
     * level-specific simulation tasks are initiated. When the simulation stops, the loop
     * is halted, UI elements are restored to their default state, and the corresponding
     * simulation tasks are terminated.
     * <p>
     * The method performs the following operations:
     * - Flips the current simulation state (running/stopped).
     * - Updates the simulation button text to indicate the current state ("Simulation läuft..."
     * when running, "Simulate" when stopped).
     * - Disables the simulation button and control elements while the simulation is running.
     * - Enables the simulation button and control elements when the simulation stops.
     * - Invokes {@code startLevelSimulation()} when the simulation starts, initiating any level-specific logic.
     * - Invokes {@code stopLevelSimulation()} when the simulation stops, cleaning up the simulation environment.
     */
    @Override
    public void toggleSimulation() {
        isitSimulating = !isitSimulating;
        if (isitSimulating) {
            gameLoop.start();
            view.updateSimulationButtonText("Simulation läuft...");
            view.setSimulateButtonEnabled(false); // Button sperren
        } else {
            gameLoop.stop();
            view.updateSimulationButtonText(simu);
            view.setSimulateButtonEnabled(true); // Button wieder aktivieren
        }
        view.setControlsEnabled(!isitSimulating);

        if (isitSimulating) {
            startLevelSimulation();
        } else {
            stopLevelSimulation();
        }
    }

    /**
     * Starts the simulation for the current level by initializing key state variables,
     * recording the initial state of mutable items, and enabling critical simulation processes.
     * <p>
     * This method performs the following tasks:
     * - Records the simulation start time by capturing the current system time in milliseconds.
     * - Resets the rest state timer.
     * - Creates a snapshot of mutable items in the simulation's physics world.
     * These items are identified by their mutability property, position, angle, and user-defined data.
     * - Initiates and starts the main simulation game loop and associated animation timer.
     * - Disables user interaction controls to ensure they do not interfere with the active simulation.
     * <p>
     * It assumes that the simulation model and view have been properly initialized before invocation.
     */
    void startLevelSimulation() {
        simulationStartTime = System.currentTimeMillis();
        restStartTime = null;
        savedMutableItems = new ArrayList<>();
        for (Body b = simulationModel.getWorld().getBodyList(); b != null; b = b.getNext()) {
            if (PhysicsFactory.isMutable(b)) {
                Vec2 p = b.getPosition();
                savedMutableItems.add(new Item(PhysicsFactory.getItemType(b), p.x, p.y, Math.toDegrees(b.getAngle()), b.getUserData().toString()));
            }
        }
        gameLoop.start();
        timerAnimation.start();
        view.setControlsEnabled(false);
    }

    /**
     * Stops the simulation of the current game level.
     * <p>
     * This method performs the following actions:
     * - Updates the text of the simulation button to indicate "Simulate".
     * - Stops the game loop to halt ongoing simulation processes.
     * - Stops the timer animation associated with the simulation.
     * - Re-enables the user interface controls, allowing user interactions.
     * - Re-enables the simulate button for starting the simulation again.
     */
    void stopLevelSimulation() {
        view.updateSimulationButtonText(simu);
        gameLoop.stop();
        timerAnimation.stop();
        view.setControlsEnabled(true);
        view.setSimulateButtonEnabled(true);
    }

    /**
     * Initializes and configures the simulation timer using an {@code AnimationTimer}.
     * The timer's {@code handle} method is executed periodically to manage
     * simulation updates and conditions.
     * <p>
     * The timer performs the following operations during each frame:
     * 1. Checks if the simulation is active; skips further execution if not.
     * 2. Updates the current simulation time.
     * 3. Evaluates whether the simulation has exceeded a timeout condition.
     * 4. Verifies if the simulation has reached a resting or idle state.
     * <p>
     * This method does not start or stop the timer but prepares it for execution.
     */
    void setupSimulationTimer() {
        timerAnimation = new AnimationTimer() {
            /**
             * Handles the periodic animation updates for the simulation.
             * This method is invoked automatically during each frame of the {@code AnimationTimer}.
             * It includes the following operations:
             * 1. Stops execution if the simulation is not active.
             * 2. Updates the current simulation time using the {@code updateSimulationTime()} method.
             * 3. Checks if the simulation has exceeded its time limit using the {@code checkTimeoutCondition()} method.
             * 4. Evaluates whether the simulation has reached its resting state using the {@code checkRestingState()} method.
             * @param now The current time in nanoseconds, provided automatically by the {@code AnimationTimer}.
             */
            @Override
            public void handle(long now) {
                if (!isitSimulating) return;
                updateSimulationTime();
                checkTimeoutCondition();
                checkRestingState();
            }
        };
    }

    /**
     * Updates the simulation time displayed on the view. This method calculates the remaining
     * simulation time by subtracting the elapsed time since the simulation started from the
     * maximum simulation time. The remaining time is then formatted in seconds and displayed
     * on the simulation button within the view.
     */
    void updateSimulationTime() {
        long rem = Math.max(0, (MAX_SIMULATION_TIME - (System.currentTimeMillis() - simulationStartTime)) / 1000);
        view.updateSimulationButtonText("Simulation (" + rem + "s)");
    }

    /**
     * Checks if the simulation has exceeded the predefined maximum simulation time limit.
     * If the timeout condition is met, the simulation is stopped, the win condition is checked,
     * and the simulation button in the view is re-enabled to allow further actions.
     */
    void checkTimeoutCondition() {
        if (System.currentTimeMillis() - simulationStartTime >= MAX_SIMULATION_TIME) {
            stopSimulation();
            checkWinCondition(true);
            view.setSimulateButtonEnabled(true);
        }
    }

    /**
     * Evaluates the resting state of the simulation environment and performs
     * necessary actions based on the elapsed rest duration.
     * <p>
     * This method checks if the simulation world is at rest by invoking the
     * {@code isWorldAtRest} method. If the world is not at rest, it resets the
     * {@code restStartTime} to {@code null} and exits the method. If the world
     * is at rest and {@code restStartTime} has not been initialized, it sets
     * {@code restStartTime} to the current system time.
     * <p>
     * If the elapsed time since {@code restStartTime} reaches or exceeds the
     * predefined {@code REST_DURATION}, it stops the simulation by calling
     * {@code stopSimulation}, checks the win condition with
     * {@code checkWinCondition(false)}, and enables the simulate button in the
     * user interface by setting it to enabled using
     * {@code view.setSimulateButtonEnabled(true)}.
     */
    void checkRestingState() {

        if (!isWorldAtRest()) {
            restStartTime = null;
            return;
        }
        if (restStartTime == null) {
            restStartTime = System.currentTimeMillis();
            return;
        }
        if (System.currentTimeMillis() - restStartTime >= REST_DURATION) {
            stopSimulation();
            checkWinCondition(false);
            view.setSimulateButtonEnabled(true);
        }
    }

    /**
     * Stops the simulation process and updates the simulation state.
     * <p>
     * This method overrides the superclass's stopSimulation method to provide
     * additional functionality, such as halting the associated animation timer
     * and updating the user interface text on the simulation button to reflect
     * the stopped state.
     * <p>
     * The method ensures that the animation timer halts its operation and that
     * the view is notified to modify the simulation button text for a consistent
     * user experience.
     */
    @Override
    protected void stopSimulation() {
        super.stopSimulation();
        timerAnimation.stop();
        view.updateSimulationButtonText(simu);
    }

    /**
     * Checks and handles the win condition for the current level of the simulation.
     * It evaluates the win condition based on the current state of the world
     * and the specified timeout status. After handling the win condition,
     * it resets the simulation state.
     *
     * @param isTimeout a boolean flag indicating whether the win condition check
     *                  is triggered by a timeout.
     */
    void checkWinCondition(boolean isTimeout) {
        winConditionChecker.checkAndHandleWinCondition(simulationModel.getWorld(), currentLevel, isTimeout);
        resetSimulation();
    }

    /**
     * Resets the simulation environment to its initial state.
     * <p>
     * This method performs the following steps:
     * 1. Stops the current simulation and clears the canvas and overlays.
     * 2. Reloads the current level to restore all non-mutable items to their original state.
     * 3. Saves the original inventory amounts of allowed items.
     * 4. If mutable items were saved before the simulation, restores them to the environment:
     * - Counts how many items per type need to be restored.
     * - Recreates all mutable items and renders them in the world.
     * - Adjusts the inventory counts of allowed items based on the restored mutable items.
     * - Clears the list of saved mutable items.
     * 5. If no mutable items need restoration, resets the inventory to the original amounts.
     * 6. Reinitializes the user interface by setting up the allowed items list, updating editor buttons,
     * disabling deletion mode, enabling the simulation button, and resetting the undo/redo history.
     * 7. Re-renders the world and updates UI components such as undo/redo buttons.
     */
    @SuppressWarnings({"PMD.NcssCount", "PMD.CyclomaticComplexity"})
    @Override
    public void resetSimulation() { // NOPMD - NcssCount - CyclomaticComplexity: Mehrschritt-Reset (Stop, Reload, Restore, UI) bewusst linear für Nachvollziehbarkeit
        try {// 1) Simulation stoppen und Canvas/Overlays leeren
            stopSimulation();
            initializeWorld();
            dragLayer.getChildren().clear();

            // 2) Level komplett neu laden (darin sind nur die fixen, non-mutable Items)
            currentLevel.getItems().clear();
            loadLevel(currentLevelName);

            // 3) Ursprüngliche Bestände merken
            Map<ItemType, Integer> originalAmounts = new HashMap<>();
            for (Item allowedItem : currentLevel.getAllowedItems()) {
                originalAmounts.put(allowedItem.getType(), allowedItem.getAmount());
            }

            // 4) Falls wir vor der Simulation mutable Items gespeichert haben, diese zurücklegen
            if (savedMutableItems != null && !savedMutableItems.isEmpty()) {
                // 4a) Zähle, wie viele Items pro Typ wiederhergestellt werden
                Map<ItemType, Integer> placedCounts = new HashMap<>();
                for (Item item : savedMutableItems) {
                    placedCounts.merge(item.getType(), 1, Integer::sum);
                }

                // 4b) Alle savedMutableItems wieder anlegen
                for (Item mutableItem : savedMutableItems) {
                    Body body = simulationModel.createBody(
                            mutableItem.getX(),
                            mutableItem.getY(),
                            mutableItem.getAngle(),
                            mutableItem.getType(),
                            mutableItem.getId(),
                            true  // mutable
                    );
                    createBodyWithOverlay(body);
                }
                renderWorld();

                // 4c) Inventar-Counts an die Original-Mengen minus platzierte mutables anpassen
                for (Item allowedItem : currentLevel.getAllowedItems()) {
                    ItemType type = allowedItem.getType();
                    int orig = originalAmounts.getOrDefault(type, 0);
                    int placed = placedCounts.getOrDefault(type, 0);
                    allowedItem.setAmount(orig - placed);
                }

                // 4d) Liste zurücksetzen
                savedMutableItems.clear();
            } else {
                // 5) Kein mutable-Restore nötig → Inventar auf Original-Mengen zurücksetzen
                for (Item allowedItem : currentLevel.getAllowedItems()) {
                    ItemType type = allowedItem.getType();
                    allowedItem.setAmount(originalAmounts.getOrDefault(type, 0));
                }
            }

            // 6) UI/Initalisierung aufrufen
            initializeAllowedItemsList();
            updateEditorButtons();
            view.setDeletionModeToggle(false);
            if (dragDropManager != null) {
                dragDropManager.setDeletionMode(false);
            }
            view.setSimulateButtonEnabled(true);

            // Undo/Redo-Historie komplett zurücksetzen ───
            actions.clear();
            actions.add(new Action(null, "init"));
            undoRedoController.setActions(actions);
            undoRedoController.setPointer(actions.size());
            //Buttons gleich neu rendern
            view.updateUndoRedoButtons(false, false);

            // Noch einmal rendern
            renderWorld();
        } catch (RuntimeException e) {
            return;
        }
    }

    /**
     * Updates the user interface and inventory after an undo or redo action.
     * This method recalculates the allowed amounts for each item type in the inventory,
     * ensuring they are consistent with the current state of the level.
     * <p>
     * The method performs the following steps:
     * 1. Initializes editor controls and re-renders the world, including buttons.
     * 2. Iterates over each allowed item in the inventory and calculates the remaining allowed quantity
     * based on the initial allowed amounts and the number of mutable items currently placed in the level.
     * 3. Ensures that the allowed amounts do not drop below zero.
     * 4. Updates the inventory controller with the recalculated allowed amounts for each item type.
     */
    public void updateUIAfterUndoRedo() {
        super.initializeEditorControls();
        super.renderWorld(); // rendert Welt & Buttons

        // Gehe jeden ItemType durch und berechne neuen Bestand:
        for (Item invItem : inventoryController.getCurrentAllowedItems()) {
            ItemType type = invItem.getType();
            int original = initialAllowedAmounts.getOrDefault(type, 0);

            // Zähle nur die dynamisch platzierbaren (mutable) Items dieses Typs:
            long placedCount = currentLevel.getItems().stream()
                    .filter(i -> i.getType() == type && i.isMutable())
                    .count();

            int newAmount = original - (int) placedCount;
            // Nie unter 0 gehen:
            if (newAmount < 0) {
                newAmount = 0;
            }

            inventoryController.updateAllowedItemAmount(
                    type,
                    newAmount,
                    inventoryController.getCurrentAllowedItems()
            );
        }
    }

    /**
     * Handles the placement of items on the screen when the mouse is clicked.
     * Checks the selected item type from the inventory and places it at the location
     * specified by the mouse event, if conditions are met.
     *
     * @param e the MouseEvent triggering this method, containing information about the
     *          mouse click, such as its position and button used
     */
    @Override
    public void onPlace(MouseEvent e) {
        if (isitSimulating || e.getButton() != MouseButton.PRIMARY) return;
        ItemType selectedType = inventoryController.getSelectedItemType();
        if (selectedType == null) {
            System.out.println("[LevelController] onPlace: Kein Objekttyp ausgewählt.");
            return;
        }
        placeItem(selectedType, e.getX(), e.getY());
    }


    /**
     * Places an item of the specified type at the given screen coordinates, while
     * adhering to inventory constraints, placement validation, and updates to the
     * level and inventory models. If placement is not possible due to restrictions
     * such as item availability, space constraints, or no-place zones, the method
     * exits without making modifications.
     *
     * @param type    The type of the item to be placed.
     * @param screenX The x-coordinate on the screen where the item should be placed.
     * @param screenY The y-coordinate on the screen where the item should be placed.
     */
    void placeItem(ItemType type, double screenX, double screenY) {

        // 1) Aktuellen Bestand holen
        int currentAmount = inventoryController.getCurrentAllowedItems().stream()
                .filter(i -> i.getType() == type)
                .findFirst().map(Item::getAmount)
                .orElse(0);
        if (currentAmount <= 0) {
            System.out.println("[LevelController] placeItem: Kein Bestand für " + type);
            return;
        }

        // 2) Platz prüfen (Screen→Physics)
        Vec2 phys = CoordinateConverter.screenToPhysicsCoordinates(
                screenX, screenY, simulationCanvas.getHeight());
        if (simulationModel.isSpaceUsedByOtherObject(phys.x, phys.y, type, null)) {
            System.out.println("[LevelController] placeItem: Platz belegt bei (" + phys.x + "," + phys.y + ")");
            return;
        }

        // 3) No-Place-Zone check
        List<Float> dims = PhysicsConfig.getItemSize(type);
        if (isInNoPlaceZone(screenX, screenY, dims.get(0), dims.get(1))) {
            System.out.println("[LevelController] placeItem: NoPlaceZone verhindert Platzierung");
            return;
        }

        // 4) Physics-Item und Overlay anlegen
        String itemId = "dynamic_" + System.currentTimeMillis() + "_" + Math.random();
        createPhysicsItem(screenX, screenY, 0, type, itemId, true);

        // 5) Level-Model aktualisieren
        Item placed = new Item(type, phys.x, phys.y, 0, itemId);
        currentLevel.addItem(placed);

        // 6) Inventory aktualisieren
        inventoryController.updateAllowedItemAmount(
                type, currentAmount - 1, inventoryController.getCurrentAllowedItems());

        // 7) Undo/Redo-Eintrag
        undoRedoController.addAction(new Action(
                placed, "place", type, currentAmount, currentAmount - 1));

        // 8) UI updaten
        renderWorld();
        updateEditorButtons();
    }

    /**
     * Handles the deletion of a physics object when triggered by a mouse event.
     * This method updates the state of various components such as the inventory,
     * undo/redo controller, and the physical simulation. It ensures that the
     * object is removed from the level, and the system's state is consistently
     * updated to reflect the deletion.
     *
     * @param e The MouseEvent that triggered the deletion action. It provides
     *          information about the location and context of the user interaction.
     */
    @Override
    public void onDelete(MouseEvent e) {
        if (isitSimulating) return;

        if (simulationCanvas == null) return;

        // 1) Körper finden
        Vec2 wp = CoordinateConverter.screenToPhysicsCoordinates(
                e.getX(), e.getY(), simulationCanvas.getHeight()
        );
        Body b = findBodyAtPoint(wp);
        if (b == null || !PhysicsFactory.isMutable(b)) return;

        // 2) Item-Daten auslesen
        String id = b.getUserData().toString();
        ItemType type = PhysicsFactory.getItemType(b);

        // 3) Alter Bestand aus InventoryController
        int currentAmount = inventoryController.getCurrentAllowedItems().stream()
                .filter(it -> it.getType() == type)
                .findFirst()
                .map(Item::getAmount)
                .orElse(0);

        // 4) Item aus LevelModel entfernen
        currentLevel.getItems().removeIf(item -> id.equals(item.getId()));

        // 5) Undo-Action anlegen (remove → dann beim Undo +1 Bestand)
        Item deleted = new Item(type, b.getPosition().x, b.getPosition().y, b.getAngle(), id);
        Action action = new Action(
                deleted,
                "remove",
                type,
                currentAmount,
                currentAmount + 1
        );
        undoRedoController.addAction(action);

        // 6) Physikalisches Item entfernen
        removePhysicsItem(wp.x, wp.y);

        // 7) InventoryController updaten
        inventoryController.updateAllowedItemAmount(
                type,
                currentAmount + 1,
                inventoryController.getCurrentAllowedItems()
        );

        // 8) Buttons updaten
        updateEditorButtons();
    }

    @Override
    protected void onRotate(MouseEvent e) {
        if (isSimulating()) return;

        Vec2 wp = CoordinateConverter.screenToPhysicsCoordinates(e.getX(), e.getY(), simulationCanvas.getHeight());
        Body b = findBodyAtPoint(wp);
        if (b == null || !PhysicsFactory.isMutable(b)) return;

        ItemType type = PhysicsFactory.getItemType(b);

        // ID
        Object ud = b.getUserData();
        String id;
        if (ud instanceof PhysicsFactory.ItemInfo) {
            id = ((PhysicsFactory.ItemInfo) ud).getId();
        } else {
            id = ud != null ? ud.toString() : null;
        }

        Vec2 pos = b.getPosition();
        double oldDeg = Math.toDegrees(b.getAngle());
        double newDeg = normDeg(oldDeg + 22.5);

        // Physik
        simulationModel.moveBody(b, pos.x, pos.y, (float) Math.toRadians(newDeg));

        // Undo/Redo
        Item before = new Item(type, pos.x, pos.y, oldDeg, id);
        Item after = new Item(type, pos.x, pos.y, newDeg, id);
        undoRedoController.addAction(new Action(after, before, "move"));

        // Modell in-place
        if (currentLevel != null && id != null) {
            currentLevel.getItems().stream()
                    .filter(it -> id.equals(it.getId()))
                    .findFirst()
                    .ifPresent(it -> it.setAngle(newDeg));
        }

        updateEditorButtons();
        view.updateJsonEditor();
        renderWorld();
    }


    /**
     * Liefert den Namen des aktuell geladenen Levels.
     */
    public String getCurrentLevelName() {
        return currentLevelName;
    }

    /**
     * Für die Tests: leitet direkt an die rohe InventoryView weiter
     * (anstatt über den InventoryController).
     */
    public void initializeAllowedItemsList(List<Item> items) {
        inventoryView.initializeAllowedItemsList(items);
    }

}
