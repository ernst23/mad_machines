package mm.controller;

import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.input.DragEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.TransferMode;
import mm.config.PhysicsConfig;
import mm.model.Action;
import mm.model.Item;
import mm.model.ItemType;
import mm.model.Level;
import mm.model.physics.PhysicsFactory;
import mm.service.CoordinateConverter;
import mm.service.LevelService;
import mm.service.NavigationService;
import mm.view.renderer.TransparentOverlay;
import org.jbox2d.common.Vec2;
import org.jbox2d.dynamics.Body;

import java.util.List;
import java.util.Optional;

import static mm.config.PhysicsConfig.PIXELS_PER_METER;

public class SandboxController extends SimulationController {

    @FXML
    private Button simulateButton;
    @FXML
    private Button resetButton;
    @FXML
    private Button backButton;
    @FXML
    private Button saveButton;
    @FXML
    private Button loadButton;
    @FXML
    private ListView<ItemType> itemTypeList;
    @FXML
    private Button undoButton;
    @FXML
    private Button redoButton;
    @FXML
    private ToggleButton deletionModeToggle;

    private NavigationService navigationService;
    private UndoRedoController undoRedoController;
    private List<Action> actions = new java.util.ArrayList<>();
    private LevelService levelService;
    private static final String LEVEL_FOLDER = "src/main/resources/level";

    @FXML
    private void handleDragOver(DragEvent event) {
        event.acceptTransferModes(TransferMode.MOVE);
        event.consume();
    }

    @FXML
    private void handleDragDropped(DragEvent event) {
        if (!isSimulating) {
            Node source = (Node) event.getGestureSource();
            if (source instanceof TransparentOverlay) {
                TransparentOverlay overlay = (TransparentOverlay) source;
                Body body = overlay.getBody();

                // Erstelle Item mit alter Position für itemBefore
                Vec2 oldPos = body.getPosition();
                ItemType type = PhysicsFactory.getItemType(body);
                Item itemBefore = new Item(type, oldPos.x, oldPos.y, body.getAngle(), body.getUserData().toString());

                // Setze neue Position
                float worldX = (float) (event.getSceneX() / PhysicsConfig.PIXELS_PER_METER);
                float worldY = (float) ((simulationCanvas.getHeight() - event.getSceneY()) /
                        PhysicsConfig.PIXELS_PER_METER);

                body.setTransform(new Vec2(worldX, worldY), body.getAngle());
                body.setLinearVelocity(new Vec2(0, 0));
                body.setAngularVelocity(0);

                // Erstelle Item mit neuer Position
                Item itemAfter = new Item(type, worldX, worldY, body.getAngle(), body.getUserData().toString());

                // Füge Action hinzu
                Action action = new Action(itemAfter, itemBefore, "move");
                undoRedoController.addAction(action);

                event.setDropCompleted(true);
                renderWorld(); // Aktualisiere die Anzeige sofort
            }
            event.consume();
        }
    }

