package mm.controller;

import javafx.animation.AnimationTimer;
import javafx.animation.PauseTransition;
import javafx.fxml.FXML;
import javafx.scene.canvas.Canvas;
import javafx.scene.control.Button;
import javafx.scene.control.ToggleButton;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Pane;
import javafx.util.Duration;
import mm.config.GameConfig;
import mm.config.PhysicsConfig;
import mm.model.Action;
import mm.model.Item;
import mm.model.ItemType;
import mm.model.physics.PhysicsFactory;
import mm.service.CoordinateConverter;
import mm.view.renderer.GridRenderer;
import mm.view.renderer.PhysicsRenderer;
import mm.view.renderer.TransparentOverlay;
import org.jbox2d.common.Vec2;
import org.jbox2d.dynamics.Body;
import org.jbox2d.dynamics.World;

import java.util.ArrayList;
import java.util.List;

import static mm.config.PhysicsConfig.PIXELS_PER_METER;

public abstract class SimulationController {
    @FXML
    protected Canvas simulationCanvas;
    @FXML
    protected Pane dragLayer;
    @FXML
    protected Button simulateButton;
    @FXML
    protected Button resetButton;
    @FXML
    protected Button backButton;
    @FXML
    protected Button undoButton;
    @FXML
    protected Button redoButton;
    @FXML
    protected ToggleButton deletionModeToggle;

    protected World world;
    protected boolean isSimulating = false;
    protected AnimationTimer gameLoop;
    protected PhysicsRenderer physicsRenderer;
    protected PhysicsFactory physicsFactory;
    protected GridRenderer gridRenderer;
    protected UndoRedoController undoRedoController = new UndoRedoController();
    private DragAndDropController dragAndDropController;

    private long lastUpdateTime = 0;
    private static final double TARGET_TIME_PER_FRAME = GameConfig.TARGET_TIME_PER_FRAME;

    protected List<Action> actions = new ArrayList<>();

    protected void initializeSimulation() {

        // Setze Canvas-Größe
        simulationCanvas.setWidth(PhysicsConfig.CANVAS_WIDTH);
        simulationCanvas.setHeight(PhysicsConfig.CANVAS_HEIGHT);

        // Setze die Größe der dragLayer
        dragLayer.setMaxSize(PhysicsConfig.CANVAS_WIDTH, PhysicsConfig.CANVAS_HEIGHT);
        dragLayer.setPrefSize(PhysicsConfig.CANVAS_WIDTH, PhysicsConfig.CANVAS_HEIGHT);


        dragLayer.addEventFilter(MouseEvent.MOUSE_CLICKED, event -> {
            handleCanvasClick(event);
            event.consume();
        });

        simulationCanvas.setOnMouseClicked(this::handleCanvasClick);
        dragLayer.setOnMouseClicked(this::handleCanvasClick);

        undoRedoController.setActions(actions);
        undoRedoController.setPointer(actions.size());
        updateEditorButtons();

        initializeWorld();
        setupPhysicsSimulationLoop();

        // Initial zeichnen
        renderWorld();
    }

    /**
     * Initialisiert Simulate/Reset/Back/Undo/Redo/Delete-Button-Handler
     */
    protected void initializeEditorControls() {
        // Simulation starten/pausieren
        simulateButton.setOnAction(e -> {
            toggleSimulation();
            simulateButton.setText(isSimulating ? "Pause" : "Simulate");
            // Buttons sperren, während simuliert wird
            undoButton.setDisable(isSimulating);
            redoButton.setDisable(isSimulating);
            deletionModeToggle.setDisable(isSimulating);
        });

        // Reset → Simulation + UI komplett zurücksetzen
        resetButton.setOnAction(e -> {
            resetSimulation();
            simulateButton.setText("Simulate");
            updateEditorButtons();
        });

        // Zurück zur Menü-Ansicht
        backButton.setOnAction(e -> {
            if (isSimulating) {
                stopSimulation();
            }
            onBack();
        });

        // Undo / Redo am Anfang deaktivieren
        undoButton.setDisable(true);
        redoButton.setDisable(true);
        deletionModeToggle.setSelected(false);
        deletionModeToggle.setDisable(true);

        // Undo / Redo mit kurzem Flash
        undoButton.setOnAction(e -> {
            undo();
            flashButton(undoButton);
            updateEditorButtons();
        });
        redoButton.setOnAction(e -> {
            redo();
            flashButton(redoButton);
            updateEditorButtons();
        });

        // Delete-Toggle rot/weiß stylen
        deletionModeToggle.selectedProperty().addListener((obs, oldV, newV) -> {
            if (newV) {
                deletionModeToggle.setStyle("-fx-background-color:#ff6b6b; -fx-text-fill:white;");
            } else {
                deletionModeToggle.setStyle("-fx-background-color:white; -fx-text-fill:black;");
            }
        });

        // Canvas-Click an unsere abstrakte Hook-Methode weiterleiten
        simulationCanvas.setOnMouseClicked(this::handleCanvasClick);

        // Initial-State für Undo/Redo
        updateEditorButtons();
    }

