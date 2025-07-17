package mm.controller;

import javafx.animation.AnimationTimer;
import javafx.scene.Cursor;
import javafx.scene.canvas.Canvas;
import javafx.scene.input.DragEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Pane;
import mm.config.GameConfig;
import mm.config.PhysicsConfig;
import mm.model.*;
import mm.service.CoordinateConverter;
import mm.service.PhysicsFactory;
import mm.view.SimulationView;
import mm.view.renderer.GridRenderer;
import mm.view.renderer.PhysicsRenderer;
import mm.view.renderer.TransparentOverlay;
import org.jbox2d.common.Vec2;
import org.jbox2d.dynamics.Body;

import java.util.ArrayList;
import java.util.List;

import static mm.config.PhysicsConfig.PIXELS_PER_METER;

/**
 * The SimulationController class manages the simulation environment, its interaction
 * components, and the control logic for items within the simulation. This includes
 * handling events, initializing simulation elements, and managing the undo/redo feature
 * for user actions.
 * <p>
 * The class provides methods to initialize the simulation, update item states, handle
 * user interactions like drag-and-drop events, and toggle simulation modes. It also
 * manages physics simulation and graphical rendering of the simulation world.
 * <p>
 * Subclasses need to provide specific implementations for abstract methods related
 * to inventory and object manipulation, as well as undo/redo operations.
 */
@SuppressWarnings({
        "PMD.TooManyFields",                 // Basisklasse bündelt viele Subsysteme
        "PMD.TooManyMethods",                // Template-Klasse mit vielen Hooks
        "PMD.CyclomaticComplexity",          // UI-/Physik-Kaskaden
        "PMD.AvoidFieldNameMatchingTypeName",// Feld-Name = Klassen-Name
        "PMD.AvoidFieldNameMatchingMethodName", // Feld isSimulating vs. Methode
        "PMD.ExcessiveParameterList",        // bewusst - siehe Factory-Aufrufe
        "PMD.UnusedLocalVariable"            // deliberate No-Op-Variablen entfernt
})
public abstract class SimulationController {
    /**
     * Represents the view implementation used by the SimulationController to interact with
     * the user interface. This variable facilitates communication between the controller and
     * the user interface through the SimulationView interface.
     * <p>
     * The view provides access to UI components such as the simulation canvas and drag layer,
     * and allows updating state and user interface elements like simulation buttons, undo/redo
     * controls, and dialogs for target selection or error handling.
     * <p>
     * This dependency enables the SimulationController to control the simulation interface
     * without directly coupling to specific UI implementations, adhering to the Model-View-Controller
     * (MVC) design pattern.
     */
    protected SimulationView view;
    /**
     * Die Instanz von SimulationModel repräsentiert das Modell, das die Interaktion mit der
     * JBox2D-Physik-Engine abwickelt. Sie stellt die Grundlage der Simulation dar und ermöglicht die
     * Verwaltung physikalischer Objekte sowie die Durchführung von Simulationsschritten. Das Modell
     * kapselt die eigentlichen Implementierungsdetails der Physik-Engine und stellt Methoden zur
     * Verfügung, um die Simulation zu steuern und anzupassen.
     * <p>
     * Das Feld wird in der SimulationController-Klasse verwendet, um die Kopplung zwischen
     * Controller-Logik und der simulierten physikalischen Welt zu ermöglichen.
     */
    protected SimulationModel simulationModel;
    /**
     * Indicates whether the simulation is currently running or not.
     * This flag controls the simulation state within the {@code SimulationController}.
     * It is used to determine if simulation-related operations should proceed or be halted.
     * The value is {@code true} when the simulation is actively running, and {@code false} otherwise.
     */
    protected boolean isitSimulating = false;
    /**
     * The gameLoop is an {@code AnimationTimer} responsible for driving the main update loop
     * in the simulation. It continuously updates the simulation state, processes game physics,
     * and renders the visual components.
     * <p>
     * This timer runs as long as the simulation is active, ensuring proper synchronization
     * of updates and rendering at the target frame rate.
     * <p>
     * Typical responsibilities handled by the gameLoop include:
     * - Updating the simulation's physics engine.
     * - Rendering and redrawing the simulation graphics.
     * - Managing any other periodic tasks associated with the simulation cycle.
     */
    protected AnimationTimer gameLoop;
    /**
     * A renderer responsible for visualizing the physics simulation within the application.
     * It is primarily used in conjunction with the simulation environment to display
     * the current state of physical objects and their interactions on the screen.
     * This variable plays a key role during the rendering phase of the simulation loop
     * and is utilized to update the graphical representation of the system's physics-based entities.
     * <p>
     * This field is part of the SimulationController class, which manages the overall
     * simulation process, including initialization, updates, and rendering.
     * The PhysicsRenderer ensures that the visual elements align with the state of the
     * physics world being simulated.
     * <p>
     * This field is protected, allowing access to subclasses for customization or
     * extension of the rendering behavior.
     */
    protected PhysicsRenderer physicsRenderer;
    /**
     * A protected instance of GridRenderer used to handle the rendering
     * of grid components within the application. This might involve tasks
     * such as drawing the grid on a GUI, managing grid cell properties, or
     * updating the grid display in response to user interactions or data
     * changes.
     */
    protected GridRenderer gridRenderer;
    /**
     * Manages undo and redo operations for the simulation controller.
     * This controller allows tracking and reversing actions performed within the simulation,
     * enabling the implementation of undo and redo functionality.
     * <p>
     * It is initialized as part of the simulation setup process and integrated with
     * the editor controls and drag-and-drop handling.
     * <p>
     * Its primary purpose is to facilitate seamless action management in the simulation environment.
     */
    protected UndoRedoController undoRedoController = new UndoRedoController();
    /**
     * Handles drag-and-drop operations within the {@code SimulationController}.
     * Manages the {@code DragAndDropController}, which is responsible for
     * processing drag-and-drop functionality such as enabling draggable elements,
     * handling drag events, and detecting drops in the simulation environment.
     * <p>
     * This variable enables the interaction between draggable components and the
     * simulation logic, supported by functionalities like drop validation and
     * deletion mode.
     */
    protected DragAndDropController dragDropManager;
    /**
     * A list that holds all the actions performed within the simulation. Each action
     * represents a specific operation, such as placing, removing, rotating, or moving an item,
     * within the simulation environment.
     */
    protected List<Action> actions = new ArrayList<>();

