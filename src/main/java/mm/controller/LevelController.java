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
import mm.model.physics.PhysicsFactory;
import mm.service.LevelService;
import mm.service.NavigationService;
import mm.view.renderer.GridRenderer;
import mm.view.renderer.PhysicsRenderer;
import org.jbox2d.common.Vec2;
import org.jbox2d.dynamics.Body;
import org.jbox2d.dynamics.World;

import static mm.config.PhysicsConfig.PIXELS_PER_METER;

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
    private Level currentLevel;

    private static final long MAX_SIMULATION_TIME = 10_000; // 10 Sekunden
    private long simulationStartTime;
    private AnimationTimer timerAnimation;
    private static final long REST_DURATION = 1000; // 1 Sekunde Ruhezeit
    private Long restStartTime = null;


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
            setupTimerAnimation();

            // Zeichne initial einmal
            renderWorld();
            System.out.println("LevelController Initialisierung abgeschlossen");
        } catch (Exception e) {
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

    private void setupTimerAnimation() {
        timerAnimation = new AnimationTimer() {
            @Override
            public void handle(long now) {
                if (isSimulating) {
                    long elapsedTime = System.currentTimeMillis() - simulationStartTime;
                    long remainingTime = Math.max(0, (MAX_SIMULATION_TIME - elapsedTime) / 1000);
                    simulateButton.setText("Simulation (" + remainingTime + "s)");

                    if (elapsedTime >= MAX_SIMULATION_TIME) {
                        handleTimeOut();
                    }

                    // Prüfe auf "Ruhe"-Zustand
                    if (isWorldAtRest()) {
                        if (restStartTime == null) {
                            restStartTime = System.currentTimeMillis();
                        } else if (System.currentTimeMillis() - restStartTime >= REST_DURATION) {
                            stopSimulation();
                            checkWinCondition();
                        }
                    } else {
                        restStartTime = null;
                    }
                }
            }
        };
    }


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

    private void handleTimeOut() {
        stopSimulation();
        Platform.runLater(() -> {
            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle("Nicht geschafft");
            alert.setHeaderText("Leider nicht gewonnen");
            alert.setContentText("Die Zeit ist abgelaufen. Versuchen Sie es noch einmal!");
            alert.showAndWait();
            resetSimulation();
        });
    }


    private void stopSimulation() {
        isSimulating = false;
        gameLoop.stop();
        timerAnimation.stop();
        simulateButton.setText("Simulate");
    }


    private void createGround() {
        float groundWidth = (float) (simulationCanvas.getWidth() / PIXELS_PER_METER);
        Body ground = physicsFactory.createGround(
                groundWidth / 2,
                PhysicsConfig.GROUND_Y_POSITION,
                groundWidth,
                PhysicsConfig.GROUND_HEIGHT
        );
    }

    private void createPhysicsObjectFixed(double screenX, double screenY, ItemType type) {
        // Umrechnung von Bildschirm- in Physik-Koordinaten
        float physicsX = (float) (screenX / PIXELS_PER_METER);
        float physicsY = (float) ((simulationCanvas.getHeight() - screenY) / PIXELS_PER_METER);

        Body body = physicsFactory.createBody(physicsX, physicsY, simulationCanvas.getHeight(), type);
        body.setUserData(type);

        renderWorld();
    }

    private void createPhysicsObjectPlaced(double screenX, double screenY, ItemType type) {
        // Umrechnung von Bildschirm- in Physik-Koordinaten
        float physicsX = (float) (screenX / PIXELS_PER_METER);
        float physicsY = (float) ((simulationCanvas.getHeight() - screenY) / PIXELS_PER_METER);

        Body body = physicsFactory.createBody(physicsX, physicsY, simulationCanvas.getHeight(), type);
        body.setUserData(type);

        // Generiere eine eindeutige ID für das neue Item
        String itemId = "dynamic_" + System.currentTimeMillis() + "_" + Math.random();

        // Füge das Item zum Level hinzu
        Item item = new Item(type, physicsX, physicsY, itemId);
        currentLevel.addPlacedItem(item);

        renderWorld();
    }


    private void initializeControls() {
        simulateButton.setOnAction(e -> toggleSimulation());
        resetButton.setOnAction(e -> resetSimulation());
        backButton.setOnAction(e -> navigationService.showMenu());

        simulationCanvas.setOnMouseClicked(e -> handleCanvasClick(e));
    }

    //Setter für currentLevelName
    public void setCurrentLevelName(String levelName) {
        this.currentLevelName = levelName;
        initializeItemTypes(); //kann erst ausgefuehrt werden, wenn der Levelname gesetzt ist
        createfixedItems();
    }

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

    private void createfixedItems() {
        if (currentLevelName == null) {
            throw new IllegalStateException("Levelname wurde nicht gesetzt");
        }
        Level level = levelService.loadLevel(currentLevelName);

        for (Item item : level.getFixedItems()) {
            createPhysicsObjectFixed(
                    item.getPositionX() * PIXELS_PER_METER,
                    simulationCanvas.getHeight() - (item.getPositionY() * PIXELS_PER_METER),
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


    /**
     * Handles the mouse click event on the canvas. This method determines the selected item type,
     * calculates its dimensions based on its type, and places the object on the canvas if the placement
     * is valid. If the maximum allowable number of items of that type has been reached or the placement
     * is within a restricted area, the placement will not occur.
     *
     * @param e the MouseEvent triggered when the user clicks on the canvas
     */
    private void handleCanvasClick(javafx.scene.input.MouseEvent e) {
        if (!isSimulating) {
            ItemType selectedType = itemTypeList.getSelectionModel().getSelectedItem();
            if (selectedType != null && canPlaceMoreOfType(selectedType)) {
                // Hole die korrekten Dimensionen aus PhysicsConfig basierend auf dem ItemType
                float width = 0;
                float height = 0;

                switch (selectedType) {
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
                        width = height = 2 * PhysicsConfig.LOG_RADIUS; // Für kreisförmige Objekte Durchmesser = 2 * Radius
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
                        // Berücksichtige die zusätzliche Breite durch die Wanddicke
                        width = PhysicsConfig.BUCKET_WIDTH + (2 * PhysicsConfig.BUCKET_WALL_THICKNESS);
                        height = PhysicsConfig.BUCKET_HEIGHT;
                        break;

                    default:
                        width = height = PhysicsConfig.BOX_SIZE; // Standardgröße für unbekannte Typen
                        break;
                }

                if (!isInNoPlaceZone(e.getX(), e.getY(), width * PIXELS_PER_METER, height * PIXELS_PER_METER)) {
                    createPhysicsObjectPlaced(e.getX(), e.getY(), selectedType);

                    // Entferne Typ aus Liste, wenn das Limit erreicht wurde
                    if (!canPlaceMoreOfType(selectedType)) {
                        itemTypeList.getItems().remove(selectedType);
                        itemTypeList.getSelectionModel().clearSelection();
                    }
                } else {
                    System.out.println("Objekt kann nicht in der NoPlaceZone platziert werden!");
                }
            } else {
                System.out.println("Maximale Anzahl für " + selectedType + " erreicht.");
            }
        }
    }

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


    private boolean isInNoPlaceZone(double x, double y, float width, float height) {
        Body body = world.getBodyList();
        while (body != null) {
            Object userData = body.getUserData();
            if (userData instanceof ItemType && userData == ItemType.NO_PLACE_ZONE) {
                Vec2 position = body.getPosition();
                float worldX = (float) (x / PIXELS_PER_METER);
                float worldY = (float) ((simulationCanvas.getHeight() - y) / PIXELS_PER_METER);

                ItemType selectedType = itemTypeList.getSelectionModel().getSelectedItem();
                if (selectedType == ItemType.BUCKET) {
                    // Berechne die Kollision basierend auf der gesamten Höhe des Eimers
                    float totalWidth = PhysicsConfig.BUCKET_WIDTH + (2 * PhysicsConfig.BUCKET_WALL_THICKNESS);
                    float totalHeight = PhysicsConfig.BUCKET_HEIGHT;

                    // Prüfe die Kollision mit der Zone, berücksichtige dabei die volle Höhe des Eimers
                    if (Math.abs(worldX - position.x) < (PhysicsConfig.ZONE_SIZE + totalWidth / 2) &&
                            Math.abs((worldY + totalHeight / 2) - position.y) < (PhysicsConfig.ZONE_SIZE + totalHeight / 2)) {
                        return true;
                    }
                } else {
                    // Standardprüfung für andere Objekte
                    float halfWidth = (width / PIXELS_PER_METER) / 2;
                    float halfHeight = (height / PIXELS_PER_METER) / 2;
                    if (Math.abs(worldX - position.x) < (PhysicsConfig.ZONE_SIZE + halfWidth) &&
                            Math.abs(worldY - position.y) < (PhysicsConfig.ZONE_SIZE + halfHeight)) {
                        return true;
                    }
                }
            }
            body = body.getNext();
        }
        return false;
    }


    private void checkWinCondition() {
        // Die Überprüfung in eine separate Methode auslagern
        WinCheckResult result = checkWinStatus();

        Platform.runLater(() -> {
            Alert alert = new Alert(Alert.AlertType.INFORMATION);

            if (result.isWin()) {
                alert.setTitle("Level geschafft!");
                alert.setHeaderText("Glückwunsch!");
                alert.setContentText("Du hast das Level erfolgreich abgeschlossen!");
            } else {
                alert.setTitle("Nicht geschafft");
                alert.setHeaderText("Leider nicht gewonnen");
                alert.setContentText("Versuch es noch einmal!");
            }

            alert.showAndWait();
            resetSimulation();
        });
    }

    private static class WinCheckResult {
        private final boolean isWin;

        public WinCheckResult(boolean isWin) {
            this.isWin = isWin;
        }

        public boolean isWin() {
            return isWin;
        }
    }

    private WinCheckResult checkWinStatus() {
        Body winZoneBody = null;
        Body targetBody = null;
        String targetId = null;

        // Erst die WIN_ZONE und deren targetId finden
        for (Item item : currentLevel.getFixedItems()) {
            if (item.getItemType() == ItemType.WIN_ZONE) {
                targetId = item.getTargetId();
                break;
            }
        }

        // Finde die entsprechenden Bodies
        Body body = world.getBodyList();
        while (body != null) {
            if (body.getUserData() == ItemType.WIN_ZONE) {
                winZoneBody = body;
            } else if (body.getUserData() == ItemType.SOCCER_BALL) {
                targetBody = body;
            }
            body = body.getNext();
        }

        return new WinCheckResult(winZoneBody != null &&
                targetBody != null &&
                isBodyInWinZone(targetBody, winZoneBody));
    }


    private boolean isBodyInWinZone(Body targetBody, Body winZoneBody) {
        Vec2 winZonePos = winZoneBody.getPosition();
        Vec2 targetPos = targetBody.getPosition();

        // Größe der Win-Zone aus dem Level holen
        float zoneWidth = PhysicsConfig.ZONE_SIZE;
        float zoneHeight = PhysicsConfig.ZONE_SIZE;
        // Größe der Win-Zone aus dem Level holen
        for (Item item : currentLevel.getFixedItems()) {
            if (item.getItemType() == ItemType.WIN_ZONE) {
                // Fallback auf Standardwerte, wenn width oder height null sind
                zoneWidth = (item.getWidth() != null) ? item.getWidth() : PhysicsConfig.ZONE_SIZE;
                zoneHeight = (item.getHeight() != null) ? item.getHeight() : PhysicsConfig.ZONE_SIZE;
                break;
            }
        }


        // Prüfe ob das Zielobjekt innerhalb der Win-Zone ist
        return Math.abs(targetPos.x - winZonePos.x) < zoneWidth / 2 &&
                Math.abs(targetPos.y - winZonePos.y) < zoneHeight / 2;
    }


    private void unlockNextLevel() {
        int nextLevelId = currentLevel.getLevelId() + 1;
        // TODO: Speichere den Fortschritt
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