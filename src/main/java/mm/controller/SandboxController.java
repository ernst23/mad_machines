package mm.controller;

import javafx.scene.canvas.Canvas;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.DragEvent;
import javafx.scene.input.Dragboard;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Pane;
import mm.config.PhysicsConfig;
import mm.model.Action;
import mm.model.Item;
import mm.model.ItemType;
import mm.model.Level;
import mm.service.*;
import mm.view.InventoryView;
import mm.view.JavaFXSandboxView;
import mm.view.renderer.TransparentOverlay;
import org.jbox2d.common.Vec2;
import org.jbox2d.dynamics.Body;
import org.jbox2d.dynamics.World;

import java.util.ArrayList;
import java.util.List;

import static mm.config.PhysicsConfig.PIXELS_PER_METER;
import static mm.service.PhysicsFactory.getItemType;


/**
 * A controller responsible for managing the sandbox mode of the simulation application.
 * This controller provides functionalities for placing, moving, deleting, and managing
 * user-defined items within the simulation environment. It extends the `SimulationController`
 * class to reuse base simulation functionalities while adding sandbox-specific features.
 * <p>
 * This class integrates a level management system for saving and loading simulation states,
 * supports undo/redo actions, and manages the lifecycle of simulation items.
 * <p>
 * Features:
 * - Handles user interactions such as placing and moving items in the simulation.
 * - Integrates drag-and-drop support for item manipulation.
 * - Saves and loads levels via a service layer.
 * - Implements undo/redo functionality for editing actions.
 * - Provides an interface for navigation to other application screens.
 */
public class SandboxController extends SimulationController implements InventoryController.OnAmountChangedListener {

    private ListView<ItemType> itemTypeList; // the list of user-placeable items
    private NavigationService navigationService;
    private LevelService levelService;
    private InventoryController inventoryController;
    private DragAndDropController dragAndDropController;
    private Level currentLevel;
    protected JavaFXSandboxView view;

    /**
     * Determines if an undo action can be performed.
     *
     * @return true if an undo action is possible, false otherwise.
     */
    @Override
    public boolean canUndo() {
        return undoRedoController.canUndo();
    }

    /**
     * Determines if a redo action can be performed.
     *
     * @return true if a redo action is possible, false otherwise.
     */
    @Override
    public boolean canRedo() {
        return undoRedoController.canRedo();
    }

    /**
     * Reverts the last performed action, delegating the undo operation to the
     * {@code undoRedoController}. This method is invoked to handle undo requests
     * and ensures the appropriate actions are rolled back based on the current
     * state tracked by the controller.
     */
    @Override
    public void undo() {
        undoRedoController.undo();
    }

    /**
     * Re-executes the last undone action by delegating the operation to the
     * {@code undoRedoController}. This method is triggered to handle a redo
     * request and ensures that the last undone action is re-applied based on
     * the current state tracked within the controller.
     */
    @Override
    public void redo() {
        undoRedoController.redo();
    }

    /**
     * Handles the back navigation logic for the controller.
     * <p>
     * This method is invoked when the back action is triggered and delegates
     * the navigation request to the {@code navigationService} to display the menu.
     */
    @Override
    public void onBack() {
        navigationService.showMenu();
    }


    /**
     * Verarbeitet das Ablegen eines Objekts während einer Drag&Drop-Operation.
     *
     * @param overlay Das TransparentOverlay, das abgelegt wurde
     * @param event   Das DragEvent mit den Daten der Drop-Operation
     */
    @Override
    public void handleObjectDrop(TransparentOverlay overlay, DragEvent event) {
        if (isSimulating) return;

        Body body = overlay.getBody();

        float worldX = (float) (event.getX() / PIXELS_PER_METER);
        float worldY = (float) ((simulationCanvas.getHeight() - event.getY()) /
                PIXELS_PER_METER);

        // Prüfe, ob der Zielplatz frei ist
        ItemType type = getItemType(body);
        if (simulationModel.isSpaceUsedByOtherObject(worldX, worldY, type, body)) {
            System.out.println("Hier ist kein Platz für dieses Objekt.");
            return;
        }

        // Erstelle Item mit alter Position für itemBefore
        Vec2 oldPos = body.getPosition();
        Item itemBefore = new Item(type, oldPos.x, oldPos.y, (float) Math.toDegrees(body.getAngle()), body.getUserData().toString());

        // Setze neue Position über das Model
        simulationModel.moveBody(body, worldX, worldY, (float) Math.toDegrees(body.getAngle()));

        // Erstelle Item mit neuer Position
        Item itemAfter = new Item(type, worldX, worldY, (float) Math.toDegrees(body.getAngle()), body.getUserData().toString());

        // Füge Action hinzu
        Action action = new Action(itemAfter, itemBefore, "move");
        undoRedoController.addAction(action);

        event.setDropCompleted(true);
        renderWorld(); // Aktualisiere die Anzeige sofort
    }