    /**
     * The canvas element used for rendering the simulation.
     * Provides a drawable area for visual elements of the simulation, such as objects,
     * overlays, and animations. This canvas is integrated with the physics rendering
     * process and supports user interaction features like drag-and-drop and clicks.
     * <p>
     * This variable is primarily utilized within the {@code SimulationController} class
     * for managing and visualizing the simulation's graphical elements.
     */
    // Geschützte Instanzvariablen für Tests
    protected Canvas simulationCanvas;
    /**
     * A protected Pane used as the drag layer for managing drag-and-drop
     * operations and visual overlays during interactions within the simulation.
     * This layer is typically responsible for handling visual feedback such as
     * object previews or drag indicators, and it operates as a separate overlay
     * on top of the main simulation canvas.
     */
    protected Pane dragLayer;
    protected SimulationController simulationController; // NOPMD - PMD.AvoidFieldNameMatchingTypeName: Legacy-Backref; von Subklassen & Tests genutzt.

    /**
     * Represents the last time an update occurred.
     * The value is stored as a timestamp in milliseconds
     * since the epoch (January 1, 1970, 00:00:00 GMT).
     * Initialized to 0 by default.
     */
    private long lastUpdateTime = 0;
    /**
     * Represents the target time allocated for each frame in the simulation.
     * This value is derived from {@code GameConfig.TARGET_TIME_PER_FRAME} and
     * is used to maintain a consistent frame rate, as defined by the target frames per second (FPS) in the game configuration.
     * A higher FPS results in a lower target time per frame to achieve smoother simulation.
     */
    private static final double TARGET_TIME_PER_FRAME = GameConfig.TARGET_TIME_PER_FRAME;

    /**
     * Indicates whether the simulation is currently running.
     *
     * @return true if the simulation is running, false otherwise.
     */
    /**
     * Legacy-Flag, das in einigen Subklassen direkt abgefragt wird (z.B. LevelController).
     * Der "offizielle" Status ist {@link #isitSimulating} + {@link #isSimulating()} Getter.
     * Nicht entfernen, um bestehende Tests/Reflexion nicht zu brechen.
     */
    // NOPMD - PMD.AvoidFieldNameMatchingMethodName (bewusste Legacy-Beibehaltung)
    protected boolean isSimulating = false;

    /**
     * Handles the event when an object is placed in the simulation canvas.
     *
     * @param e The MouseEvent that triggers the placement action, containing
     *          information about the mouse position and state during the event.
     */
    public abstract void onPlace(MouseEvent e);

    /**
     * Normalizes the given angle in degrees to a value within the range [0, 360).
     *
     * @param deg the angle in degrees to be normalized
     * @return the normalized angle in degrees within the range [0, 360)
     */
    protected static double normDeg(double deg) {
        double n = deg % 360.0;
        if (n < 0) n += 360.0;
        return n;
    }

    // --- PATCH: SimulationController -------------------------------------------------

    /**
     * Sucht einen Body anhand seiner Item-ID (UserData).
     * Unterstützt sowohl PhysicsFactory.ItemInfo als auch einfache String-UserData.
     */
    protected Body findBodyById(String id) {
        if (id == null || simulationModel == null || simulationModel.getWorld() == null) return null;
        for (Body b = simulationModel.getWorld().getBodyList(); b != null; b = b.getNext()) {
            Object ud = b.getUserData();
            if (ud instanceof PhysicsFactory.ItemInfo) {
                if (id.equals(((PhysicsFactory.ItemInfo) ud).getId())) {
                    return b;
                }
            } else if (ud != null && id.equals(ud.toString())) {
                return b;
            }
        }
        return null;
    }


    /**
     * Moves a body identified by its ID to the specified coordinates with a given rotation angle.
     *
     * @param id       the unique identifier of the body to be moved
     * @param x        the new x-coordinate to move the body to
     * @param y        the new y-coordinate to move the body to
     * @param angleDeg the new rotation angle in degrees to apply to the body
     */
    public void moveBodyById(String id, float x, float y, double angleDeg) {
        Body b = findBodyById(id);
        if (b == null) return;
        simulationModel.moveBody(b, x, y, (float) Math.toRadians(angleDeg));
        renderWorld();
    }

