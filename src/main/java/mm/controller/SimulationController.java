package mm.controller;

import javafx.animation.AnimationTimer;
import javafx.fxml.FXML;
import javafx.scene.canvas.Canvas;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Pane;
import mm.config.GameConfig;
import mm.config.PhysicsConfig;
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

import static mm.config.PhysicsConfig.PIXELS_PER_METER;

public abstract class SimulationController {
    @FXML
    protected Canvas simulationCanvas;
    @FXML
    protected Pane dragLayer;

    protected World world;
    protected boolean isSimulating = false;
    protected AnimationTimer gameLoop;
    protected PhysicsRenderer physicsRenderer;
    protected PhysicsFactory physicsFactory;
    protected GridRenderer gridRenderer;
    private DragAndDropController dragAndDropController;


    private long lastUpdateTime = 0;
    private static final double TARGET_TIME_PER_FRAME = GameConfig.TARGET_TIME_PER_FRAME;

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

        initializeWorld();
        setupPhysicsSimulationLoop();

        // Initial zeichnen
        renderWorld();
    }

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

        renderWorld();
    }

    protected void stopSimulation() {
        isSimulating = false;
        gameLoop.stop();
    }

    public abstract void handleCanvasClick(javafx.scene.input.MouseEvent e);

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

    //beim rechtsclick soll der Angle eines Items um 30 erhöht werden
    public abstract void handleRightClick(MouseEvent event, double absoluteX, double absoluteY);

    public abstract void handlePrimaryClick(MouseEvent event, double screenX, double screenY);
}
