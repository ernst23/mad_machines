package mm.controller;

import javafx.animation.AnimationTimer;
import javafx.fxml.FXML;
import javafx.scene.canvas.Canvas;
import javafx.scene.control.Button;
import javafx.scene.input.DragEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Pane;
import mm.config.GameConfig;
import mm.config.PhysicsConfig;
import mm.model.*;
import mm.model.physics.PhysicsFactory;
import mm.service.CoordinateConverter;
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
 * The SimulationController class manages the simulation of physics-based objects
 * within a graphical environment. It handles initialization, user interactions,
 * updates, rendering, and various physics-based operations. This class provides
 * implementations for simulation logic while leaving several methods abstract
 * for subclasses to define specific behaviors.
 */
public abstract class SimulationController {
    // View-Schnittstelle statt direkter FXML-Elemente
    protected SimulationView view;

    protected SimulationModel simulationModel;
    protected boolean isSimulating = false;
    protected AnimationTimer gameLoop;
    protected PhysicsRenderer physicsRenderer;
    protected GridRenderer gridRenderer;
    protected UndoRedoController undoRedoController = new UndoRedoController();
    protected DragDropManager dragDropManager;
    protected List<Action> actions = new ArrayList<>();

    // Geschützte Instanzvariablen für Tests
    protected Canvas simulationCanvas;
    protected Pane dragLayer;
    protected Button simulateButton;

    /**
     * Setzt die View für den Controller.
     *
     * @param view Die zu verwendende View-Implementierung
     */
    public void setView(SimulationView view) {
        this.view = view;
        // Speichere Referenzen für einfachen Zugriff
        this.simulationCanvas = view.getSimulationCanvas();
        this.dragLayer = view.getDragLayer();
    }

    private long lastUpdateTime = 0;
    private static final double TARGET_TIME_PER_FRAME = GameConfig.TARGET_TIME_PER_FRAME;

    /**
     * Initializes the simulation environment by configuring the canvas dimensions, setting up
     * the drag layer, and associating necessary event handlers. This method also integrates
     * the undo/redo functionality, sets up the physics simulation loop, and renders the initial
     * state of the world.
     * <p>
     * Responsibilities of this method include:
     * - Configuring the size of the simulation canvas and the drag layer.
     * - Adding mouse event handlers to capture user interactions for placing, deleting, or
     * rotating objects on the canvas.
     * - Integrating the undo/redo actions controller and updating the editor buttons based
     * on the current state.
     * - Initializing the physical world components (e.g., ground, physics objects) and setting
     * up the physics loop to handle the simulation updates.
     * - Rendering the initial state of the simulation to the canvas.
     * <p>
     * This method ensures that the simulation environment is prepared and ready for user
     * interaction and/or physical simulation updates.
     */
    protected void initializeSimulation() {
        // Setze Canvas-Größe
        setupCanvas();

        // Event-Handler für Drag&Drop und Klick-Events einrichten
        setupEventHandlers();

        // Undo/Redo-Controller initialisieren
        setupUndoRedo();

        // Physikalische Welt initialisieren
        initializeWorld();
        setupPhysicsSimulationLoop();

        // Initial zeichnen
        renderWorld();
    }

    /**
     * Richtet die Canvas-Größe und die Größe der Drag-Layer ein.
     */
    private void setupCanvas() {
        if (simulationCanvas == null || dragLayer == null) {
            System.err.println("WARNUNG: Canvas oder Drag-Layer sind null in setupCanvas()");
            return;
        }
        // Verwende View-Interface statt direkter Referenzen
        Canvas canvas = view.getSimulationCanvas();
        canvas.setWidth(PhysicsConfig.CANVAS_WIDTH);
        canvas.setHeight(PhysicsConfig.CANVAS_HEIGHT);

        Pane dragLayer = view.getDragLayer();
        dragLayer.setMaxSize(PhysicsConfig.CANVAS_WIDTH, PhysicsConfig.CANVAS_HEIGHT);
        dragLayer.setPrefSize(PhysicsConfig.CANVAS_WIDTH, PhysicsConfig.CANVAS_HEIGHT);
    }

