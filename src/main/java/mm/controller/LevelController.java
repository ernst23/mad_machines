package mm.controller;

import javafx.animation.AnimationTimer;
import javafx.fxml.FXML;
import javafx.scene.canvas.Canvas;
import javafx.scene.control.Button;
import javafx.scene.control.ListView;
import mm.config.PhysicsConfig;
import mm.model.Item;
import mm.model.ItemType;
import mm.model.physics.PhysicsFactory;
import mm.model.Level;
import mm.service.NavigationService;
import mm.service.LevelService;
import mm.view.renderer.GridRenderer;
import mm.view.renderer.PhysicsRenderer;
import org.jbox2d.common.Vec2;
import org.jbox2d.dynamics.Body;
import org.jbox2d.dynamics.World;

import java.util.List;

import static mm.model.ItemType.BOX;

/**
 * The type Level editor controller.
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
    private World world;
    private boolean isSimulating = false;
    private AnimationTimer gameLoop;
    private PhysicsRenderer physicsRenderer;
    private PhysicsFactory physicsFactory;
    private GridRenderer gridRenderer;
    private String currentLevelName;

    @FXML
    private void initialize() {
        try {
            System.out.println("LevelController Initialisierung startet");

            levelService = new LevelService();

            // Binde die Canvas-Größe an den Parent (StackPane) mit etwas Abstand
            simulationCanvas.setWidth(PhysicsConfig.CANVAS_WIDTH);
            simulationCanvas.setHeight(PhysicsConfig.CANVAS_HEIGHT);

            initializeWorld();
            initializeControls();
            setupGameLoop();

            // Zeichne initial einmal
            renderWorld();
            System.out.println("LevelController Initialisierung abgeschlossen");
        }catch(Exception e) {
            System.err.println("Fehler in initialize(): " + e.getMessage());
            e.printStackTrace();
        }


    }

    private void initializeWorld() {
        world = new World(PhysicsConfig.GRAVITY);

        // Renderer initialisieren
        gridRenderer = new GridRenderer(simulationCanvas.getGraphicsContext2D());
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

    //Setter für currentLevelName
    public void setCurrentLevelName(String levelName){
        this.currentLevelName = levelName;
        initializeItemTypes(); //kann erst ausgefuehrt werden, wenn der Levelname gesetzt ist
        createfixedItems();
    }

    private void initializeItemTypes() {
        if(currentLevelName  == null){
            throw new IllegalStateException("Levelname wurde nicht gesetzt");
        }
        Level level = levelService.loadLevel(currentLevelName);

        itemTypeList.getItems().addAll(level.getAllowedItems());
        itemTypeList.getSelectionModel().selectFirst();
    }

    private void createfixedItems(){
        if(currentLevelName  == null){
            throw new IllegalStateException("Levelname wurde nicht gesetzt");
        }
        Level level = levelService.loadLevel(currentLevelName);

        for(Item item : level.getFixedItems()) {
            createPhysicsObject(
                    item.getPositionX() * PhysicsConfig.PIXELS_PER_METER, // Konvertiere von Physik- zu Bildschirmkoordinaten
                    simulationCanvas.getHeight() - (item.getPositionY() * PhysicsConfig.PIXELS_PER_METER), // Y-Koordinate umrechnen
                    item.getItemType()
            );
        }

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
        createfixedItems();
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


    private void handleCanvasClick(javafx.scene.input.MouseEvent e) {
        if (!isSimulating) {
            ItemType selectedType = itemTypeList.getSelectionModel().getSelectedItem();
            if (selectedType != null) {
                createPhysicsObject(e.getX(), e.getY(), selectedType);
            }
        }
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