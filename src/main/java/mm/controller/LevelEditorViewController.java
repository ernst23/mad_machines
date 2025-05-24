package mm.controller;

import javafx.animation.AnimationTimer;
import javafx.fxml.FXML;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Button;
import javafx.scene.control.ListView;
import mm.model.ItemType;
import mm.service.NavigationService;
import mm.service.PhysicsFactory;
import mm.service.WorldRenderer;
import org.jbox2d.common.Vec2;
import org.jbox2d.dynamics.Body;
import org.jbox2d.dynamics.World;

public class LevelEditorViewController {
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
    private WorldRenderer worldRenderer;
    private PhysicsFactory physicsFactory;

    private static final float PIXELS_PER_METER = 30.0f;
    private static final Vec2 GRAVITY = new Vec2(0, -9.81f);

    @FXML
    private void initialize() {

        // Binde die Canvas-Größe an den Parent (StackPane) mit etwas Abstand
        simulationCanvas.setWidth(600);
        simulationCanvas.setHeight(500);


        initializeWorld();
        initializeControls();
        initializeItemTypes();
        setupGameLoop();

        // Zeichne initial einmal
        renderWorld();

    }

    private void initializeWorld() {
        world = new World(GRAVITY);
        worldRenderer = new WorldRenderer(simulationCanvas.getGraphicsContext2D());
        physicsFactory = new PhysicsFactory(world);  // Initialisiere PhysicsFactory VOR createGround()

        // Erstelle Boden
        createGround();
    }

    private void createGround() {
        float groundY = 1.0f; // 1 Meter vom unteren Rand
        float groundWidth = (float) (simulationCanvas.getWidth() / PIXELS_PER_METER);
        float groundHeight = 0.2f; // 20cm dick

        Body ground = physicsFactory.createGround(groundWidth / 2, groundY, groundWidth, groundHeight);
        ground.setUserData(ItemType.PLANK); // Damit der Renderer weiß, wie er es zeichnen soll
    }

    private void createPhysicsObject(double x, double y, ItemType type) {
        // Erstelle Physik-Objekt an Mausposition
        Body body = physicsFactory.createBody(x, y, simulationCanvas.getHeight(), type);
        body.setUserData(type);

        // Zeichne sofort neu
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
                    world.step(1.0f / 60.0f, 8, 3);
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

        // Lösche den Canvas
        gc.clearRect(0, 0, simulationCanvas.getWidth(), simulationCanvas.getHeight());

        // Zeichne alle Körper in der Welt
        Body body = world.getBodyList();
        while (body != null) {
            worldRenderer.render(body);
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