    /**
     * Richtet die Event-Handler für Mausklicks und Drag&Drop-Operationen ein.
     */
    private void setupEventHandlers() {
        if (dragLayer == null || simulationCanvas == null) {
            System.err.println("WARNUNG: dragLayer oder simulationCanvas sind null in setupEventHandlers()");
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
     * Initialisiert den Undo/Redo-Controller mit der aktuellen Aktionsliste.
     */
    private void setupUndoRedo() {
        // Setze den SimulationController im UndoRedoController
        undoRedoController.setSimulationController(this);
        // Setze den übergeordneten Controller (entweder this oder ein anderer Controller)
        undoRedoController.setController(this);
        undoRedoController.setActions(actions);
        undoRedoController.setPointer(actions.size());
        updateEditorButtons();
    }


    /**
     * Verarbeitet Drag-Over-Events für Drag&Drop-Operationen.
     *
     * @param event Das DragEvent, das verarbeitet werden soll
     */
    @FXML
    public void handleDragOver(DragEvent event) {
        if (dragDropManager != null) {
            dragDropManager.handleDragOver(event);
        }
    }

    /**
     * Verarbeitet Drop-Events für Drag&Drop-Operationen.
     *
     * @param event Das DragEvent, das verarbeitet werden soll
     */
    @FXML
    public void handleDragDropped(DragEvent event) {
        if (dragDropManager != null) {
            dragDropManager.handleDragDropped(event);
        }
    }

    /**
     * Verarbeitet das Ablegen eines Objekts während einer Drag&Drop-Operation.
     * Diese Methode wird von den Subklassen implementiert, um spezifisches Verhalten zu definieren.
     *
     * @param overlay Das TransparentOverlay, das abgelegt wurde
     * @param event   Das zugehörige DragEvent
     * @return true, wenn das Ablegen erfolgreich verarbeitet wurde
     */
    public abstract boolean handleObjectDrop(TransparentOverlay overlay, DragEvent event);

    /**
     * Verarbeitet das Ablegen eines Inventar-Items während einer Drag&Drop-Operation.
     * Diese Methode wird von den Subklassen implementiert, um spezifisches Verhalten zu definieren.
     *
     * @param event Das DragEvent mit den Daten des abgelegten Items
     * @return true, wenn das Ablegen erfolgreich verarbeitet wurde
     */
    public abstract boolean handleInventoryDrop(DragEvent event);

    /**
     * Gibt zurück, ob die Simulation derzeit läuft.
     *
     * @return true, wenn die Simulation aktiv ist, sonst false
     */
    public boolean isSimulating() {
        return isSimulating;
    }

    /**
     * Initializes the controls for the simulation editor by setting up button actions,
     * toggle behaviors, and event handlers. This method establishes the interactive interface
     * logic for controlling the simulation environment.
     * <p>
     * Responsibilities of this method include:
     * - Setting up the action for the simulate button to toggle the simulation state
     * and update its label accordingly. It also disables certain controls when the simulation is active.
     * - Configuring the reset button to restart the simulation and reset the state of the editor UI.
     * - Handling the back button action to exit the simulation view, stopping the simulation if it is running.
     * - Disabling undo and redo buttons initially and setting up their actions to perform undo/redo operations
     * with visual feedback.
     * - Styling the deletion toggle button according to its state and associating it with a selected property listener.
     * - Registering a mouse click event handler on the simulation canvas to delegate specific click actions
     * (e.g., placing, deleting, rotating objects) to abstract hook methods implemented in subclasses.
     * - Ensuring initial states for undo/redo buttons and deletion mode by invoking the corresponding update methods.
     * <p>
     * This method centralizes configuration for the editor controls, enabling seamless interaction
     * with the simulation and ensuring that the UI responds dynamically to user actions and simulation states.
     */
    protected void initializeEditorControls() {
        // Die Initialisierung der Steuerelemente erfolgt jetzt über die View-Schnittstelle
        // und wird vom konkreten View (z.B. JavaFXSimulationView) implementiert

        // Undo / Redo am Anfang deaktivieren (über die View)
        view.updateUndoRedoButtons(false, false);
        view.setDeletionModeToggle(false);

        // Initial-State für Undo/Redo
        updateEditorButtons();
    }

    /**
     * Temporarily flashes the background color of the specified button to provide visual feedback.
     * This method changes the button's background color to light gray for a short duration,
     * then reverts it back to its original style.
     *
     * @param btn the button that will flash for visual feedback
     */
    // Wenn ein Button-Flash benötigt wird, sollte dies in der View-Implementierung geschehen
    // Wir entfernen die direkten Button-Manipulationen hier und werden sie später in die View-Implementierung verschieben

    // → Hooks, die die Subklassen implementieren müssen:

    /**
     * Determines whether an undo operation can be performed.
     *
     * @return true if an undo operation is possible, false otherwise
     */
    /**
     * Gibt zurück, ob eine Undo-Operation möglich ist.
     *
     * @return true, wenn eine Undo-Operation möglich ist, sonst false
     */
    public abstract boolean canUndo();

    /**
     * Determines whether a redo operation can be performed.
     *
     * @return true if a redo operation is possible, false otherwise
     */
    /**
     * Gibt zurück, ob eine Redo-Operation möglich ist.
     *
     * @return true, wenn eine Redo-Operation möglich ist, sonst false
     */
    public abstract boolean canRedo();

    /**
     * Undoes the last performed action in the simulation editor.
     * <p>
     * This method is responsible for reversing the effects of the most recent user
     * interaction or system change that has been tracked by the undo/redo functionality.
     */
    public abstract void undo();

    /**
     * Redoes the last undone action in the simulation editor.
     */
    public abstract void redo();

    /**
     * Handles the operation to be performed when the user invokes the "back" action
     * in the simulation controller.
     */
    public abstract void onBack();

    /**
     * Schaltet den Löschmodus ein oder aus.
     */
    public void toggleDeletionMode() {
        if (dragDropManager != null) {
            boolean newDeletionMode = !dragDropManager.isDeletionMode();
            dragDropManager.setDeletionMode(newDeletionMode);
            view.setDeletionModeToggle(newDeletionMode);
            updateEditorButtons();
        }
    }

    /**
     * Initializes the physical world and its associated components for the simulation.
     * <p>
     * This method is responsible for creating and setting up the simulation environment,
     * including initializing the physics world with gravity settings and preparing various
     * rendering and control components required for the simulation.
     * <p>
     * Key responsibilities include:
     * - Instantiating the physics world with the specified gravity configuration.
     * - Setting up renderers for visualizing the grid and physical objects in the simulation.
     * - Initializing a physics factory to create and manage physics objects.
     * - Configuring a drag-and-drop controller for handling user interactions with objects in the simulation.
     * - Creating the ground object for the simulation world to serve as a base or static entity.
     * <p>
     * This method establishes the foundational elements of the simulation environment,
     * ensuring that it is ready for further interaction, simulation, or rendering tasks.
     */
    protected void initializeWorld() {
        // Erstelle das SimulationModel
        simulationModel = new SimulationModelImpl();
        simulationModel.initializeWorld(PhysicsConfig.GRAVITY);

        // Renderer initialisieren
        gridRenderer = new GridRenderer(simulationCanvas.getGraphicsContext2D());
        physicsRenderer = new PhysicsRenderer(simulationCanvas.getGraphicsContext2D());

        // DragDropManager initialisieren
        dragDropManager = new DragDropManager(simulationModel, this);

        // Boden erstellen
        createGround();
    }

    /**
     * Configures and initializes the physics simulation loop using an animation timer.
     * <p>
     * This method sets up a periodic update mechanism to continuously simulate physics
     * and update the visual representation of the simulation. The simulation loop employs
     * an `AnimationTimer` to perform time-based physics calculations and rendering.
     * <p>
     * Key functionality includes:
     * - Managing the time interval between updates to ensure consistent simulation steps.
     * - Breaking down the elapsed time into smaller steps to prevent instability in the simulation.
     * - Updating balloons and applying physics calculations during each simulation step.
     * - Rendering the world to visually reflect the updated simulation state.
     * <p>
     * The loop observes the following behavior:
     * - If the simulation is paused (`isSimulating` is false), the loop does not process updates.
     * - If the elapsed time exceeds a specific target frame duration (`TARGET_TIME_PER_FRAME`),
     * the loop breaks the time into up to three sub-steps for better accuracy and stability.
     * - After completing the physics updates for each step, the world is rendered using the
     * `renderWorld` method.
     * <p>
     * This method ensures smooth and stable operation of the simulation under varying frame timings,
     * while maintaining responsiveness and accurate physics updates.
     */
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
                    stepCount = Math.min(stepCount, 3);

                    for (int i = 0; i < stepCount; i++) {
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
     * Updates the state of all balloons in the simulation by traversing the list
     * of bodies in the physics world and applying necessary forces to the balloon
     * bodies. This ensures that the behavior and movement of balloons are properly
     * managed within the physics system.
     */
    private void updateBalloons() {
        Body body = simulationModel.getWorld().getBodyList();
        while (body != null) {
            // Explizit prüfen, ob es sich um einen Ballon handelt, bevor die Kraft angewendet wird
            if (PhysicsFactory.getItemType(body) == ItemType.BALLOON) {
                simulationModel.applyBalloonForce(body);
            }
            body = body.getNext();
        }
    }

    /**
     * Updates the physics simulation by stepping the physics world forward in time.
     * This method utilizes predefined configuration values for the physics step,
     * velocity iterations, and position iterations to ensure consistent physics calculations.
     * It is intended to be called in a fixed update loop to maintain stable physics behavior.
     */
    private void updatePhysics() {
        simulationModel.stepWorld(
                PhysicsConfig.PHYSICS_STEP,
                PhysicsConfig.VELOCITY_ITERATIONS,
                PhysicsConfig.POSITION_ITERATIONS
        );
    }

    /**
     * Creates and sets up the ground in the physics simulation environment.
     * Calculates the width of the ground based on the canvas dimensions
     * and predefined constants, then creates the ground using the physics
     * factory with the specified dimensions and position.
     */
    protected void createGround() {
        float groundWidth = (float) (simulationCanvas.getWidth() / PIXELS_PER_METER);
        simulationModel.createGround(
                groundWidth / 2,
                PhysicsConfig.GROUND_Y_POSITION,
                groundWidth,
                PhysicsConfig.GROUND_HEIGHT
        );
    }

    /**
     * Renders the simulation world along with its grid, physical bodies, and overlays.
     * <p>
     * This method performs the following tasks:
     * - Renders the grid on the simulation canvas by using the dimensions of the canvas.
     * - Iterates over all the physical bodies in the physics simulation world and renders them.
     * - Updates and renders any overlay elements associated with the world, ensuring
     * their position is synchronized with the corresponding physical bodies.
     * <p>
     * Note: The drag layer overlays are specifically updated for every render cycle
     * to ensure their positions and visual state remain consistent with the simulation state.
     */
    protected void renderWorld() {
        gridRenderer.render(simulationCanvas.getWidth(), simulationCanvas.getHeight());

        Body body = simulationModel.getWorld().getBodyList();
        while (body != null) {
            physicsRenderer.render(body);
            body = body.getNext();
        }
        //Overlays sollen bei jedem Rendervorgang aktualisiert werden
        dragLayer.getChildren().forEach(node -> {
            if (node instanceof TransparentOverlay) {
                TransparentOverlay overlay = (TransparentOverlay) node;
                updateOverlayPosition(overlay, overlay.getBody());
            }
        });

        // Aktualisiere die UI-Komponenten, die von der Simulation abhängen
        if (view != null) {
            updateEditorButtons();
        }

    }

    /**
     * Creates a physics item with the specified parameters, including its
     * position, type, ID, and mutability, and adds it to the simulation.
     *
     * @param screenX   the x-coordinate of the item's position on the screen
     * @param screenY   the y-coordinate of the item's position on the screen
     * @param angle     the rotation angle of the item in radians
     * @param type      the type of the physics item to be created
     * @param itemId    the unique identifier for the physics item
     * @param isMutable whether the physics item is mutable or immutable
     */
    protected void createPhysicsItem(double screenX, double screenY, double angle, ItemType type, String itemId, boolean isMutable) {
        Vec2 physicsPos = CoordinateConverter.screenToPhysicsCoordinates(
                screenX,
                screenY,
                simulationCanvas.getHeight()
        );

        Body body = simulationModel.createBody(
                physicsPos.x,
                physicsPos.y,
                angle,
                type,
                itemId,
                isMutable
        );
        createBodyWithOverlay(body);
        renderWorld();
    }

    /**
     * Recreates a physics item in the world with specified attributes and renders the updated world.
     *
     * @param x         The x-coordinate for the item's position.
     * @param y         The y-coordinate for the item's position.
     * @param angle     The rotation angle of the item in radians.
     * @param type      The type of the physics item, represented by an ItemType enum.
     * @param itemId    The unique identifier for the physics item.
     * @param isMutable Specifies whether the physics item can be modified after creation.
     */
    public void redoPhysicsItem(float x, float y, double angle, ItemType type, String itemId, boolean isMutable) {
        Body body = simulationModel.createBody(
                x,
                y,
                angle,
                type,
                itemId,
                isMutable
        );
        createBodyWithOverlay(body);
        renderWorld();
    }

    /**
     * Moves a given item to the position and orientation of another specified item.
     * Updates the position and orientation of the target body in the physics world.
     *
     * @param item       The item to be moved. Represents the current object in the world that needs relocation.
     * @param itemBefore The item whose position and orientation will be used as the target location and angle for the movement.
     */
    public void moveItem(Item item, Item itemBefore) {
        //Position des neuen Items finden, dass wir verschieben wollen
        float x = item.getX();
        float y = item.getY();
        Vec2 worldPoint = new Vec2(x, y);

        System.out.println("Ursprüngliche Koordinaten: x=" + x + ", y=" + y + " und Vec: " + worldPoint.x + ", " + worldPoint.y + " in Pixeln");

        // Finden Sie den Body an dieser Position
        Body selectedBody = findBodyAtPoint(worldPoint);

        //Position und Angle des alten Items auslesen
        float xBefore = itemBefore.getX();
        float yBefore = itemBefore.getY();
        Vec2 worldPointBefore = new Vec2(xBefore, yBefore);
        System.out.println("Ursprüngliche Koordinaten (Before): x=" + xBefore + ", y=" + yBefore + " und Vec: " + worldPointBefore.x + ", " + worldPointBefore.y + " in Pixeln");

        if (selectedBody == null) {
            System.out.println("Kein Body an Position gefunden!");
            return;
        }

        double angle = itemBefore.getAngle();
        simulationModel.moveBody(selectedBody, worldPointBefore.x, worldPointBefore.y, angle);
        renderWorld();
    }

    /**
     * Toggles the simulation state between running and stopped.
     * If the simulation is currently stopped, it starts the game loop and disables
     * certain UI components, including the undo button, redo button, and deletion mode toggle.
     * If the simulation is currently running, it stops the game loop and re-enables
     * these UI components.
     */
    public void toggleSimulation() {
        isSimulating = !isSimulating;
        if (isSimulating) {
            gameLoop.start();
        } else {
            gameLoop.stop();
        }
        // UI-Elemente über die View-Schnittstelle aktualisieren
        view.setControlsEnabled(!isSimulating);
    }

    /**
     * Checks if all bodies in the physics world that are within the visible area of the simulation are at rest.
     * A body is considered "at rest" if its linear velocity and angular velocity are below specified thresholds.
     *
     * @return {@code true} if all visible bodies are at rest; {@code false} otherwise.
     */
    protected boolean isWorldAtRest() {
        Body body = simulationModel.getWorld().getBodyList();
        float canvasWidthInMeters = (float) simulationCanvas.getWidth() / PIXELS_PER_METER;
        float canvasHeightInMeters = (float) simulationCanvas.getHeight() / PIXELS_PER_METER;

        while (body != null) {
            Vec2 position = body.getPosition();

            // Prüfen, ob das Objekt innerhalb des sichtbaren Bereichs ist
            boolean isInView = position.x >= 0 &&
                    position.x <= canvasWidthInMeters &&
                    position.y >= 0 &&
                    position.y <= canvasHeightInMeters;

            // Nur bewegte Objekte im sichtbaren Bereich berücksichtigen
            if (isInView && (body.getLinearVelocity().lengthSquared() > GameConfig.WORLD_REST_LINEAR_THRESHOLD ||
                    Math.abs(body.getAngularVelocity()) > GameConfig.WORLD_REST_ANGULAR_THRESHOLD)) {
                return false;
            }

            body = body.getNext();
        }
        return true;
    }

    /**
     * Determines whether a given rectangular area (defined by its coordinates and dimensions)
     * falls within a "No Place Zone" in the simulation. A "No Place Zone" is an area where placement
     * of certain items is not allowed.
     *
     * @param x      the X-coordinate of the top-left corner of the rectangle to check
     * @param y      the Y-coordinate of the top-left corner of the rectangle to check
     * @param width  the width of the rectangle to check
     * @param height the height of the rectangle to check
     * @return {@code true} if the specified rectangle overlaps with a "No Place Zone";
     * {@code false} otherwise
     */
    protected boolean isInNoPlaceZone(double x, double y, float width, float height) {
        Body body = simulationModel.getWorld().getBodyList();

        while (body != null) {
            ItemType type = PhysicsFactory.getItemType(body);
            if (type != ItemType.NO_PLACE_ZONE) {
                body = body.getNext();
                continue;
            }

            Vec2 position = body.getPosition();
            Vec2 worldPos = CoordinateConverter.screenToPhysicsCoordinates(x, y, simulationCanvas.getHeight());

            // Spezielle Behandlung für Eimer
            if (ItemType.BUCKET == type) {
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

    /**
     * Checks if there is a standard collision between a world position and a zone position
     * based on the provided dimensions and configuration settings.
     *
     * @param worldPos the position in the world space, represented as a Vec2 object
     * @param zonePos  the position of the zone, represented as a Vec2 object
     * @param width    the width of the object in the world space
     * @param height   the height of the object in the world space
     * @return true if a collision is detected, false otherwise
     */
    private boolean checkStandardCollision(Vec2 worldPos, Vec2 zonePos, float width, float height) {
        float halfWidth = (width / PhysicsConfig.PIXELS_PER_METER) / 2;
        float halfHeight = (height / PhysicsConfig.PIXELS_PER_METER) / 2;
        float zoneHalfSize = PhysicsConfig.ZONE_SIZE / 2;  // Keine Verdoppelung mehr nötig

        return Math.abs(worldPos.x - zonePos.x) < (zoneHalfSize + halfWidth) &&
                Math.abs(worldPos.y - zonePos.y) < (zoneHalfSize + halfHeight);
    }

    /**
     * Checks whether a collision occurs between a bucket and a specified zone based on their positions.
     *
     * @param worldPos the position of the bucket in world coordinates
     * @param zonePos  the position of the zone in world coordinates
     * @return true if a collision is detected, false otherwise
     */
    private boolean checkBucketCollision(Vec2 worldPos, Vec2 zonePos) {
        float totalWidth = PhysicsConfig.BUCKET_WIDTH + (2 * PhysicsConfig.BUCKET_WALL_THICKNESS);
        float totalHeight = PhysicsConfig.BUCKET_HEIGHT;
        float zoneHalfSize = PhysicsConfig.ZONE_SIZE / 2;  // Keine Verdoppelung mehr nötig

        return Math.abs(worldPos.x - zonePos.x) < (zoneHalfSize + totalWidth / 2) &&
                Math.abs((worldPos.y + totalHeight / 2) - zonePos.y) < (zoneHalfSize + totalHeight / 2);
    }

    /**
     * Resets the simulation to its initial state. This includes stopping any ongoing simulation,
     * reinitializing the world, clearing the drag layer, resetting the undo/redo history,
     * updating button states, and disabling deletion mode. Finally, the world is re-rendered.
     * <p>
     * The following steps are performed:
     * 1. Stops any current simulation process.
     * 2. Reinitializes the world to its default state.
     * 3. Clears all graphical components within the drag layer.
     * 4. Resets the undo/redo history to an initial state with a single "init" action,
     * and ensures the pointer is set to the correct position in the action history.
     * 5. Updates the states of editor buttons to reflect the reset state.
     * 6. Disables and unselects the deletion mode toggle button.
     * 7. Re-renders the world for a fresh visual state.
     */
    public void resetSimulation() {
        stopSimulation();
        initializeWorld();
        dragLayer.getChildren().clear();

        // 2) Undo/Redo-Historie komplett zurücksetzen
        actions.clear();
        actions.add(new Action(null, "init"));
        undoRedoController.setActions(actions);
        undoRedoController.setPointer(actions.size());

        // 3) Button-States und Löschmodus zurücksetzen
        updateEditorButtons();
        view.setDeletionModeToggle(false);

        // 4) DragDropManager zurücksetzen
        if (dragDropManager != null) {
            dragDropManager.setDeletionMode(false);
        }

        renderWorld();
    }

    /**
     * Stops the current simulation process.
     * <p>
     * This method halts the simulation by setting the simulation flag to false
     * and stopping the main game loop. Use this method to terminate the ongoing
     * simulation when it is no longer needed or when certain conditions are met.
     */
    protected void stopSimulation() {
        isSimulating = false;
        gameLoop.stop();
    }

    /**
     * Handles the canvas click event triggered by the user. The behavior of the
     * method changes depending on the mouse button clicked and the current state
     * of the application (e.g., whether the deletion mode is active).
     *
     * @param e the MouseEvent representing the mouse click on the canvas. Contains
     *          details such as the button clicked and the position of the click.
     */
    @FXML
    public void handleCanvasClick(MouseEvent e) {
        if (isSimulating) return;

        if (e.getButton() == MouseButton.SECONDARY) {
            onRotate(e);
            System.out.println("Rechte Maustaste wurde geklickt. Rotiere.");
        } else if (e.getButton() == MouseButton.PRIMARY && dragDropManager != null && dragDropManager.isDeletionMode()) {
            onDelete(e);
            System.out.println("Linke Maustaste wurde geklickt und Löschmodus ist aktiv. Lösche.");
        } else if (e.getButton() == MouseButton.PRIMARY) {
            onPlace(e);
            System.out.println("Linke Maustaste wurde geklickt. Platziere neues Objekt.");
        }
    }

    /**
     * Handles the action to be performed when an event associated
     * with placing an object or component occurs.
     *
     * @param e the MouseEvent that triggered the action, providing
     *          details about the event such as the mouse position,
     *          button clicked, and other context information
     */
    public abstract void onPlace(MouseEvent e);

    /**
     * Handles the deletion of a physics body when a mouse event occurs.
     * Converts screen coordinates to physics coordinates, identifies the body at the given point,
     * and if the body is mutable, removes it from the simulation while updating the UI and undo/redo stack.
     *
     * @param e the MouseEvent that triggered the deletion action. Contains information about
     *          the mouse pointer location and action.
     */
    public void onDelete(MouseEvent e) {
        Vec2 wp = CoordinateConverter.screenToPhysicsCoordinates(
                e.getX(), e.getY(), simulationCanvas.getHeight()
        );
        Body b = findBodyAtPoint(wp);
        if (b == null || !PhysicsFactory.isMutable(b)) return;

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
     * Handles the rotation of a body within the simulation when triggered by a mouse event.
     * The method rotates the body by 22.5 degrees clockwise, updates the undo/redo stack,
     * and re-renders the simulation world.
     *
     * @param e The MouseEvent that triggered the rotation. It contains information
     *          about the cursor's position on the screen, which is used to determine
     *          the body to be rotated.
     */
    protected void onRotate(MouseEvent e) {
        Vec2 wp = CoordinateConverter.screenToPhysicsCoordinates(
                e.getX(), e.getY(), simulationCanvas.getHeight()
        );
        Body b = findBodyAtPoint(wp);
        if (b == null || !PhysicsFactory.isMutable(b)) return;

        Vec2 pos = b.getPosition();
        float oldA = b.getAngle(), newA = (float) (oldA + Math.toRadians(22.5));
        Item before = new Item(
                PhysicsFactory.getItemType(b),
                pos.x, pos.y, oldA, b.getUserData().toString()
        );

        simulationModel.moveBody(b, pos.x, pos.y, newA);

        Item after = new Item(
                PhysicsFactory.getItemType(b),
                pos.x, pos.y, newA, b.getUserData().toString()
        );
        undoRedoController.addAction(new Action(after, before, "move"));

        updateEditorButtons();
        renderWorld();
    }

    /**
     * Updates the state of editor buttons based on the current conditions.
     * <p>
     * This method controls the enabling or disabling of editor control buttons such as
     * undo, redo, and deletion mode toggle. The state of these buttons reflects whether
     * the corresponding actions are currently available.
     * <p>
     * - The undo button is disabled if there are no actions to undo.
     * - The redo button is disabled if there are no actions to redo.
     * - The deletion mode toggle is disabled unless at least one undo action is possible.
     */
    void updateEditorButtons() {
        // UI-Updates über das View-Interface statt direkter Referenzen
        if (view == null) {
            System.err.println("WARNUNG: view ist null in updateEditorButtons()");
            return;
        }
        view.updateEditorButtonsState(undoRedoController.canUndo(), undoRedoController.canRedo(), dragDropManager != null && dragDropManager.isDeletionMode());
    }

    /**
     * Removes a physics item located at the specified screen coordinates.
     * If the simulation is currently running, the method will return without making any changes.
     * Converts the given screen coordinates to world coordinates, identifies the physics body
     * at the location, and removes it if it is mutable.
     *
     * @param screenX the x-coordinate on the screen where the physics item should be removed
     * @param screenY the y-coordinate on the screen where the physics item should be removed
     */
    public void removePhysicsItem(double screenX, double screenY) {
        if (isSimulating) return;

        // Konvertieren Sie die Bildschirmkoordinaten in Weltkoordinaten
        Vec2 worldPoint = new Vec2((float) screenX, (float) screenY);

        // Finden Sie den Body an dieser Position
        final Body selectedBody = findBodyAtPoint(worldPoint);

        // Wenn ein Body gefunden wurde und er veränderbar ist, entfernen Sie ihn
        if (selectedBody != null && PhysicsFactory.isMutable(selectedBody)) {
            // Finde und entferne das zugehörige Overlay
            dragLayer.getChildren().removeIf(node -> {
                if (node instanceof TransparentOverlay) {
                    TransparentOverlay overlay = (TransparentOverlay) node;
                    return overlay.getBody() == selectedBody;
                }
                return false;
            });

            simulationModel.removeBody(selectedBody);
        }

        renderWorld();
    }

    /**
     * Finds and returns the first body at a specific point in the world.
     * Iterates through all bodies in the physics world and checks if the given point
     * lies within any of the fixtures of the bodies.
     *
     * @param worldPoint the point in world coordinates to check for a body
     * @return the first body found at the specified point, or null if no body is found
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
     * Creates an overlay for the specified body and adds it to the drag layer,
     * making it draggable and updating its position.
     *
     * @param body the physical body for which the overlay is to be created
     */
    protected void createBodyWithOverlay(Body body) {
        // Größe des Overlays basierend auf dem Body-Typ
        ItemType type = PhysicsFactory.getItemType(body);
        List<Float> dimensions = PhysicsConfig.getItemSize(type);
        double width = dimensions.get(0);
        double height = dimensions.get(1);

        TransparentOverlay overlay = new TransparentOverlay(body, width, height);
        overlay.setController(this);
        dragDropManager.makeDraggable(overlay, body);
        dragLayer.getChildren().add(overlay);

        // Position aktualisieren
        updateOverlayPosition(overlay, body);
    }

    /**
     * Updates the position and orientation of the given TransparentOverlay
     * object based on the position and angle of the provided Body object.
     *
     * @param overlay the TransparentOverlay object to be repositioned and rotated
     * @param body    the Body object whose position and angle determine the overlay's position and rotation
     */
    private void updateOverlayPosition(TransparentOverlay overlay, Body body) {
        Vec2 position = body.getPosition();
        double screenX = position.x * PhysicsConfig.PIXELS_PER_METER;
        double screenY = simulationCanvas.getHeight() -
                (position.y * PhysicsConfig.PIXELS_PER_METER);

        // Berechne die relative Position innerhalb der StackPane
        double relativeX = screenX - overlay.getPrefWidth() / 2.0;
        double relativeY = screenY - overlay.getPrefHeight() / 2.0;

        // Zentriere das Overlay
        overlay.setTranslateX(relativeX);
        overlay.setTranslateY(relativeY);
        overlay.setRotate(-Math.toDegrees(body.getAngle()));
    }
}