    /**
     * Sets the simulation view for the simulation controller. This method establishes
     * the connection between the controller and the view, enabling the controller to
     * interact with the graphical components of the simulation.
     *
     * @param view The simulation view to be associated with the controller.
     */
    public void setView(SimulationView view) {
        this.view = view;
        this.simulationCanvas = view.getSimulationCanvas();
        this.dragLayer = view.getDragLayer();
    }

    /**
     * Updates the allowed amount of a specific item type in the simulation.
     * This method can be overridden by specific controllers (e.g., Level or Sandbox controllers)
     * to implement custom logic for updating item restrictions.
     *
     * @param type      The type of item whose allowed amount is being updated.
     * @param newAmount The new allowed amount for the specified item type.
     */
    /**
     * Basishook: tut absichtlich nichts. Subklassen überschreiben bei Bedarf.
     *
     * @param type      ignoriert
     * @param newAmount ignoriert
     */
    public void updateAllowedItemAmount(ItemType type, int newAmount) { // NOPMD - PMD.UnusedFormalParameter (Absicht: Hook)
        // no-op
    }

    /**
     * Initializes the simulation by setting up necessary components and configurations.
     * This method is responsible for preparing the simulation framework, including:
     * setting up the canvas, configuring event handlers, initializing undo/redo functionality,
     * initializing the physical simulation world, starting the physics simulation loop,
     * and rendering the initial state of the world.
     * <p>
     * The execution order includes:
     * 1. Setting up the canvas dimensions and layers.
     * 2. Configuring mouse and drag-and-drop event handlers for interaction.
     * 3. Preparing undo/redo actions and updating the editor buttons.
     * 4. Initializing the world with physics simulation, grid and physics renderers,
     * and necessary drag-and-drop functionality.
     * 5. Configuring and starting the physics simulation loop.
     * 6. Rendering the grid and other physical bodies to visualize the initial state.
     * <p>
     * Logging is performed at the start and end of the method execution to help with debugging and tracing.
     */
    protected void initializeSimulation() {
        setupCanvas();
        setupEventHandlers();
        setupUndoRedo();
        initializeWorld();
        setupPhysicsSimulationLoop();
        renderWorld();
    }

    /**
     * Configures the properties of the simulation canvas and dragLayer.
     * This method ensures that the canvas and drag layer dimensions are set
     * in alignment with the predefined constants in {@code PhysicsConfig}.
     * <p>
     * If either the {@code simulationCanvas} or {@code dragLayer} is null,
     * a warning message is logged, and the method exits without applying
     * any changes.
     * <p>
     * The method adjusts the dimensions of the simulation canvas and drag layer
     * as follows:
     * - Sets the canvas width and height to {@code PhysicsConfig.CANVAS_WIDTH}
     * and {@code PhysicsConfig.CANVAS_HEIGHT}.
     * - Configures the drag layer's maximum size and preferred size to match
     * the canvas dimensions.
     */
    private void setupCanvas() {
        if (simulationCanvas == null || dragLayer == null) {
            return;
        }
        simulationCanvas.setWidth(PhysicsConfig.CANVAS_WIDTH);
        simulationCanvas.setHeight(PhysicsConfig.CANVAS_HEIGHT);
        dragLayer.setMaxSize(PhysicsConfig.CANVAS_WIDTH, PhysicsConfig.CANVAS_HEIGHT);
        dragLayer.setPrefSize(PhysicsConfig.CANVAS_WIDTH, PhysicsConfig.CANVAS_HEIGHT);
    }

    /**
     * Sets up event handlers for mouse and drag-and-drop interactions on the simulation canvas
     * and drag layer. This method ensures that relevant mouse events and drag-and-drop operations
     * are properly handled by the corresponding methods.
     * <p>
     * The following events are configured:
     * - Mouse clicks on the drag layer invoke {@link #handleCanvasClick(MouseEvent)}.
     * - Mouse clicks on the simulation canvas invoke {@link #handleCanvasClick(MouseEvent)}.
     * - Drag-over events on both the simulation canvas and drag layer invoke {@link #handleDragOver(DragEvent)}.
     * - Drag-dropped events on both the simulation canvas and drag layer invoke {@link #handleDragDropped(DragEvent)}.
     * <p>
     * If either the simulation canvas or drag layer is null, a warning message is logged and
     * the method terminates without setting up handlers.
     */
    private void setupEventHandlers() {
        if (simulationCanvas == null || dragLayer == null) {
            return;
        }
        dragLayer.addEventFilter(MouseEvent.MOUSE_CLICKED, event -> {
            handleCanvasClick(event);
            event.consume();
        });
        simulationCanvas.setOnMouseClicked(this::handleCanvasClick);
        dragLayer.setOnMouseClicked(this::handleCanvasClick);
        simulationCanvas.setOnDragOver(this::handleDragOver);
        simulationCanvas.setOnDragDropped(this::handleDragDropped);
        dragLayer.setOnDragOver(this::handleDragOver);
        dragLayer.setOnDragDropped(this::handleDragDropped);
    }

    /**
     * Configures the undo/redo functionality for the simulation controller.
     * This method initializes the appropriate connections between the
     * simulation controller and the undo/redo controller. It also sets up
     * the initial actions list and prepares the editor buttons for interaction.
     * <p>
     * The following tasks are performed:
     * - Links the simulation controller to the undo/redo controller.
     * - Clears and initializes the actions list with a default action.
     * - Sets the actions list and pointer in the undo/redo controller.
     * - Updates the editor buttons to reflect the initial state.
     */
    private void setupUndoRedo() {
        undoRedoController.setSimulationController(this);
        undoRedoController.setController(this);
        actions.clear();
        actions.add(new Action(null, "init"));
        undoRedoController.setActions(actions);
        undoRedoController.setPointer(actions.size());
        updateEditorButtons();
    }

