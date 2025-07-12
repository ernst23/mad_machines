package mm.controller;

import javafx.animation.AnimationTimer;
import javafx.scene.canvas.Canvas;
import javafx.scene.control.Button;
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
 * The SimulationController class manages the simulation of physics-based objects
 * within a graphical environment. It handles initialization, user interactions,
 * updates, rendering, and various physics-based operations. This class provides
 * implementations for simulation logic while leaving several methods abstract
 * for subclasses to define specific behaviors.
 */
public abstract class SimulationController {
    protected SimulationView view;
    protected SimulationModel simulationModel;
    protected boolean isSimulating = false;
    protected AnimationTimer gameLoop;
    protected PhysicsRenderer physicsRenderer;
    protected GridRenderer gridRenderer;
    protected UndoRedoController undoRedoController = new UndoRedoController();
    protected DragAndDropController dragDropManager;
    protected List<Action> actions = new ArrayList<>();

    // Geschützte Instanzvariablen für Tests
    protected Canvas simulationCanvas;
    protected Pane dragLayer;

    private long lastUpdateTime = 0;
    private static final double TARGET_TIME_PER_FRAME = GameConfig.TARGET_TIME_PER_FRAME;
    private Button simulateButton;

    public abstract void onPlace(MouseEvent e);

    /**
     * Für Tests und View-Injection: Setzt den Simulate-Button.
     */
    public void setSimulateButton(Button simulateButton) {
        this.simulateButton = simulateButton;
    }

    /**
     * Für Tests und View-Injection: Setzt das Simulation-Canvas.
     */
    public void setSimulationCanvas(Canvas simulationCanvas) {
        this.simulationCanvas = simulationCanvas;
    }

    /**
     * Für Tests und View-Injection: Setzt die Drag-Layer-Pane.
     */
    public void setDragLayer(Pane dragLayer) {
        this.dragLayer = dragLayer;
    }

    /**
     * Setzt die View für den Controller.
     *
     * @param view Die zu verwendende View-Implementierung
     */
    public void setView(SimulationView view) {
        System.out.println("[SimulationController] setView called");
        this.view = view;
        this.simulationCanvas = view.getSimulationCanvas();
        this.dragLayer = view.getDragLayer();
    }

    /**
     * Wird von UndoRedoController aufgerufen, um die Bestands­mengen im Inventar anzupassen.
     * Standardmäßig tut diese Basis­version nichts.
     *
     * @param type      der ItemType, dessen Menge geändert wurde
     * @param newAmount die neue Menge
     */
    public void updateAllowedItemAmount(ItemType type, int newAmount) {
        // Default: nichts tun. Spezifische Controller (Level/Sandbox) überschreiben.
        System.out.println("[SimulationController] updateAllowedItemAmount( " + type + ", " + newAmount + " )");
    }

    /**
     * Initialisiert die Simulation: Canvas, Events, Undo/Redo, Physik und erstes Rendern.
     */
    protected void initializeSimulation() {
        System.out.println("[SimulationController] initializeSimulation start");
        setupCanvas();
        setupEventHandlers();
        setupUndoRedo();
        initializeWorld();
        setupPhysicsSimulationLoop();
        renderWorld();
        System.out.println("[SimulationController] initializeSimulation end");
    }

    private void setupCanvas() {
        System.out.println("[SimulationController] setupCanvas");
        if (simulationCanvas == null || dragLayer == null) {
            System.err.println("WARNUNG: Canvas oder Drag-Layer sind null in setupCanvas()");
            return;
        }
        simulationCanvas.setWidth(PhysicsConfig.CANVAS_WIDTH);
        simulationCanvas.setHeight(PhysicsConfig.CANVAS_HEIGHT);
        dragLayer.setMaxSize(PhysicsConfig.CANVAS_WIDTH, PhysicsConfig.CANVAS_HEIGHT);
        dragLayer.setPrefSize(PhysicsConfig.CANVAS_WIDTH, PhysicsConfig.CANVAS_HEIGHT);
    }