    @FXML
    private void initialize() {
        try {
            undoRedoController = new UndoRedoController();
            undoRedoController.setSandboxController(this);
            actions.add(new Action(null, "init"));
            undoRedoController.setActions(actions);
            // Basis-Initialisierung durch die Oberklasse
            initializeSimulation();

            // Delete-Button Farbe auf rot gewchseln, wenn DeleteMode aktiv ist
            deletionModeToggle.selectedProperty().addListener((obs, was, isNow) -> {
                if (isNow) {
                    deletionModeToggle.setStyle(
                            "-fx-background-color: #ff6b6b; -fx-text-fill: white;"
                    );
                } else {
                    deletionModeToggle.setStyle(
                            "-fx-background-color: white; -fx-text-fill: black;"
                    );
                }
            });

            initializeControls();
            initializeItemTypes();
            levelService = new LevelService();

        } catch (Exception e) {
            System.err.println("Fehler in initialize(): " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void initializeControls() {
        simulateButton.setOnAction(e -> toggleSimulation());
        resetButton.setOnAction(e -> resetSimulation());
        backButton.setOnAction(e -> navigationService.showMenu());
        saveButton.setOnAction(e -> saveLevelDialog());
        loadButton.setOnAction(e -> showLevelLoadDialog());
        redoButton.setOnAction(e -> undoRedoController.redo());
        undoButton.setOnAction(e -> undoRedoController.undo());
        simulationCanvas.setOnMouseClicked(this::handleCanvasClick);
    }

    private void initializeItemTypes() {
        itemTypeList.getItems().addAll(ItemType.values());
        itemTypeList.getSelectionModel().selectFirst();
    }

    @Override
    protected void toggleSimulation() {
        super.toggleSimulation();
        simulateButton.setText(isSimulating ? "Pause" : "Simulate");
    }

    @Override
    protected void resetSimulation() {
        super.resetSimulation();
        simulateButton.setText("Simulate");
        itemTypeList.getItems().clear();
        initializeItemTypes();
    }

    @Override
    public void handleCanvasClick(MouseEvent e) {
        if (isSimulating) return;

        // Rechtsklick → Rotation
        if (e.getButton() == MouseButton.SECONDARY) {
            handleRightClick(e, e.getX(), e.getY());
            return;
        }

        // Linksklick + Löschen-Modus → Löschen
        if (e.getButton() == MouseButton.PRIMARY && deletionModeToggle.isSelected()) {
            handleDeletion(e.getX(), e.getY());
            deletionModeToggle.setSelected(false);
            return;
        }

        // Linksklick ohne Löschen → Platzieren
        if (e.getButton() == MouseButton.PRIMARY) {
            ItemType type = itemTypeList.getSelectionModel().getSelectedItem();
            if (type == null) {
                System.out.println("Kein Objekttyp ausgewählt.");
                return;
            }
            // Physik-Koords
            Vec2 phys = CoordinateConverter.screenToPhysicsCoordinates(
                    e.getX(), e.getY(), simulationCanvas.getHeight()
            );
            String id = "sandbox_" + System.currentTimeMillis() + "_" + Math.random();
            createPhysicsItem(e.getX(), e.getY(), 0, type, id, true);
            Item placed = new Item(type, phys.x, phys.y, 0, id);
            undoRedoController.addAction(new Action(placed, "place"));
        }
    }


    private void saveLevelDialog() {
        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle("Level speichern");
        dialog.setHeaderText("Geben Sie einen Namen für das Level ein");
        dialog.setContentText("Level-Name:");

        Optional<String> result = dialog.showAndWait();
        result.ifPresent(name -> {
            try {

                levelService.saveLevel(name, world);
            } catch (Exception e) {
                System.err.println("Fehler beim Speichern: " + e.getMessage());
            }
        });
    }


    private void showLevelLoadDialog() {
        levelService = new LevelService(); // Neue Instanz für frische Liste
        List<String> levelNames = levelService.getAvailableLevels();
        if (levelNames.isEmpty()) {
            System.out.println("Keine Level verfügbar");
            return;
        }

        // Dialog erstellen
        Dialog<String> dialog = new Dialog<>();
        dialog.setTitle("Level laden");
        dialog.setHeaderText("Wählen Sie ein Level aus");

        // Buttons konfigurieren
        ButtonType loadButtonType = new ButtonType("Laden", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelButtonType = new ButtonType("Abbrechen", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().addAll(loadButtonType, cancelButtonType);

        // ListView erstellen und konfigurieren
        ListView<String> listView = new ListView<>();
        listView.getItems().addAll(levelNames);
        listView.setPrefWidth(200);
        listView.setPrefHeight(300);

        // ListView dem Dialog hinzufügen
        dialog.getDialogPane().setContent(listView);

        // Ergebnis-Konverter setzen
        dialog.setResultConverter(dialogButton -> {
            if (dialogButton == loadButtonType) {
                return listView.getSelectionModel().getSelectedItem();
            }
            return null;
        });

        // Dialog anzeigen und Ergebnis verarbeiten
        Optional<String> result = dialog.showAndWait();
        result.ifPresent(levelName -> {
            try {
                resetSimulation();
                Level level = levelService.loadLevel(levelName);
                for (Item item : level.getItems()) {
                    createPhysicsItem(
                            item.getX() * PIXELS_PER_METER,
                            simulationCanvas.getHeight() - (item.getY() * PIXELS_PER_METER),
                            item.getAngle(),
                            item.getType(),
                            item.getId(),
                            true
                    );
                }
            } catch (Exception e) {
                System.err.println("Fehler beim Laden des Levels: " + e.getMessage());
            }
        });
    }

    public void setNavigationService(NavigationService navigationService) {
        this.navigationService = navigationService;
    }

    @Override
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


    //Methode die es erlaubt, dass über NoPlaceZones und WinZones Objekte platziert werden, ähnlich zu handleCanvasClick
    @Override
    public void handlePrimaryClick(MouseEvent event, double screenX, double screenY) {
        Vec2 worldPoint = CoordinateConverter.screenToPhysicsCoordinates(
                screenX,
                screenY,
                simulationCanvas.getHeight()
        );

        // Finden Sie den Body an dieser Position
        Body selectedBody = findBodyAtPoint(worldPoint);
        ItemType type = PhysicsFactory.getItemType(selectedBody);
        if (type == ItemType.WIN_ZONE || type == ItemType.NO_PLACE_ZONE) {
            if (!isSimulating) {
                ItemType selectedType = itemTypeList.getSelectionModel().getSelectedItem();
                if (selectedType != null) {
                    double angle = 0; // baseline: place without rotation
                    String itemId = "sandbox_" + System.currentTimeMillis() + "_" + Math.random();
                    createPhysicsItem(screenX, screenY, angle, selectedType, itemId, true);
                    Vec2 physicsPos = CoordinateConverter.screenToPhysicsCoordinates(screenX, screenY, simulationCanvas.getHeight());
                    Item item = new Item(selectedType, physicsPos.x, physicsPos.y, angle, itemId);
                    Action action = new Action(item, "place");
                    undoRedoController.addAction(action);
                }
            }
        }
    }

    /**
     * Entfernt ein anklickbares Objekt und schreibt die Aktion in Undo/Redo.
     */
    private void handleDeletion(double screenX, double screenY) {
        // 1) Bildschirm → Physik-Koordinaten
        Vec2 worldPoint = CoordinateConverter.screenToPhysicsCoordinates(
                screenX, screenY, simulationCanvas.getHeight()
        );

        // 2) Körper unter Maus finden
        Body selectedBody = findBodyAtPoint(worldPoint);
        if (selectedBody == null || !PhysicsFactory.isMutable(selectedBody)) {
            return;
        }

        // 3) Undo-Action anlegen
        Vec2 pos = selectedBody.getPosition();
        ItemType type = PhysicsFactory.getItemType(selectedBody);
        Item deleted = new Item(type, pos.x, pos.y, selectedBody.getAngle(), selectedBody.getUserData().toString());
        undoRedoController.addAction(new Action(deleted, "remove"));
        //updateUndoRedoButtons();  // falls du im Sandbox auch Buttons aktualisierst

        // 4) Körper + Overlay + Render entfernen
        removePhysicsItem(pos.x, pos.y);

        // 5) evtl. ListView o.Ä. aktualisieren
        // itemTypeList.refresh(); // nur falls du eine Liste hast
    }

}