    /**
     * Handles the drag-over event, allowing the application to accept and process
     * items being dragged over a target area in the simulation.
     *
     * @param event The DragEvent containing information about the drag action,
     *              such as the cursor position and available transfer modes.
     */
    public void handleDragOver(DragEvent event) {
        if (dragDropManager != null) {
            dragDropManager.handleDragOver(event);
        }
    }

    /**
     * Handles the event when a drag-and-drop operation is completed within the simulation canvas.
     * This method delegates the processing of the drop event to the dragDropManager if it is available.
     *
     * @param event The DragEvent that triggers the drop action, containing information
     *              about the source and target of the drag-and-drop operation.
     */
    public void handleDragDropped(DragEvent event) {
        if (dragDropManager != null) {
            dragDropManager.handleDragDropped(event);
        }
    }

    /**
     * Handles the dropping of an object into the simulation or graphical environment.
     * This method is invoked when a drag-and-drop action is completed, allowing
     * the necessary interaction or update to occur within the simulation.
     *
     * @param overlay the TransparentOverlay instance representing the visual element
     *                associated with the dropped object.
     * @param event   the DragEvent containing details about the drop action, such as
     *                the drag source, target, and transfer data.
     */
    public abstract void handleObjectDrop(TransparentOverlay overlay, DragEvent event);

    /**
     * Handles the drop event when an item is dragged into the inventory area.
     *
     * @param event the drag event that contains details about the dropped item,
     *              such as position and associated data.
     */
    public abstract void handleInventoryDrop(DragEvent event);


    /**
     * Liefert den aktuellen Simulationslauf-Status ...
     */
    public boolean isSimulating() { // NOPMD
        return isitSimulating;
    }


    /**
     * Initializes the editor controls by resetting the state of various UI components
     * and ensuring that editor-related buttons and options reflect the default setup.
     * This method is typically called during the setup phase of the simulation
     * to prepare the editor for user interactions.
     * <p>
     * The method performs the following actions:
     * 1. Logs the initialization of editor controls.
     * 2. Resets the Undo and Redo button states to inactive (disabled) using the view component.
     * 3. Turns off the deletion mode toggle in the view.
     * 4. Updates the editor buttons to match the initial state by calling the {@code updateEditorButtons} method.
     */
    protected void initializeEditorControls() {
        view.updateUndoRedoButtons(false, false);
        view.setDeletionModeToggle(false);
        updateEditorButtons();
    }

    /**
     * Determines whether an undo operation can be performed in the simulation.
     * This method checks the state of the undo/redo functionality and indicates
     * if there are actions available to be undone.
     *
     * @return true if there are actions that can be undone, false otherwise.
     */
    public abstract boolean canUndo();

    /**
     * Determines whether the redo operation is currently possible in the simulation.
     * This method checks if there are any actions available to redo.
     *
     * @return true if a redo operation can be performed, false otherwise.
     */
    public abstract boolean canRedo();

    /**
     * Reverts the last performed action in the simulation, effectively undoing the most recent
     * change made to the simulation state. This method is part of the undo/redo functionality
     * used to manage the simulation's editing history and restore previous states.
     * <p>
     * The implementation of this method depends on the specific controller and typically involves:
     * - Accessing the undoRedoController to identify the action to be undone.
     * - Restoring the simulation state to the point before the action was performed.
     * - Updating relevant UI components, such as editor buttons, to reflect the change.
     * <p>
     * This method is abstract and must be implemented by subclasses to define the undo logic
     * specific to their functionality and state management.
     */
    public abstract void undo();

    /**
     * Redoes the last undone action in the simulation controller, if possible.
     * <p>
     * This method is part of the undo/redo functionality. It is responsible for
     * reapplying the most recently undone action, allowing users to revert their
     * last "undo" operation and return to the subsequent state in the action history.
     * <p>
     * Implementations of this method must ensure that the action is only redone
     * if it is valid to do so, typically by checking the state of the action history
     * or undo/redo controller.
     */
    public abstract void redo();

    /**
     * Handles the event triggered when the user initiates the "back" action.
     * <p>
     * This method is typically invoked to navigate backward in the application
     * or simulation's state, such as closing a current screen, returning to a
     * previous menu, or exiting the simulation. The specific behavior upon
     * invoking this method is determined by the implementing class.
     * <p>
     * Implementations of this method should define the actions to be taken
     * when navigating back and ensure appropriate state management, such as
     * saving progress, releasing resources, or updating the view.
     */
    public abstract void onBack();