    /**
     * Flash-Effekt für Buttons
     */
    private void flashButton(Button btn) {
        String orig = btn.getStyle();
        btn.setStyle(orig + ";-fx-background-color:lightgray;");
        new PauseTransition(Duration.millis(150))
                .playFromStart();
        PauseTransition pt = new PauseTransition(Duration.millis(200));
        pt.setOnFinished(ev -> btn.setStyle(orig));
        pt.play();
    }

    // → Hooks, die die Subklassen implementieren müssen:
    protected abstract boolean canUndo();

    protected abstract boolean canRedo();

    protected abstract void undo();

    protected abstract void redo();

    protected abstract void onBack();

    protected void initializeWorld() {
        world = new World(PhysicsConfig.GRAVITY);

        // Renderer initialisieren
        gridRenderer = new GridRenderer(simulationCanvas.getGraphicsContext2D());
        physicsRenderer = new PhysicsRenderer(simulationCanvas.getGraphicsContext2D());
        physicsFactory = new PhysicsFactory(world);
        dragAndDropController = new DragAndDropController();

        createGround();
    }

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
        return mass * Math.abs(world.getGravity().y) * GameConfig.BALLOON_FORCE_MULTIPLIER;
    }


    private void updatePhysics() {
        world.step(
                PhysicsConfig.PHYSICS_STEP,
                PhysicsConfig.VELOCITY_ITERATIONS,
                PhysicsConfig.POSITION_ITERATIONS
        );
    }

    protected void createGround() {
        float groundWidth = (float) (simulationCanvas.getWidth() / PIXELS_PER_METER);
        physicsFactory.createGround(
                groundWidth / 2,
                PhysicsConfig.GROUND_Y_POSITION,
                groundWidth,
                PhysicsConfig.GROUND_HEIGHT
        );
    }

    protected void renderWorld() {
        gridRenderer.render(simulationCanvas.getWidth(), simulationCanvas.getHeight());

        Body body = world.getBodyList();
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

    }

    protected void createPhysicsItem(double screenX, double screenY, double angle, ItemType type, String itemId, boolean isMutable) {
        Vec2 physicsPos = CoordinateConverter.screenToPhysicsCoordinates(
                screenX,
                screenY,
                simulationCanvas.getHeight()
        );

        Body body = physicsFactory.createBody(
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

    public void redoPhysicsItem(float x, float y, double angle, ItemType type, String itemId, boolean isMutable) {

        Body body = physicsFactory.createBody(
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

    public void moveItem(Item item, Item itemBefore) {
        //Position des neuen Items finden, dass wir verschieben wollen
        float x = item.getX();
        float y = item.getY();
        Vec2 worldPoint = new Vec2(x, y);

        System.out.println("Ursprüngliche Koordinaten: x=" + x + ", y=" + y + " und Vec: " + worldPoint.x + ", " + worldPoint.y + " in Pixeln");

        // Alle Bodies in der Welt ausgeben
        for (Body body = world.getBodyList(); body != null; body = body.getNext()) {
            Vec2 pos = body.getPosition();
            System.out.println("Body Position: x=" + pos.x + ", y=" + pos.y);
        }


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
        selectedBody.setTransform(worldPointBefore, (float) angle);
        selectedBody.setLinearVelocity(new Vec2(0, 0));
        selectedBody.setAngularVelocity(0);
        renderWorld();
    }

    protected float[] getItemDimensions(ItemType type) {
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
            case NO_PLACE_ZONE:
            case WIN_ZONE:
                width = height = PhysicsConfig.ZONE_SIZE;
            default:
                width = height = PhysicsConfig.BOX_SIZE;
                break;
        }

        return new float[]{width, height};
    }

    protected void toggleSimulation() {
        isSimulating = !isSimulating;
        if (isSimulating) {
            gameLoop.start();
        } else {
            gameLoop.stop();
        }
        undoButton.setDisable(isSimulating);
        redoButton.setDisable(isSimulating);
        deletionModeToggle.setDisable(isSimulating);
    }

    protected boolean isWorldAtRest() {
        Body body = world.getBodyList();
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

    protected boolean isInNoPlaceZone(double x, double y, float width, float height) {
        Body body = world.getBodyList();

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

    private boolean checkStandardCollision(Vec2 worldPos, Vec2 zonePos, float width, float height) {
        float halfWidth = (width / PhysicsConfig.PIXELS_PER_METER) / 2;
        float halfHeight = (height / PhysicsConfig.PIXELS_PER_METER) / 2;
        float zoneHalfSize = PhysicsConfig.ZONE_SIZE / 2;  // Keine Verdoppelung mehr nötig

        return Math.abs(worldPos.x - zonePos.x) < (zoneHalfSize + halfWidth) &&
                Math.abs(worldPos.y - zonePos.y) < (zoneHalfSize + halfHeight);
    }

    private boolean checkBucketCollision(Vec2 worldPos, Vec2 zonePos) {
        float totalWidth = PhysicsConfig.BUCKET_WIDTH + (2 * PhysicsConfig.BUCKET_WALL_THICKNESS);
        float totalHeight = PhysicsConfig.BUCKET_HEIGHT;
        float zoneHalfSize = PhysicsConfig.ZONE_SIZE / 2;  // Keine Verdoppelung mehr nötig

        return Math.abs(worldPos.x - zonePos.x) < (zoneHalfSize + totalWidth / 2) &&
                Math.abs((worldPos.y + totalHeight / 2) - zonePos.y) < (zoneHalfSize + totalHeight / 2);
    }

    protected void resetSimulation() {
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
        deletionModeToggle.setSelected(false);
        deletionModeToggle.setDisable(true);

        renderWorld();
    }

    protected void stopSimulation() {
        isSimulating = false;
        gameLoop.stop();
    }

    @FXML
    public void handleCanvasClick(MouseEvent e) {
        if (isSimulating) return;

        if (e.getButton() == MouseButton.SECONDARY) {
            onRotate(e);
            System.out.println("Rechte Maustaste wurde geklickt. Rotiere.");
        } else if (e.getButton() == MouseButton.PRIMARY && deletionModeToggle.isSelected()) {
            onDelete(e);
            System.out.println("Linke Maustaste wurde geklickt und Löschmodus ist aktiv. Lösche.");
        } else if (e.getButton() == MouseButton.PRIMARY) {
            onPlace(e);
            System.out.println("Linke Maustaste wurde geklickt. Platziere neues Objekt.");
        }
    }

    // onPlace hat eigene Logik in LevelController vs. SandboxController, daher abstract
    protected abstract void onPlace(MouseEvent e);

    protected void onDelete(MouseEvent e) {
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
        deletionModeToggle.setSelected(false);
    }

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
        b.setTransform(pos, newA);
        Item after = new Item(
                PhysicsFactory.getItemType(b),
                pos.x, pos.y, newA, b.getUserData().toString()
        );
        undoRedoController.addAction(new Action(after, before, "move"));

        updateEditorButtons();
        renderWorld();
    }

    void updateEditorButtons() {
        undoButton.setDisable(!undoRedoController.canUndo());
        redoButton.setDisable(!undoRedoController.canRedo());
        // Löschmodus nur aktiv, wenn mindestens undo möglich ist
        deletionModeToggle.setDisable(!canUndo());
    }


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

            physicsFactory.destroyBody(selectedBody);
        }


        renderWorld();
    }

    protected Body findBodyAtPoint(Vec2 worldPoint) {
        for (Body body = world.getBodyList(); body != null; body = body.getNext()) {
            if (body.getFixtureList().testPoint(worldPoint)) {
                return body;
            }
        }
        return null;
    }


    protected void createBodyWithOverlay(Body body) {
        // Größe des Overlays basierend auf dem Body-Typ
        ItemType type = PhysicsFactory.getItemType(body);
        float[] dimensions = getItemDimensions(type);
        double width = dimensions[0] * PhysicsConfig.PIXELS_PER_METER;
        double height = dimensions[1] * PhysicsConfig.PIXELS_PER_METER;

        TransparentOverlay overlay = new TransparentOverlay(body, width, height);
        overlay.setController(this);
        dragAndDropController.makeDraggable(overlay, body);
        dragLayer.getChildren().add(overlay);

        // Position aktualisieren
        updateOverlayPosition(overlay, body);
    }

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

    public void handleRightClick(MouseEvent event, double screenX, double screenY) {
        // 1) Bildschirm→Physik-Koordinaten
        Vec2 worldPoint = CoordinateConverter.screenToPhysicsCoordinates(
                screenX, screenY, simulationCanvas.getHeight()
        );

        // 2) Body suchen und null-check
        Body selectedBody = findBodyAtPoint(worldPoint);
        if (selectedBody == null || !PhysicsFactory.isMutable(selectedBody)) {
            return;
        }

        // 3) Vorherigen Zustand speichern
        Vec2 oldPos = selectedBody.getPosition();
        float oldAngle = selectedBody.getAngle();
        ItemType type = PhysicsFactory.getItemType(selectedBody);
        Item before = new Item(type, oldPos.x, oldPos.y, oldAngle, selectedBody.getUserData().toString());

        // 4) Body um 22.5° rotieren
        float newAngle = (float) (oldAngle + Math.toRadians(22.5));
        selectedBody.setTransform(oldPos, newAngle);
        selectedBody.setLinearVelocity(new Vec2(0, 0));
        selectedBody.setAngularVelocity(0);

        // 5) Action anlegen
        Item after = new Item(type, oldPos.x, oldPos.y, newAngle, selectedBody.getUserData().toString());
        undoRedoController.addAction(new Action(after, before, "move"));

        // 6) UI aktualisieren
        renderWorld();
    }

}
