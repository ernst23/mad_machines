package mm.controller;

import javafx.animation.AnimationTimer;
import javafx.fxml.FXML;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Button;
import javafx.scene.control.ListView;
import javafx.scene.paint.Color;
import mm.config.PhysicsConfig;
import mm.model.ItemType;
import mm.model.physics.PhysicsFactory;
import mm.service.NavigationService;
import mm.view.renderer.PhysicsRenderer;
import org.jbox2d.common.Vec2;
import org.jbox2d.dynamics.Body;
import org.jbox2d.dynamics.World;

public class LevelEditorController {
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

    private NavigationService navigationService;
    private World world;
    private boolean isSimulating = false;
    private AnimationTimer gameLoop;
    private PhysicsRenderer physicsRenderer;
    private PhysicsFactory physicsFactory;

    @FXML
    private void initialize() {

        // Binde die Canvas-Größe an den Parent (StackPane) mit etwas Abstand
        simulationCanvas.setWidth(PhysicsConfig.CANVAS_WIDTH);
        simulationCanvas.setHeight(PhysicsConfig.CANVAS_HEIGHT);

        initializeWorld();
        initializeControls();
        initializeItemTypes();
        setupGameLoop();

        // Zeichne initial einmal
        renderWorld();

    }

    private void initializeWorld() {
        world = new World(PhysicsConfig.GRAVITY);

        physicsRenderer = new PhysicsRenderer(simulationCanvas.getGraphicsContext2D());
        physicsFactory = new PhysicsFactory(world);  // Initialisiere PhysicsFactory VOR createGround()

        // Erstelle Boden
        createGround();
    }

    private void createGround() {
        float groundWidth = (float) (simulationCanvas.getWidth() / PhysicsConfig.PIXELS_PER_METER);
        Body ground = physicsFactory.createGround(
                groundWidth / 2,
                PhysicsConfig.GROUND_Y_POSITION,
                groundWidth,
                PhysicsConfig.GROUND_HEIGHT
        );
    }

    private void createPhysicsObject(double screenX, double screenY, ItemType type) {
        // Umrechnung von Bildschirm- in Physik-Koordinaten
        float physicsX = (float) (screenX / PhysicsConfig.PIXELS_PER_METER);
        float physicsY = (float) ((simulationCanvas.getHeight() - screenY) / PhysicsConfig.PIXELS_PER_METER);

        Body body = physicsFactory.createBody(physicsX, physicsY, simulationCanvas.getHeight(), type);
        body.setUserData(type);

        renderWorld();
    }


    private void initializeControls() {
        simulateButton.setOnAction(e -> toggleSimulation());
        resetButton.setOnAction(e -> resetSimulation());
        backButton.setOnAction(e -> navigationService.showMenu());

        simulationCanvas.setOnMouseClicked(e -> handleCanvasClick(e));
    }

    private void initializeItemTypes() {
        itemTypeList.getItems().addAll(ItemType.values());
        itemTypeList.getSelectionModel().selectFirst();
    }

    private void setupGameLoop() {
        gameLoop = new AnimationTimer() {
            @Override
            public void handle(long now) {
                if (isSimulating) {
                    // Aktualisiere Ballons
                    Body body = world.getBodyList();
                    while (body != null) {
                        if (body.getUserData() == ItemType.BALLOON) {
                            float mass = body.getMass();
                            float upForce = (mass * Math.abs(world.getGravity().y) * 1.5f);
                            body.applyForceToCenter(new Vec2(0, upForce));
                        }
                        body = body.getNext();
                    }

                    world.step(
                            PhysicsConfig.PHYSICS_STEP,
                            PhysicsConfig.VELOCITY_ITERATIONS,
                            PhysicsConfig.POSITION_ITERATIONS
                    );
                    renderWorld();
                }
            }
        };
    }

    private void toggleSimulation() {
        isSimulating = !isSimulating;
        if (isSimulating) {
            simulateButton.setText("Pause");
            gameLoop.start();
        } else {
            simulateButton.setText("Simulate");
            gameLoop.stop();
        }
    }

    private void resetSimulation() {
        isSimulating = false;
        simulateButton.setText("Simulate");
        gameLoop.stop();
        initializeWorld();
        renderWorld();
    }

    private void renderWorld() {
        GraphicsContext gc = simulationCanvas.getGraphicsContext2D();

        // Zeichne einen weißen Hintergrund
        gc.setFill(Color.WHITE);
        gc.fillRect(0, 0, simulationCanvas.getWidth(), simulationCanvas.getHeight());

        // Optional: Zeichne ein Raster für bessere Orientierung
        gc.setStroke(Color.LIGHTGRAY);
        gc.setLineWidth(0.5);
        double gridSize = 30; // Ein Grid-Quadrat = 1 Meter

        // Vertikale Linien
        for (double x = 0; x <= simulationCanvas.getWidth(); x += gridSize) {
            gc.strokeLine(x, 0, x, simulationCanvas.getHeight());
        }

        // Horizontale Linien
        for (double y = 0; y <= simulationCanvas.getHeight(); y += gridSize) {
            gc.strokeLine(0, y, simulationCanvas.getWidth(), y);
        }

        // Zeichne alle Körper in der Welt
        Body body = world.getBodyList();
        while (body != null) {
            physicsRenderer.render(body);
            body = body.getNext();
        }
    }


    private void handleCanvasClick(javafx.scene.input.MouseEvent e) {
        if (!isSimulating) {
            ItemType selectedType = itemTypeList.getSelectionModel().getSelectedItem();
            if (selectedType != null) {
                createPhysicsObject(e.getX(), e.getY(), selectedType);
            }
        }
    }

    public void setNavigationService(NavigationService navigationService) {
        this.navigationService = navigationService;
    }
}