    /**
     * Toggles the deletion mode of the drag-and-drop manager and updates the related view components.
     * <p>
     * This method checks the current state of the deletion mode in the drag-and-drop manager
     * and switches it to the opposite state. It then synchronizes the deletion mode toggle in the view
     * and refreshes the editor controls to reflect the updated state.
     * <p>
     * The method performs the following steps:
     * 1. Verifies if the drag-and-drop manager is available.
     * 2. Toggles the deletion mode by retrieving its current state and applying the opposite value.
     * 3. Updates the drag-and-drop manager with the new deletion mode state.
     * 4. Notifies the view to update the deletion mode toggle UI.
     * 5. Refreshes the editor buttons to ensure the UI is consistent with the current mode.
     */
    public void toggleDeletionMode() {
        if (dragDropManager != null) {
            boolean newMode = !dragDropManager.isDeletionMode();
            dragDropManager.setDeletionMode(newMode);
            view.setDeletionModeToggle(newMode);
            updateEditorButtons();

            // Cursor umschalten je nach Löschmodus:
            boolean del = dragDropManager.isDeletionMode();
            Cursor c = del
                    // Du kannst hier jeden beliebigen Cursor nehmen, z.B. Cursor.CROSSHAIR oder ein eigenes Icon:
                    ? Cursor.CROSSHAIR
                    : Cursor.DEFAULT;

            // Sowohl das Canvas als auch die Overlay‑Ebene
            view.getSimulationCanvas().setCursor(c);
            view.getDragLayer().setCursor(c);
        }
    }

    /**
     * Initializes the physical simulation world and related components for rendering and interaction.
     * <p>
     * This method is responsible for setting up the core components of the simulation world by:
     * - Creating and initializing the {@code SimulationModelImpl} with predefined physics configurations.
     * - Initializing rendering components such as {@code GridRenderer} and {@code PhysicsRenderer}
     * for visualizing the simulation grid and physical objects.
     * - Setting up a drag-and-drop manager to enable interactive object manipulation within the simulation canvas.
     * - Creating the simulation ground as part of the initial setup.
     * <p>
     * The method prepares the simulation space so that it is ready for further user interaction
     * such as adding objects, running the simulation, or modifying the environment.
     */
    protected void initializeWorld() {
        simulationModel = new SimulationModelImpl();
        simulationModel.initializeWorld(PhysicsConfig.GRAVITY);
        gridRenderer = new GridRenderer(simulationCanvas.getGraphicsContext2D());
        physicsRenderer = new PhysicsRenderer(simulationCanvas.getGraphicsContext2D());
        dragDropManager = new DragAndDropController(this);
        createGround();
    }

    /**
     * Configures and initializes the game loop to manage the physics simulation process.
     * This method creates an instance of {@code AnimationTimer} that serves as the main
     * simulation loop, periodically updating physics, rendering the world, and managing
     * time-based events.
     * <p>
     * The simulation loop functions as follows:
     * - It executes periodically while the simulation is active.
     * - Handles simulation logic only if {@code isSimulating} is true.
     * - Manages time tracking using the {@code lastUpdateTime} variable to calculate elapsed time
     * between frames.
     * - Ensures a maximum of three physics update steps per frame to maintain performance.
     * - Updates entities in the simulation using {@code updateBalloons()} and {@code updatePhysics()}.
     * - Renders the updated simulation state using {@code renderWorld()}.
     * <p>
     * This method also ensures the loop properly handles initialization and prevents
     * processing when the simulation is not active.
     */
    private void setupPhysicsSimulationLoop() {
        gameLoop = new AnimationTimer() {
            @Override
            public void handle(long now) {
                if (!isitSimulating) {
                    lastUpdateTime = 0;
                    return;
                }
                if (lastUpdateTime == 0) {
                    lastUpdateTime = now;
                    return;
                }
                double elapsed = now - lastUpdateTime;
                if (elapsed >= TARGET_TIME_PER_FRAME) {
                    int steps = Math.min((int) (elapsed / TARGET_TIME_PER_FRAME), 3);
                    for (int i = 0; i < steps; i++) {
                        updateBalloons();
                        updatePhysics();
                    }
                    renderWorld();
                    lastUpdateTime = now;
                }
            }
        };
    }

    /**
     * Updates all balloon objects in the simulation by applying a specific force to them.
     * <p>
     * This method iterates through all physics bodies in the simulation world and attempts
     * to identify those of type {@code ItemType.BALLOON}. For each balloon found, a force
     * is applied to mimic the behavior of a floating balloon within the simulation.
     * <p>
     * The balloons are identified using the {@code PhysicsFactory.getItemType(body)} method,
     * which checks the item type of each body in the physics world. Once identified, the
     * {@code simulationModel.applyBalloonForce(body)} method is called to apply the
     * necessary force on the balloon body.
     * <p>
     * This method operates on the list of physics bodies retrieved from the simulation
     * world's body list and ensures sequential evaluation of all present bodies.
     */
    void updateBalloons() {
        Body body = simulationModel.getWorld().getBodyList();
        while (body != null) {
            if (PhysicsFactory.getItemType(body) == ItemType.BALLOON) {
                simulationModel.applyBalloonForce(body);
            }
            body = body.getNext();
        }
    }

    /**
     * Updates the physics simulation by advancing the simulation world by one step.
     * This method uses the physical simulation model to perform a single step of
     * the simulation with predefined parameters for time step, velocity iterations,
     * and position iterations, as configured in the {@link PhysicsConfig}.
     * <p>
     * Logging is performed to indicate when the physics update process is initiated.
     * The step process contributes to the ongoing simulation of physical interactions
     * and updates the state of entities within the simulation world.
     * <p>
     * The method relies on the {@code simulationModel} instance and directly invokes
     * its {@code stepWorld} method with specific simulation parameters:
     * - {@code PHYSICS_STEP}: defines the size of the time step for advancing the simulation.
     * - {@code VELOCITY_ITERATIONS}: sets the number of iterations for velocity resolution.
     * - {@code POSITION_ITERATIONS}: sets the number of iterations for position resolution.
     */
    void updatePhysics() {
        simulationModel.stepWorld(
                PhysicsConfig.PHYSICS_STEP,
                PhysicsConfig.VELOCITY_ITERATIONS,
                PhysicsConfig.POSITION_ITERATIONS
        );
    }