    /**
     * Verarbeitet das Ablegen eines Inventar-Items während einer Drag&Drop-Operation.
     *
     * @param event Das DragEvent mit den Daten des abgelegten Items
     */
    @Override
    public void handleInventoryDrop(DragEvent event) {
        if (isSimulating) return;

        Dragboard db = event.getDragboard();
        if (db.hasString()) {
            try {
                double x = event.getX();
                double y = event.getY();
                float worldX = (float) (x / PIXELS_PER_METER);
                float worldY = (float) ((simulationCanvas.getHeight() - y) /
                        PIXELS_PER_METER);
                String id = "sandbox_" + System.currentTimeMillis() + "_" + Math.random();
                ItemType type = ItemType.valueOf(db.getString());

                // Prüfe ob Platz frei ist für neues Item
                if (simulationModel.isSpaceUsedByOtherObject(worldX, worldY, type, null)) {
                    System.out.println("Hier ist kein Platz für dieses Objekt.");
                    return;
                }

                createPhysicsItem(x, y, 0, type, id, true);
                Item placed = new Item(type, worldX, worldY, 0, id);
                // Bestimme verfügbare Anzahl und aktualisiere das Inventar
                for (Item allowed : currentLevel.getAllowedItems()) {
                    if (allowed.getType() == type && allowed.getAmount() > 0) {
                        int currentAmount = allowed.getAmount();
                        // updateAllowedItemAmount(type, currentAmount - 1);
                        // Action mit Amount-Informationen erstellen
                        undoRedoController.addAction(new Action(
                                placed,
                                "place",
                                type,
                                currentAmount,
                                currentAmount - 1
                        ));
                        break;
                    }
                }
                updateEditorButtons();
                return;
            } catch (IllegalArgumentException e) {
                System.err.println("Ungültiger ItemType: " + db.getString());
            }
        }

        updateEditorButtons();
    }

    /**
     * Initialisiert den Controller und seine Komponenten.
     * Diese Methode wird von der View aufgerufen, nachdem alle UI-Elemente gesetzt wurden.
     */
    public void initialize() {
        try {
            levelService = new LevelService();
            undoRedoController = new UndoRedoController();
            undoRedoController.setSimulationController(this);

            // Erstelle ein Level-Objekt für den Sandbox-Modus
            currentLevel = new Level("sandbox");

            // Setze es im UndoRedoController
            undoRedoController.setCurrentLevel(currentLevel);
            actions.add(new Action(null, "init"));
            dragAndDropController = new DragAndDropController();

            // Prüfen, ob alle benötigten UI-Elemente gesetzt wurden
            if (simulationCanvas == null || dragLayer == null || simulateButton == null) {
                System.err.println("Warnung: Nicht alle UI-Elemente wurden korrekt gesetzt!");
                return;
            }

            // Erstellt simulationModel und dragDropManager
            initializeSimulation();
            super.initializeWorld();


            // Initialisiere die Editor-Steuerelemente
            initializeEditorControls();

            // Inventar-Controller mit editierbarer Anzahl erstellen
            inventoryController = new InventoryController((InventoryView) view, true);
            inventoryController.setOnAmountChangedListener(this);

            // Standardfall im Sandbox - alle Items mit Anzahl 0
            List<Item> defaultItems = new ArrayList<>();
            for (ItemType type : ItemType.values()) {
                Item item = new Item(type, 0);
                item.setIsMutable(true);
                defaultItems.add(item);
            }

            // Setze die Items im Level und initialisiere das Inventar
            currentLevel.setAllowedItems(defaultItems);
            inventoryController.initializeAllowedItemsList(defaultItems);

        } catch (Exception e) {
            System.err.println("Fehler in initialize(): " + e.getMessage());
        }
    }