    private void setupEventHandlers() {
        System.out.println("[SimulationController] setupEventHandlers");
        if (simulationCanvas == null || dragLayer == null) {
            System.err.println("WARNUNG: Canvas oder Drag-Layer sind null in setupEventHandlers()");
            return;
        }
        dragLayer.addEventFilter(MouseEvent.MOUSE_CLICKED, event -> {
            System.out.println("[SimulationController] Mouse clicked on dragLayer");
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

    private void setupUndoRedo() {
        System.out.println("[SimulationController] setupUndoRedo");
        undoRedoController.setSimulationController(this);
        undoRedoController.setController(this);
        actions.clear();
        actions.add(new Action(null, "init"));
        undoRedoController.setActions(actions);
        undoRedoController.setPointer(actions.size());
        updateEditorButtons();
    }

    /**
     * Verarbeitet Drag-Over-Events.
     */
    public void handleDragOver(DragEvent event) {
        System.out.println("[SimulationController] handleDragOver");
        if (dragDropManager != null) {
            dragDropManager.handleDragOver(event);
        }
    }

    /**
     * Verarbeitet Drag-Dropped-Events.
     */
    public void handleDragDropped(DragEvent event) {
        System.out.println("[SimulationController] handleDragDropped");
        if (dragDropManager != null) {
            dragDropManager.handleDragDropped(event);
        }
    }

    public abstract void handleObjectDrop(TransparentOverlay overlay, DragEvent event);

    public abstract void handleInventoryDrop(DragEvent event);

    public boolean isSimulating() {
        System.out.println("[SimulationController] isSimulating: " + isSimulating);
        return isSimulating;
    }

    /**
     * Initialisiert die Editor-Controls: Undo/Redo und Löschmodus.
     */
    protected void initializeEditorControls() {
        System.out.println("[SimulationController] initializeEditorControls");
        view.updateUndoRedoButtons(false, false);
        view.setDeletionModeToggle(false);
        updateEditorButtons();
    }

    public abstract boolean canUndo();

    public abstract boolean canRedo();

    public abstract void undo();

    public abstract void redo();

    public abstract void onBack();

    /**
     * Schaltet den Löschmodus um.
     */
    public void toggleDeletionMode() {
        System.out.println("[SimulationController] toggleDeletionMode");
        if (dragDropManager != null) {
            boolean newMode = !dragDropManager.isDeletionMode();
            dragDropManager.setDeletionMode(newMode);
            view.setDeletionModeToggle(newMode);
            updateEditorButtons();
        }
    }

    /**
     * Initialisiert die physikalische Welt mit Renderer und Drag&Drop.
     */
    protected void initializeWorld() {
        System.out.println("[SimulationController] initializeWorld");
        simulationModel = new SimulationModelImpl();
        simulationModel.initializeWorld(PhysicsConfig.GRAVITY);
        gridRenderer = new GridRenderer(simulationCanvas.getGraphicsContext2D());
        physicsRenderer = new PhysicsRenderer(simulationCanvas.getGraphicsContext2D());
        dragDropManager = new DragAndDropController(this);
        createGround();
    }

    private void setupPhysicsSimulationLoop() {
        System.out.println("[SimulationController] setupPhysicsSimulationLoop");
        gameLoop = new AnimationTimer() {
            @Override
            public void handle(long now) {
                System.out.println("[SimulationController] gameLoop handle at " + now);
                if (!isSimulating) {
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

    private void updateBalloons() {
        System.out.println("[SimulationController] updateBalloons");
        Body body = simulationModel.getWorld().getBodyList();
        while (body != null) {
            if (PhysicsFactory.getItemType(body) == ItemType.BALLOON) {
                simulationModel.applyBalloonForce(body);
            }
            body = body.getNext();
        }
    }

    private void updatePhysics() {
        System.out.println("[SimulationController] updatePhysics");
        simulationModel.stepWorld(
                PhysicsConfig.PHYSICS_STEP,
                PhysicsConfig.VELOCITY_ITERATIONS,
                PhysicsConfig.POSITION_ITERATIONS
        );
    }

    protected void createGround() {
        System.out.println("[SimulationController] createGround");
        float width = (float) (simulationCanvas.getWidth() / PIXELS_PER_METER);
        simulationModel.createGround(
                width / 2,
                PhysicsConfig.GROUND_Y_POSITION,
                width,
                PhysicsConfig.GROUND_HEIGHT
        );
    }

    protected void renderWorld() {
        System.out.println("[SimulationController] renderWorld");
        gridRenderer.render(simulationCanvas.getWidth(), simulationCanvas.getHeight());
        Body b = simulationModel.getWorld().getBodyList();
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

    public void createPhysicsItem(double x, double y, double angle, ItemType t, String id, boolean mutable) {
        System.out.println("[SimulationController] createPhysicsItem: type=" + t + ", id=" + id);
        Vec2 pos = CoordinateConverter.screenToPhysicsCoordinates(x, y, simulationCanvas.getHeight());
        Body body = simulationModel.createBody(pos.x, pos.y, angle, t, id, mutable);
        createBodyWithOverlay(body);
        renderWorld();
    }

    public void redoPhysicsItem(float x, float y, double angle, ItemType t, String id, boolean mutable) {
        System.out.println("[SimulationController] redoPhysicsItem: id=" + id);
        Body body = simulationModel.createBody(x, y, angle, t, id, mutable);
        createBodyWithOverlay(body);
        renderWorld();
    }

    public void moveItem(Item item, Item before) {
        System.out.println("[SimulationController] moveItem: from (" + before.getX() + "," + before.getY() + ")");
        Vec2 point = new Vec2(item.getX(), item.getY());
        Body body = findBodyAtPoint(point);
        if (body == null) {
            System.out.println("[SimulationController] moveItem: Body not found");
            return;
        }
        simulationModel.moveBody(body, before.getX(), before.getY(), before.getAngle());
        renderWorld();
    }

    public void toggleSimulation() {
        System.out.println("[SimulationController] toggleSimulation -> " + !isSimulating);
        isSimulating = !isSimulating;
        if (isSimulating) {
            gameLoop.start();
            view.updateSimulationButtonText("Stop Simulation");

        } else {
            gameLoop.stop();
            view.updateSimulationButtonText("Stop Simulation");

        }
        view.setControlsEnabled(!isSimulating);
    }

    protected boolean isWorldAtRest() {
        System.out.println("[SimulationController] isWorldAtRest");
        Body body = simulationModel.getWorld().getBodyList();
        float wMeters = (float) simulationCanvas.getWidth() / PIXELS_PER_METER;
        float hMeters = (float) simulationCanvas.getHeight() / PIXELS_PER_METER;
        while (body != null) {
            Vec2 pos = body.getPosition();
            boolean inView = pos.x >= 0 && pos.x <= wMeters && pos.y >= 0 && pos.y <= hMeters;
            if (inView && (body.getLinearVelocity().lengthSquared() > GameConfig.WORLD_REST_LINEAR_THRESHOLD || Math.abs(body.getAngularVelocity()) > GameConfig.WORLD_REST_ANGULAR_THRESHOLD)) {
                System.out.println("[SimulationController] Body active: " + body);
                return false;
            }
            body = body.getNext();
        }
        return true;
    }

    protected boolean isInNoPlaceZone(double x, double y, float width, float height) {
        System.out.println("[SimulationController] isInNoPlaceZone checks if object wants to enter NoPlaceZone at (" + x + "," + y + ")");
        Body body = simulationModel.getWorld().getBodyList();
        while (body != null) {
            if (PhysicsFactory.getItemType(body) == ItemType.NO_PLACE_ZONE) {
                Vec2 worldPos = CoordinateConverter.screenToPhysicsCoordinates(x, y, simulationCanvas.getHeight());
                if (checkStandardCollision(worldPos, body.getPosition(), width, height)) {
                    System.out.println("[SimulationController] collision with NO_PLACE_ZONE");
                    return true;
                }
            }
            body = body.getNext();
        }
        return false;
    }

    private boolean checkStandardCollision(Vec2 worldPos, Vec2 zonePos, float width, float height) {
        float halfW = (width / PIXELS_PER_METER) / 2;
        float halfH = (height / PIXELS_PER_METER) / 2;
        float zoneHS = PhysicsConfig.ZONE_SIZE / 2;
        return Math.abs(worldPos.x - zonePos.x) < (zoneHS + halfW) && Math.abs(worldPos.y - zonePos.y) < (zoneHS + halfH);
    }

    public void resetSimulation() {
        System.out.println("[SimulationController] resetSimulation");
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

    protected void stopSimulation() {
        System.out.println("[SimulationController] stopSimulation");
        isSimulating = false;
        if (gameLoop != null) gameLoop.stop();
    }

    public void removePhysicsItem(double screenX, double screenY) {
        System.out.println("[SimulationController] removePhysicsItem at (" + screenX + "," + screenY + ")");
        if (isSimulating) return;
        Vec2 worldPoint = new Vec2((float) screenX, (float) screenY);
        Body selectedBody = findBodyAtPoint(worldPoint);
        if (PhysicsFactory.isMutable(selectedBody)) {
            dragLayer.getChildren().removeIf(node -> node instanceof TransparentOverlay && ((TransparentOverlay) node).getBody() == selectedBody);
            simulationModel.removeBody(selectedBody);
        }
        renderWorld();
    }

    protected Body findBodyAtPoint(Vec2 worldPoint) {
        System.out.println("[SimulationController] findBodyAtPoint");
        for (Body body = simulationModel.getWorld().getBodyList(); body != null; body = body.getNext()) {
            if (body.getFixtureList().testPoint(worldPoint)) {
                return body;
            }
        }
        return null;
    }

    protected void createBodyWithOverlay(Body body) {
        System.out.println("[SimulationController] createBodyWithOverlay");
        ItemType type = PhysicsFactory.getItemType(body);
        List<Float> dims = PhysicsConfig.getItemSize(type);
        double w = dims.get(0), h = dims.get(1);
        TransparentOverlay overlay = new TransparentOverlay(body, w, h);
        overlay.setController(this);
        dragDropManager.makeDraggable(overlay, body);
        dragLayer.getChildren().add(overlay);
        updateOverlayPosition(overlay, body);
    }

    private void updateOverlayPosition(TransparentOverlay overlay, Body body) {
        Vec2 pos = body.getPosition();
        double screenX = pos.x * PIXELS_PER_METER;
        double screenY = simulationCanvas.getHeight() - (pos.y * PIXELS_PER_METER);
        double relX = screenX - overlay.getPrefWidth() / 2.0;
        double relY = screenY - overlay.getPrefHeight() / 2.0;
        overlay.setTranslateX(relX);
        overlay.setTranslateY(relY);
        overlay.setRotate(-Math.toDegrees(body.getAngle()));
    }

    public List<Body> getAllBodies() {
        System.out.println("[SimulationController] getAllBodies");
        List<Body> bodies = new ArrayList<>();
        Body body = simulationModel.getWorld().getBodyList();
        while (body != null) {
            bodies.add(body);
            body = body.getNext();
        }
        return bodies;
    }

    /**
     * Handles clicks on canvas and dragLayer.
     */

    public void handleCanvasClick(MouseEvent e) {
        System.out.println("[SimulationController] handleCanvasClick: " + e);
        if (isSimulating) return;
        if (e.getButton() == MouseButton.SECONDARY) {
            onRotate(e);
            System.out.println("[SimulationController] Rotating on right-click");
        } else if (e.getButton() == MouseButton.PRIMARY && dragDropManager != null && dragDropManager.isDeletionMode()) {
            onDelete(e);
            System.out.println("[SimulationController] Deleting on primary-click in deletion mode");
        } else if (e.getButton() == MouseButton.PRIMARY) {
            onPlace(e);
            System.out.println("[SimulationController] Placing on primary-click");
        }
    }

    public void onDelete(MouseEvent e) {
        System.out.println("[SimulationController] onDelete: " + e);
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

    protected void onRotate(MouseEvent e) {
        System.out.println("[SimulationController] onRotate: " + e);
        Vec2 wp = CoordinateConverter.screenToPhysicsCoordinates(
                e.getX(), e.getY(), simulationCanvas.getHeight()
        );
        Body b = findBodyAtPoint(wp);
        if (!PhysicsFactory.isMutable(b)) return;

        Vec2 pos = b.getPosition();
        float oldA = b.getAngle();
        float newA = (float) (oldA + Math.toRadians(22.5));
        Item before = new Item(
                PhysicsFactory.getItemType(b),
                pos.x, pos.y, oldA,
                b.getUserData().toString()
        );

        simulationModel.moveBody(b, pos.x, pos.y, newA);

        Item after = new Item(
                PhysicsFactory.getItemType(b),
                pos.x, pos.y, newA,
                b.getUserData().toString()
        );
        undoRedoController.addAction(new Action(after, before, "move"));

        updateEditorButtons();
        renderWorld();
    }


    /**
     * Updates editor buttons state via view.
     */
    void updateEditorButtons() {
        System.out.println("[SimulationController] updateEditorButtons");
        view.updateEditorButtonsState(
                undoRedoController.canUndo(),
                undoRedoController.canRedo(),
                dragDropManager != null && dragDropManager.isDeletionMode()
        );
        if (isSimulating) {
            view.updateSimulationButtonText("Stop Simulation-Run");
        } else {
            view.updateSimulationButtonText("Simulate");

        }
    }
}