    /**
     * Creates the ground in the simulation environment.
     * This method initializes a ground object in the physical world using the dimensions
     * of the simulation canvas and predefined configuration values.
     * <p>
     * The ground is positioned at a fixed y-coordinate defined in {@code PhysicsConfig.GROUND_Y_POSITION}
     * and has a height specified by {@code PhysicsConfig.GROUND_HEIGHT}. The width is calculated
     * based on the current width of the simulation canvas, scaled by the {@code PIXELS_PER_METER} factor.
     * <p>
     * Logging is performed to indicate when this method is invoked.
     */
    protected void createGround() {
        float width = (float) (simulationCanvas.getWidth() / PIXELS_PER_METER);
        simulationModel.createGround(
                width / 2,
                PhysicsConfig.GROUND_Y_POSITION,
                width,
                PhysicsConfig.GROUND_HEIGHT
        );
    }

    /**
     * Renders the simulation world onto the canvas, including the grid, physics bodies, and
     * other graphical elements such as overlays and editor buttons.
     * <p>
     * This method manages the following:
     * - Renders the grid on the simulation canvas.
     * - Iterates through all the physics bodies in the world's body list and renders each body.
     * - Updates the position of graphical overlays that are associated with physics bodies.
     * - Updates editor buttons if a view is present.
     * <p>
     * This method is typically used as part of the simulation's rendering process to ensure a
     * complete and accurate representation of the current state of the simulation world.
     */
    protected void renderWorld() {
        gridRenderer.render(simulationCanvas.getWidth(), simulationCanvas.getHeight());
        Body b = simulationModel.getWorld().getBodyList();
        if (b == null) {
            return;
        }
        while (b != null) {
            physicsRenderer.render(b);
            b = b.getNext();
        }
        dragLayer.getChildren().forEach(node -> {
            if (node instanceof TransparentOverlay) {
                updateOverlayPosition((TransparentOverlay) node, ((TransparentOverlay) node).getBody());
            }
        });
        if (view != null) updateEditorButtons();
    }

    /**
     * Creates a new physics-based item in the simulation at the specified position, orientation,
     * and with the given properties.
     *
     * @param x       The x-coordinate of the item's position in the simulation canvas (screen space).
     * @param y       The y-coordinate of the item's position in the simulation canvas (screen space).
     * @param angle   The rotation angle of the item in radians.
     * @param t       The type of the item to be created, represented by an ItemType enum or class.
     * @param id      A unique identifier for the item.
     * @param mutable Specifies whether the item can be modified after creation (true for mutable, false for immutable).
     */
    @SuppressWarnings("PMD.ExcessiveParameterList") // Öffentliche API; Parameter als Value-Objekt wäre Breaking Change.
    public void createPhysicsItem(double x, double y, double angle, ItemType t, String id, boolean mutable) {
        Vec2 pos = CoordinateConverter.screenToPhysicsCoordinates(x, y, simulationCanvas.getHeight());
        Body body = simulationModel.createBody(pos.x, pos.y, angle, t, id, mutable);
        createBodyWithOverlay(body);
        renderWorld();
    }

    /**
     * Redoes a physics item by creating a new body in the simulation model and rendering it with an overlay in the world.
     *
     * @param x       The x-coordinate where the physics item is placed.
     * @param y       The y-coordinate where the physics item is placed.
     * @param angle   The rotation angle of the physics item in degrees.
     * @param t       The type of the item being created.
     * @param id      The unique identifier for the physics item.
     * @param mutable Indicates whether the physics item is mutable or not.
     */
    @SuppressWarnings("PMD.ExcessiveParameterList") // Signatur per Undo/Redo-API öffentlich; unverändert lassen.
    public void redoPhysicsItem(float x, float y, double angle, ItemType t, String id, boolean mutable) {

        Body body = simulationModel.createBody(x, y, angle, t, id, mutable);
        createBodyWithOverlay(body);
        renderWorld();
    }

    /**
     * Undo/Redo-Helfer: bewege Item FROM → TO (beide Item = Grad-Werte!).
     * Wir identifizieren den Body bevorzugt per ID; Fallback: Punkt-Test an FROM.
     */
    public void moveItem(Item from, Item to) {
        if (from == null || to == null) return;

        // 1) Body bevorzugt per ID suchen
        Body body = findBodyById(from.getId());

        // 2) Fallback: per Position
        if (body == null) {
            Vec2 point = new Vec2(from.getX(), from.getY());
            body = findBodyAtPoint(point);
        }
        if (body == null) {
            System.err.println("[SimulationController] moveItem: Body nicht gefunden (id=" + from.getId() + ").");
            return;
        }

        // 3) Zielwinkel: 'to' speichert Grad → in Radian konvertieren
        float newAngleRad = (float) Math.toRadians(to.getAngle());

        // 4) Physikalisch bewegen
        simulationModel.moveBody(body, to.getX(), to.getY(), newAngleRad);

        // 5) Welt neu zeichnen
        renderWorld();
    }