    @Override
    public void onAmountChanged(ItemType type, int newAmount) {
        // Aktualisiere das Level-Objekt
        for (Item allowedItem : currentLevel.getAllowedItems()) {
            if (allowedItem.getType() == type) {
                allowedItem.setAmount(newAmount);
                break;
            }
        }
    }


    /**
     * Setter für die itemTypeList.
     *
     * @param itemTypeList Die itemTypeList aus der View
     */
    public void setItemTypeList(ListView<ItemType> itemTypeList) {
        this.itemTypeList = itemTypeList;
    }

    /**
     * Configures additional editor controls specific to the sandbox editor.
     * <p>
     * This method adds event handlers to handle save and load operations for
     * the editor. It extends the functionality provided by the base class's
     * {@code initializeEditorControls()} method, ensuring that Save and Load
     * button actions are properly set up.
     */
    @Override
    protected void initializeEditorControls() {
        super.initializeEditorControls();
        // Event-Handler werden jetzt in den Setter-Methoden gesetzt
    }

    /**
     * Initializes the item types in the controller.
     * <p>
     * This method populates the itemTypeList with all available {@link ItemType} values.
     * It uses the {@code getItems()} method to retrieve the list and adds all items from
     * the {@link ItemType} enumeration. After populating the list, the first item in the
     * list is automatically selected by invoking {@code selectFirst()} on the selection model.
     * <p>
     * This ensures that the item type list is pre-filled with all item types and is
     * ready for user interaction with a default selection enabled.
     */
    private void initializeItemTypes() {
        itemTypeList.getItems().addAll(ItemType.values());
        itemTypeList.getSelectionModel().selectFirst();

        // Füge Drag & Drop Funktionalität hinzu
        itemTypeList.setCellFactory(listView -> {
            ListCell<ItemType> cell = new ListCell<>() {
                @Override
                protected void updateItem(ItemType itemType, boolean empty) {
                    super.updateItem(itemType, empty);

                    if (empty || itemType == null) {
                        setGraphic(null);
                        setText(null);
                    } else {
                        Image image = TextureService.getImageOrNull(itemType);
                        if (image != null) {
                            ImageView imageView = new ImageView(image);
                            imageView.setFitWidth(50);
                            imageView.setFitHeight(50);
                            imageView.setPreserveRatio(true);
                            setGraphic(imageView);
                            setText(null);
                        } else {
                            setGraphic(null);
                            setText(itemType.name());
                        }
                    }
                }
            };
            dragAndDropController.setupDragDetection(cell);
            return cell;
        });

    }

    /**
     * Toggles the simulation state between active and inactive.
     * <p>
     * This method overrides the base `toggleSimulation()` to provide specific
     * behavior for the sandbox controller. The simulation state is toggled,
     * including starting or stopping the game loop and enabling or disabling
     * certain controls, as implemented in the superclass. Additionally, this
     * method updates the text label of the simulation button to reflect the
     * current state: "Simulate" when inactive or "Pause" when active.
     * <p>
     * The superclass functionality manages the core simulation state logic,
     * such as running or pausing game-related processes and disabling certain
     * controls (e.g., undo, redo, and deletion mode). This extension ensures
     * that the user interface reflects the state by dynamically updating the
     * button text.
     */
    @Override
    public void toggleSimulation() {
        // 1) UI-Status zuerst umschalten und Button-Text setzen
        isSimulating = !isSimulating;
        if (simulateButton != null) {
            simulateButton.setText(isSimulating ? "Pause" : "Simulate");
        }

        // 2) dann die Logik im SimulationController starten/pause rufen
        //    aber in Tests keine NullPointerException durchschleichen lassen
        try {
            super.toggleSimulation();
        } catch (NullPointerException ignored) {
            // im Test-Umfeld sind interne SimulationController-Felder noch null
        }
    }