    /**
     * Toggles the simulation state between running and stopped.
     * <p>
     * When the simulation is started, this method initializes the game loop and updates the view to reflect the active state.
     * Conversely, when the simulation is stopped, the game loop is terminated and the view is updated to reflect the inactive state.
     * Additionally, this method enables or disables controls based on the simulation state.
     */
    public void toggleSimulation() {
        isitSimulating = !isitSimulating;
        if (isitSimulating) {
            gameLoop.start();
            view.updateSimulationButtonText("Stop Simulation");

        } else {
            gameLoop.stop();
            view.updateSimulationButtonText("Stop Simulation");

        }
        view.setControlsEnabled(!isitSimulating);
    }

    /**
     * Determines if the world is at rest by verifying whether any body within
     * the simulation is active based on the linear and angular velocity thresholds.
     * A body is considered active if it has a linear velocity exceeding the
     * WORLD_REST_LINEAR_THRESHOLD or an angular velocity exceeding the
     * WORLD_REST_ANGULAR_THRESHOLD, and is located within the visible simulation area.
     *
     * @return true if all bodies in the visible simulation area meet the rest conditions;
     * false otherwise.
     */
    protected boolean isWorldAtRest() {
        if (simulationModel == null) return true;
        if (simulationCanvas == null) return true;
        Body body = simulationModel.getWorld().getBodyList();
        float wMeters = (float) simulationCanvas.getWidth() / PIXELS_PER_METER;
        float hMeters = (float) simulationCanvas.getHeight() / PIXELS_PER_METER;
        while (body != null) {
            Vec2 pos = body.getPosition();
            boolean inView = pos.x >= 0 && pos.x <= wMeters && pos.y >= 0 && pos.y <= hMeters;
            if (inView && (body.getLinearVelocity().lengthSquared() > GameConfig.WORLD_REST_LINEAR_THRESHOLD || Math.abs(body.getAngularVelocity()) > GameConfig.WORLD_REST_ANGULAR_THRESHOLD)) {
                return false;
            }
            body = body.getNext();
        }
        return true;
    }

    /**
     * Checks if an object is attempting to enter a restricted area, referred to as "NoPlaceZone".
     * This method determines if there is a collision with any NoPlaceZone areas within the simulation.
     *
     * @param x      the x-coordinate of the object's position in screen space
     * @param y      the y-coordinate of the object's position in screen space
     * @param width  the width of the object attempting to enter the area
     * @param height the height of the object attempting to enter the area
     * @return true if the object collides with a NoPlaceZone, false otherwise
     */
    protected boolean isInNoPlaceZone(double x, double y, float width, float height) {
        Body body = simulationModel.getWorld().getBodyList();
        while (body != null) {
            if (PhysicsFactory.getItemType(body) == ItemType.NO_PLACE_ZONE) {
                Vec2 worldPos = CoordinateConverter.screenToPhysicsCoordinates(x, y, simulationCanvas.getHeight());
                if (checkStandardCollision(worldPos, body.getPosition(), width, height)) {
                    return true;
                }
            }
            body = body.getNext();
        }
        return false;
    }

    /**
     * Checks for a standard collision between a world position and a zone position within specified dimensions.
     *
     * @param worldPos the position in the world space to check for collision
     * @param zonePos  the position of the zone to check collision against
     * @param width    the width of the object in meters
     * @param height   the height of the object in meters
     * @return true if a collision is detected, false otherwise
     */
    boolean checkStandardCollision(Vec2 worldPos, Vec2 zonePos, float width, float height) {
        float halfW = (width / PIXELS_PER_METER) / 2;
        float halfH = (height / PIXELS_PER_METER) / 2;
        float zoneHS = PhysicsConfig.ZONE_SIZE / 2;
        return Math.abs(worldPos.x - zonePos.x) < (zoneHS + halfW) && Math.abs(worldPos.y - zonePos.y) < (zoneHS + halfH);
    }

    /**
     * Resets the current simulation to its initial state.
     * This method reinitializes the world, clears any drawn elements
     * on the drag layer, resets the undo and redo action history,
     * and updates the state of undo and redo buttons in the view.
     * It also stops the current simulation before proceeding with the reset.
     * <p>
     * The following operations are performed sequentially:
     * - Stops the current simulation.
     * - Reinitializes the world environment.
     * - Clears all elements from the drag layer.
     * - Resets the undo/redo action history and updates its internal pointer.
     * - Updates the undo and redo buttons in the view interface.
     * - Renders the reinitialized world.
     */
    public void resetSimulation() {
        stopSimulation();
        initializeWorld();

        dragLayer.getChildren().clear();

        // Undo/Redo-Historie komplett zurücksetzen ───
        actions.clear();
        actions.add(new Action(null, "init"));
        undoRedoController.setActions(actions);
        undoRedoController.setPointer(actions.size());
        //Buttons gleich neu rendern
        view.updateUndoRedoButtons(false, false);

        renderWorld();
    }

    /**
     * Stops the simulation process by halting the game loop and setting the simulation state to inactive.
     * This method checks if the game loop is active, and if so, it stops the loop execution.
     * The simulation state is updated to indicate that the simulation is no longer running.
     */
    protected void stopSimulation() {
        isitSimulating = false;
        if (gameLoop != null) gameLoop.stop();
    }