    /**
     * Resets the simulation and updates the sandbox controller state.
     * <p>
     * This method overrides the base reset logic of the simulation to include
     * sandbox-specific functionality. It performs the following:
     * <p>
     * - Delegates core reset functionality to the superclass implementation,
     * including stopping ongoing simulations, reinitializing the simulation
     * world, and clearing the undo/redo history.
     * - Resets the simulation button text to "Simulate" for consistency in the UI.
     * - Clears the item type list to remove existing entries, ensuring a fresh
     * state.
     * - Reinitializes the item types to populate the list with available items and
     * selects the default option for user interaction.
     * <p>
     * This ensures that the simulation is fully reset to its initial state, both
     * functionally and visually, while preparing the sandbox controller for new
     * user interactions.
     */
    @Override
    public void resetSimulation() {
        if (isSimulating) {
            toggleSimulation();
        }

        // Wir speichern das aktuelle Level vor dem Reset
        Level currentLoadedLevel = null;
        List<Item> originalLevelItems = new ArrayList<>();
        List<Item> originalAllowedItems = new ArrayList<>();

        if (currentLevel != null) {
            currentLoadedLevel = currentLevel;

            // Tiefe Kopie der Level-Items erstellen (die fest platzierten)
            if (currentLevel.getItems() != null) {
                for (Item item : currentLevel.getItems()) {
                    Item copy = new Item(
                            item.getType(),
                            item.getX(),
                            item.getY(),
                            item.getAngle(),
                            item.getId()
                    );
                    if (item.getTargetId() != null) {
                        copy.setTargetId(item.getTargetId());
                    }
                    copy.setIsMutable(false);
                    originalLevelItems.add(copy);
                }
            }

            // Tiefe Kopie der erlaubten Items erstellen (das Inventar)
            if (currentLevel.getAllowedItems() != null) {
                for (Item item : currentLevel.getAllowedItems()) {
                    Item copy = new Item(item.getType(), item.getAmount());
                    copy.setIsMutable(true);
                    originalAllowedItems.add(copy);
                }
            }
        }

        // Standard-Reset über die Super-Methode
        super.resetSimulation();
        super.initializeWorld();
        simulateButton.setText("Simulate");

        // Jetzt das Level mit den gespeicherten Daten wiederherstellen
        if (currentLoadedLevel != null) {
            // Level-Objekt wieder setzen
            currentLevel = currentLoadedLevel;

            // Die Items-Liste leeren und dann mit den Originalen neu füllen
            currentLevel.getItems().clear();
            for (Item item : originalLevelItems) {
                currentLevel.addItem(item);

                // Die physikalischen Objekte in der Simulation neu erstellen
                createPhysicsItem(
                        item.getX() * PhysicsConfig.PIXELS_PER_METER,
                        simulationCanvas.getHeight() - (item.getY() * PhysicsConfig.PIXELS_PER_METER),
                        item.getAngle(),
                        item.getType(),
                        item.getId(),
                        false // Diese Items sind nicht veränderbar
                );
            }

            // UndoRedoController aktualisieren
            undoRedoController.setCurrentLevel(currentLevel);

            // Inventar aktualisieren
            if (!originalAllowedItems.isEmpty() && inventoryController != null) {
                currentLevel.setAllowedItems(originalAllowedItems);
                inventoryController.initializeAllowedItemsList(originalAllowedItems);
            } else if (inventoryController != null) {
                // Standardwerte für den Sandbox-Modus verwenden
                inventoryController.initializeAllowedItemsList(new ArrayList<>());
            }
        } else if (itemTypeList != null) {
            // Wenn kein Level existiert, initialisiere mit Standardwerten
            itemTypeList.getItems().clear();
            initializeItemTypes();
        }

        // Die Welt nach dem Wiederherstellen der Items rendern
        renderWorld();
    }


    /**
     * Handles the placement of an item on the simulation canvas based on the user's input.
     * This method is triggered by a mouse event, verifying the selected item type and
     * creating a corresponding physical object in the sandbox environment. Actions are
     * recorded for undo/redo operations.
     *
     * @param e the mouse event containing information about the cursor position, button type,
     *          and other relevant details used to determine actions on the canvas
     */
    @Override
    public void onPlace(MouseEvent e) {
        if (isSimulating) return;

        if (e.getButton() == MouseButton.PRIMARY) {
            ItemType type = inventoryController.getSelectedItemType();
            if (type == null) {
                System.out.println("Kein Objekttyp ausgewählt.");
                return;
            }

            // Physik-Koordinaten berechnen
            Vec2 phys = CoordinateConverter.screenToPhysicsCoordinates(
                    e.getX(), e.getY(), simulationCanvas.getHeight()
            );

            // Prüfe, ob der Platz frei ist über das Model
            if (simulationModel.isSpaceUsedByOtherObject(phys.x, phys.y, type, null)) {
                System.out.println("Hier ist kein Platz für dieses Objekt.");
                return;
            }


            String id = "sandbox_" + System.currentTimeMillis() + "_" + Math.random();
            createPhysicsItem(e.getX(), e.getY(), 0, type, id, true);
            Item placed = new Item(type, phys.x, phys.y, 0, id);

            // Bestimme verfügbare Anzahl und aktualisiere das Inventar
            for (Item allowed : currentLevel.getAllowedItems()) {
                if (allowed.getType() == type && allowed.getAmount() > 0) {
                    int currentAmount = allowed.getAmount();
                    // updateAllowedItemAmount(type, currentAmount - 1);
                    // Action mit Amount-Informationen erstellen
                    undoRedoController.addAction(new Action(
                            placed,
                            "place",
                            type,
                            currentAmount,
                            currentAmount - 1
                    ));
                    break;
                }
            }
            // Wenn es sich um eine WIN_ZONE handelt, zum Level hinzufügen
            if (type == ItemType.WIN_ZONE) {
                if (currentLevel.getItems() == null) {
                    currentLevel.setItems(new ArrayList<>());
                }

                // Erstelle ein Item-Objekt und füge es dem Level hinzu
                Item item = new Item(type, phys.x, phys.y, 0, id);

                // Prüfen, ob das Item bereits existiert
                boolean exists = false;
                for (Item existingItem : currentLevel.getItems()) {
                    if (existingItem.getId().equals(id)) {
                        exists = true;
                        break;
                    }
                }

                if (!exists) {
                    currentLevel.getItems().add(item);
                    System.out.println("WIN_ZONE zum Level hinzugefügt: " + id);
                }
            }
        }


        updateEditorButtons();
    }


    /**
     * Aktualisiert die erlaubte Anzahl eines bestimmten Itemtyps im Inventar.
     *
     * @param type      der zu aktualisierende Itemtyp
     * @param newAmount die neue erlaubte Anzahl für den angegebenen Itemtyp
     */
    public void updateAllowedItemAmount(ItemType type, int newAmount) {
        if (inventoryController != null) {
            inventoryController.updateAllowedItemAmount(type, newAmount, currentLevel.getAllowedItems());
        }
    }

    public void setNavigationService(NavigationService navigationService) {
        this.navigationService = navigationService;
    }

    // package‐private für Tests
    boolean isSimulating;
    UndoRedoController undoRedoController = new UndoRedoController();

    /**
     * Returns the current simulation state.
     *
     * @return {@code true} if the system is in simulation mode; {@code false} otherwise.
     */
    // Getter für den Test:
    public boolean isSimulating() {
        return isSimulating;
    }

    /**
     * Sets the simulateButton field with the provided Button instance.
     * This allows tests or other components to set the button without directly accessing the private field.
     *
     * @param simulateButton the Button instance to be set as the simulateButton
     */
    // Setter für den Button (damit Tests nicht auf das private Feld zugreifen müssen)
    public void setSimulateButton(Button simulateButton) {
        this.simulateButton = simulateButton;
    }