    /**
     * Removes a physics item in the simulation based on the screen coordinates provided.
     * This method identifies the physics item located at the specified screen coordinates
     * and removes it from the simulation, if it is considered mutable. Additionally,
     * it updates the drag layer and renders the simulation world to reflect the changes.
     *
     * @param screenX The x-coordinate on the screen where the physics item is to be removed.
     * @param screenY The y-coordinate on the screen where the physics item is to be removed.
     */
    public void removePhysicsItem(double screenX, double screenY) {
        if (isitSimulating) return;
        Vec2 worldPoint = new Vec2((float) screenX, (float) screenY);
        Body selectedBody = findBodyAtPoint(worldPoint);
        if (PhysicsFactory.isMutable(selectedBody)) {
            dragLayer.getChildren().removeIf(node -> node instanceof TransparentOverlay && ((TransparentOverlay) node).getBody() == selectedBody);
            simulationModel.removeBody(selectedBody);
        }
        renderWorld();
    }

    /**
     * Finds and returns the first body at the specified point in the physical world.
     * Iterates through the list of bodies in the simulation model's world and checks
     * if any body's fixture contains the given point.
     *
     * @param worldPoint the point in world coordinates to check for a body
     * @return the first body found at the given world point, or null if no body is found
     */
    protected Body findBodyAtPoint(Vec2 worldPoint) {
        for (Body body = simulationModel.getWorld().getBodyList(); body != null; body = body.getNext()) {
            if (body.getFixtureList().testPoint(worldPoint)) {
                return body;
            }
        }
        return null;
    }

    /**
     * Creates an interactive overlay for a given physics body and adds it to the drag layer.
     * The overlay is configured with specified dimensions and made draggable.
     *
     * @param body the physics body for which the overlay is created. This body is used to
     *             determine the type, size, and position of the overlay.
     */
    protected void createBodyWithOverlay(Body body) {
        ItemType type = PhysicsFactory.getItemType(body);
        List<Float> dims = PhysicsConfig.getItemSize(type);
        double w = 0;
        double h = 0;
        if (dims != null) {
            w = dims.get(0);
            h = dims.get(1);
        }
        TransparentOverlay overlay = new TransparentOverlay(body, w, h);
        overlay.setController(this);
        dragDropManager.makeDraggable(overlay, body);
        dragLayer.getChildren().add(overlay);
        updateOverlayPosition(overlay, body);
    }

    /**
     * Updates the position and orientation of the given overlay
     * based on the position and angle of the specified body.
     *
     * @param overlay the transparent overlay whose position and orientation
     *                should be updated
     * @param body    the physics body providing the position and angle
     *                to update the overlay
     */
    void updateOverlayPosition(TransparentOverlay overlay, Body body) {
        Vec2 pos = body.getPosition();
        double screenX = pos.x * PIXELS_PER_METER;
        double screenY = simulationCanvas.getHeight() - (pos.y * PIXELS_PER_METER);
        double relX = screenX - overlay.getPrefWidth() / 2.0;
        double relY = screenY - overlay.getPrefHeight() / 2.0;
        overlay.setTranslateX(relX);
        overlay.setTranslateY(relY);
        overlay.setRotate(-Math.toDegrees(body.getAngle()));
    }

    /**
     * Handles mouse click events on the canvas. Performs specific actions
     * such as rotation, deletion, or placement based on the type of mouse
     * button clicked and the current application state.
     *
     * @param e the MouseEvent representing the mouse click, containing
     *          information about the button pressed and the location of the click
     */

    public void handleCanvasClick(MouseEvent e) {
        if (isitSimulating) return;
        if (e.getButton() == MouseButton.SECONDARY) {
            onRotate(e);
        } else if (e.getButton() == MouseButton.PRIMARY && dragDropManager != null && dragDropManager.isDeletionMode()) {
            onDelete(e);
        } else if (e.getButton() == MouseButton.PRIMARY) {
            onPlace(e);
        }
    }

    /**
     * Handles the deletion of a physics item in the simulation when triggered by a mouse event.
     *
     * @param e the mouse event that triggered the deletion. It contains information such as
     *          the x and y coordinates of the mouse pointer at the time of the event.
     */
    public void onDelete(MouseEvent e) {
        Vec2 wp = CoordinateConverter.screenToPhysicsCoordinates(
                e.getX(), e.getY(), simulationCanvas.getHeight()
        );
        Body b = findBodyAtPoint(wp);
        if (!PhysicsFactory.isMutable(b)) return;

        Vec2 p = b.getPosition();
        Item del = new Item(
                PhysicsFactory.getItemType(b),
                p.x, p.y, b.getAngle(),
                b.getUserData().toString()
        );
        undoRedoController.addAction(new Action(del, "remove"));
        removePhysicsItem(p.x, p.y);

        updateEditorButtons();
    }

    /**
     * Handles rotation action when a rotation event is triggered through a mouse event.
     * This method determines the body at the mouse event's location, verifies its mutability,
     * calculates the new angle, applies the transformation, and updates the simulation state.
     *
     * @param e The MouseEvent representing the rotation trigger. Contains information such as
     *          the x and y coordinates of the cursor relative to the simulation canvas.
     */
    protected abstract void onRotate(MouseEvent e);

    /**
     * Updates the state of editor buttons and simulation-related UI elements.
     * <p>
     * This method adjusts the state of editor buttons, such as enabling or disabling the undo
     * and redo actions and managing the deletion mode button state. It also updates the text
     * of the simulation button depending on whether the simulation is currently running.
     */
    void updateEditorButtons() {
        view.updateEditorButtonsState(
                undoRedoController.canUndo(),
                undoRedoController.canRedo(),
                dragDropManager != null && dragDropManager.isDeletionMode()
        );
    }


}