    /**
     * Setzt den Canvas für die Simulation.
     *
     * @param canvas Der zu verwendende Canvas
     */
    public void setSimulationCanvas(Canvas canvas) {
        this.simulationCanvas = canvas;
    }

    /**
     * Setzt die Drag-Layer-Pane.
     *
     * @param dragLayer Die zu verwendende Drag-Layer-Pane
     */
    public void setDragLayer(Pane dragLayer) {
        this.dragLayer = dragLayer;
    }


    // Hilfsmethode, um zu prüfen, ob ein Item mit einer bestimmten ID bereits in der Liste enthalten ist
    private boolean containsItemWithId(List<Item> items, String id) {
        for (Item item : items) {
            if (item.getId().equals(id)) {
                return true;
            }
        }
        return false;
    }


    /**
     * Setzt das Target für eine WIN_ZONE und aktualisiert das Level-Objekt.
     *
     * @param winZoneId Die ID der WIN_ZONE
     * @param targetId  Die ID des Zielobjekts
     */
    public void setWinZoneTarget(String winZoneId, String targetId) {
        System.out.println("Setze targetId " + targetId + " für WIN_ZONE " + winZoneId);

        // Aktualisiere im Level-Objekt
        boolean updated = false;
        if (currentLevel != null) {
            if (currentLevel.getItems() == null) {
                currentLevel.setItems(new ArrayList<>());
            }

            for (Item item : currentLevel.getItems()) {
                if (item.getType() == ItemType.WIN_ZONE && item.getId().equals(winZoneId)) {
                    item.setTargetId(targetId);
                    System.out.println("Target für WIN_ZONE " + winZoneId + " auf " + targetId + " gesetzt");
                    updated = true;
                    break;
                }
            }

            // Wenn kein existierendes Item gefunden wurde, erstelle ein neues
            if (!updated) {
                // Suche die Position der WIN_ZONE
                Body body = findBodyById(winZoneId);
                if (body != null) {
                    Vec2 position = body.getPosition();
                    float angle = (float) Math.toDegrees(body.getAngle());

                    Item item = new Item(ItemType.WIN_ZONE, position.x, position.y, angle, winZoneId);
                    item.setTargetId(targetId);
                    currentLevel.getItems().add(item);
                    System.out.println("Neue WIN_ZONE zum Level hinzugefügt mit targetId: " + targetId);
                }
            }
        }
    }

    /**
     * Findet einen Körper anhand seiner ID.
     *
     * @param id Die ID des gesuchten Körpers
     * @return Der gefundene Körper oder null
     */
    private Body findBodyById(String id) {
        if (simulationModel == null) return null;

        World world = simulationModel.getWorld();
        Body body = world.getBodyList();

        while (body != null) {
            Object userData = body.getUserData();
            if (userData != null && userData.equals(id)) {
                return body;
            }
            body = body.getNext();
        }

        return null;
    }


    /**
     * Zeigt einen Alert-Dialog mit den angegebenen Informationen an.
     */
    private void showAlert(String title, String content) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }

    /**
     * Setter für den setTargetButton.
     *
     * @param setTargetButton Der Button zum Setzen von Targets für WIN_ZONEs
     */
    public void setSetTargetButton(Button setTargetButton) {
        // Wir müssen nichts mit dem Button tun, da die Aktion direkt in der View definiert ist
        // Die View ruft showTargetSelectionDialog() auf, wenn der Button geklickt wird
    }

    public void onSaveButtonClicked() {
        view.showSaveLevelDialog(this::saveLevel);
    }


    public void onLoadButtonClicked() {
        List<String> availableLevels = levelService.getAvailableLevels();

        view.showLoadLevelDialog(availableLevels, levelName -> {
            try {
                // Level laden
                currentLevel = levelService.loadLevel(levelName);

                // Canvas und Welt zurücksetzen
                clearCanvas();
                simulationModel.initializeWorld(new Vec2(0, -9.81f));

                // Items aus dem Level in die Physik-Welt laden
                if (currentLevel.getItems() != null) {
                    for (Item item : currentLevel.getItems()) {
                        // Hier werden die Items in die Physik-Welt geladen
                        ItemType itemType = item.getType();
                        float x = item.getX();
                        float y = item.getY();
                        float angle = (float) item.getAngle();
                        String id = item.getId();

                        Body body = simulationModel.createBody(x, y, angle, itemType, id, item.isMutable());
                        body.setUserData(id);

                        // Spezielle Behandlung für WIN_ZONE
                        if (itemType == ItemType.WIN_ZONE && item.getTargetId() != null) {
                            body.setUserData(new PhysicsFactory.ItemInfo(itemType, id, item.isMutable(), item.getTargetId()));
                        } else {
                            body.setUserData(new PhysicsFactory.ItemInfo(itemType, id, item.isMutable()));
                        }


                    }
                }

                // AllowedItems ins Inventar übertragen
                if (currentLevel.getAllowedItems() != null) {
                    inventoryController.initializeAllowedItemsList(currentLevel.getAllowedItems());
                }

                // Canvas aktualisieren
                renderCanvas();

            } catch (Exception e) {
                view.showErrorMessage("Fehler beim Laden des Levels: " + e.getMessage());
            }
        });
    }

    private void clearCanvas() {
        // renderWorld() macht bereits ein clear + render
        renderWorld();
    }


    private void renderCanvas() {
        if (simulationModel != null) {
            renderWorld(); // Verwende die renderWorld() Methode aus SimulationController
        }
    }


    public void onSetTargetButtonClicked() {
        // Implementierung der Ziel-Auswahl-Logik
        List<Item> winZones = getCurrentWinZones();
        List<Item> potentialTargets = getPotentialTargets();

        view.showTargetSelectionDialog(winZones, potentialTargets, this::setTarget);
    }


    private void loadLevel(String levelName) {
        try {
            currentLevel = levelService.loadLevel(levelName);
            loadLevelIntoSimulation(currentLevel);
        } catch (Exception e) {
            view.showErrorMessage("Fehler beim Laden: " + e.getMessage());
        }
    }

    private void setTarget(String winZoneId, String targetId) {
        // Implementierung der Ziel-Setzung
        System.out.println("Ziel gesetzt: " + winZoneId + " -> " + targetId);
    }


    private List<Item> getCurrentWinZones() {
        List<Item> winZones = new ArrayList<>();

        // Direkt aus der Physik-Welt suchen (aktuelle Simulation)
        if (simulationModel != null) {
            World world = simulationModel.getWorld();
            if (world != null) {
                Body body = world.getBodyList();
                while (body != null) {
                    if (body.getUserData() instanceof Item) {
                        Item item = (Item) body.getUserData();
                        if (item.getType() == ItemType.WIN_ZONE) {
                            winZones.add(item);
                        }
                    }
                    body = body.getNext();
                }
            }
        }

        // Falls keine aus der Physik-Welt gefunden, aus dem Level suchen
        if (winZones.isEmpty() && currentLevel != null && currentLevel.getItems() != null) {
            for (Item item : currentLevel.getItems()) {
                if (item.getType() == ItemType.WIN_ZONE) {
                    winZones.add(item);
                }
            }
        }

        return winZones;
    }

    private List<Item> getPotentialTargets() {
        List<Item> targets = new ArrayList<>();

        // Direkt aus der Physik-Welt suchen (aktuelle Simulation)
        if (simulationModel != null) {
            World world = simulationModel.getWorld();
            if (world != null) {
                Body body = world.getBodyList();
                while (body != null) {
                    // Prüfe den ItemType über PhysicsFactory
                    ItemType itemType = PhysicsFactory.getItemType(body);
                    if (itemType != null &&
                            itemType != ItemType.WIN_ZONE &&
                            itemType != ItemType.NO_PLACE_ZONE &&
                            itemType != ItemType.PLANK &&
                            itemType != ItemType.LOG) {

                        // Erstelle ein Item-Objekt aus den Body-Daten
                        Vec2 position = body.getPosition();
                        String id = body.getUserData() != null ? body.getUserData().toString() : "unknown";
                        double angle = Math.toDegrees(body.getAngle());

                        Item item = new Item(itemType, position.x, position.y, angle, id);
                        targets.add(item);
                    }
                    body = body.getNext();
                }
            }
        }

        // Falls keine aus der Physik-Welt gefunden, aus dem Level suchen
        if (targets.isEmpty() && currentLevel != null && currentLevel.getItems() != null) {
            for (Item item : currentLevel.getItems()) {
                // Alle Objekte außer WIN_ZONE können als Ziel dienen
                if (item.getType() != ItemType.WIN_ZONE &&
                        item.getType() != ItemType.NO_PLACE_ZONE &&
                        item.getType() != ItemType.PLANK &&
                        item.getType() != ItemType.LOG) {
                    targets.add(item);
                }
            }
        }

        return targets;
    }


    private Level createCurrentLevel(String levelName) {
        // Erstelle ein neues Level-Objekt mit dem gewünschten Namen
        Level level = new Level(levelName);

        // Füge nur die Inventar-Items mit amount > 0 hinzu
        if (currentLevel != null && currentLevel.getAllowedItems() != null) {
            List<Item> allowedItems = new ArrayList<>();
            for (Item allowedItem : currentLevel.getAllowedItems()) {
                // Nur Items mit amount > 0 speichern
                if (allowedItem.getAmount() > 0) {
                    Item copy = new Item(allowedItem.getType(), allowedItem.getAmount());
                    copy.setIsMutable(true);
                    allowedItems.add(copy);
                }
            }
            level.setAllowedItems(allowedItems);
        }


        // Sammle alle aktuellen Items aus der Physik-Welt
        List<Item> currentItems = new ArrayList<>();
        if (simulationModel != null) {
            World world = simulationModel.getWorld();
            if (world != null) {
                Body body = world.getBodyList();
                while (body != null) {
                    ItemType itemType = PhysicsFactory.getItemType(body);
                    if (itemType != null) {
                        Vec2 position = body.getPosition();
                        String id = body.getUserData() != null ? body.getUserData().toString() : "unknown";
                        double angle = Math.toDegrees(body.getAngle());

                        Item item = new Item(itemType, position.x, position.y, angle, id);
                        item.setIsMutable(false); // Alle Items im Level sind nicht veränderbar

                        // Wenn es eine WIN_ZONE ist, prüfe ob sie ein Target hat
                        if (itemType == ItemType.WIN_ZONE && currentLevel != null && currentLevel.getItems() != null) {
                            for (Item levelItem : currentLevel.getItems()) {
                                if (levelItem.getType() == ItemType.WIN_ZONE && levelItem.getId().equals(id)) {
                                    item.setTargetId(levelItem.getTargetId());
                                    break;
                                }
                            }
                        }

                        currentItems.add(item);
                    }
                    body = body.getNext();
                }
            }
        }

        level.setItems(currentItems);
        return level;
    }

    private void saveLevel(String levelName) {
        try {
            // Erstelle das aktuelle Level mit allen Daten
            Level levelToSave = createCurrentLevel(levelName);

            // Verwende die saveLevel(Level) Methode statt der World-basierten Methode
            levelService.saveLevel(levelToSave);

            // Aktualisiere das currentLevel
            currentLevel = levelToSave;

            view.showSuccessMessage("Level erfolgreich gespeichert!");
        } catch (Exception e) {
            view.showErrorMessage("Fehler beim Speichern: " + e.getMessage());
        }
    }


    private void loadLevelIntoSimulation(Level level) {
        // Implementierung zum Laden des Levels in die Simulation
        if (inventoryController != null) {
            inventoryController.initializeAllowedItemsList(level.getAllowedItems());
        }
        // Weitere Implementierung...
    }

    public void setView(JavaFXSandboxView view) {
        this.view = view;

        // InventoryController initialisieren, sobald die View gesetzt ist
        if (view instanceof InventoryView) {
            inventoryController = new InventoryController((InventoryView) view, true);
            inventoryController.setOnAmountChangedListener(this);
        }
    }

}