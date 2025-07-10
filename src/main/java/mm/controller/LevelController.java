package mm.controller;

import javafx.animation.AnimationTimer;
import javafx.scene.control.ListView;
import javafx.scene.input.DragEvent;
import javafx.scene.input.Dragboard;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import mm.config.GameConfig;
import mm.config.PhysicsConfig;
import mm.model.Action;
import mm.model.Item;
import mm.model.ItemType;
import mm.model.Level;
import mm.service.CoordinateConverter;
import mm.service.LevelService;
import mm.service.NavigationService;
import mm.service.PhysicsFactory;
import mm.view.InventoryView;
import mm.view.renderer.TransparentOverlay;
import org.jbox2d.common.Vec2;
import org.jbox2d.dynamics.Body;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static mm.config.PhysicsConfig.PIXELS_PER_METER;

/**
 * The LevelController class extends the SimulationController and provides
 * functionalities related to managing, loading, and interacting with game levels.
 * This class handles the initialization and dynamic modifications of the levels,
 * including item placement and simulation controls.
 */
public class LevelController extends SimulationController {
    private ListView<ItemType> itemTypeList;

    /**
     * Setzt die ListView für die ItemTypes.
     *
     * @param itemTypeList Die ListView, die die verfügbaren ItemTypes anzeigt
     */
    public void setItemTypeList(ListView<ItemType> itemTypeList) {
        this.itemTypeList = itemTypeList;
    }

    private InventoryController inventoryController;
    private LevelService levelService;
    private NavigationService navigationService;
    private WinConditionChecker winConditionChecker;

    private String currentLevelName;
    private Level currentLevel;

    private static final long MAX_SIMULATION_TIME = GameConfig.MAX_SIMULATION_TIME;
    private static final long REST_DURATION = GameConfig.REST_DURATION;
    private long simulationStartTime;
    private AnimationTimer timerAnimation;
    private Long restStartTime = null;
    private List<Item> savedMutableItems = null;

    /**
     * Determines whether an undo action can be performed.
     *
     * @return true if an undo action is possible; false otherwise.
     */
    @Override
    public boolean canUndo() {
        return undoRedoController.canUndo();
    }

    /**
     * Determines whether a redo action can be performed.
     *
     * @return true if a redo action is possible; false otherwise.
     */
    @Override
    public boolean canRedo() {
        return undoRedoController.canRedo();
    }

    /**
     * Performs an undo operation by delegating the action to the underlying
     * undoRedoController. This method is called to reverse the last action
     * performed in the system, restoring the previous state if an undoable
     * action exists.
     */
    @Override
    public void undo() {
        if (undoRedoController.canUndo()) {
            undoRedoController.undo();
            updateUIAfterUndoRedo();
        }
    }


    /**
     * Performs a redo operation by delegating the action to the underlying
     * undoRedoController. This method re-applies the most recently undone action,
     * if such an action exists, effectively restoring the system to a more recent
     * state by incrementing the internal undo/redo pointer.
     */
    @Override
    public void redo() {
        if (undoRedoController.canRedo()) {
            undoRedoController.redo();
            updateUIAfterUndoRedo();
        }
    }


    /**
     * Handles the back navigation action in the LevelController. This method is
     * invoked when the user or system requests to return to the previous menu. It
     * utilizes the navigationService to transition back to the main menu screen.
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

        // Prüfe ob Zielposition frei ist
        float worldX = (float) (event.getX() / PhysicsConfig.PIXELS_PER_METER);
        float worldY = (float) ((simulationCanvas.getHeight() - event.getY()) /
                PhysicsConfig.PIXELS_PER_METER);

        ItemType type = PhysicsFactory.getItemType(body);
        if (simulationModel.isSpaceUsedByOtherObject(worldX, worldY, type, body)) {
            System.out.println("Hier ist kein Platz für dieses Objekt.");
            return;
        }

        // Dimensionen prüfen
        List<Float> dims = PhysicsConfig.getItemSize(type);
        float width = dims.get(0);
        float height = dims.get(1);

        // Erstelle Item mit alter Position für itemBefore
        Vec2 oldPos = body.getPosition();
        String itemId = ((PhysicsFactory.ItemInfo) body.getUserData()).getId();
        Item itemBefore = new Item(type, oldPos.x, oldPos.y, body.getAngle(), itemId);

        if (!isInNoPlaceZone(event.getX(), event.getY(), width, height)) {
            // Setze neue Position über das Model
            simulationModel.moveBody(body, worldX, worldY, body.getAngle());

            // Erstelle Item mit neuer Position
            Item itemAfter = new Item(type, worldX, worldY, body.getAngle(), body.getUserData().toString());

            // Füge Action hinzu
            Action action = new Action(itemAfter, itemBefore, "move");
            undoRedoController.addAction(action);

            event.setDropCompleted(true);
            renderWorld(); // Aktualisiere die Anzeige sofort
            return;
        }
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
                // Parse ItemType aus dem String
                ItemType type = ItemType.valueOf(db.getString());

                // Prüfen, ob genügend Items im Inventar vorhanden sind
                int currentAmount = 0;
                // Bestimme verfügbare Anzahl
                for (Item allowed : currentLevel.getAllowedItems()) {
                    if (allowed.getType() == type) {
                        currentAmount = allowed.getAmount();
                        if (currentAmount <= 0) {
                            System.out.println("Keine Items dieses Typs mehr verfügbar.");
                            return;
                        }
                        break;
                    }
                }

                // Koordinaten berechnen
                double canvasX = event.getX();
                double canvasY = event.getY();

                // In Physik-Koordinaten umrechnen
                Vec2 physicsPos = CoordinateConverter.screenToPhysicsCoordinates(
                        canvasX, canvasY, simulationCanvas.getHeight()
                );

                // Prüfe, ob der Platz frei ist
                if (simulationModel.isSpaceUsedByOtherObject(physicsPos.x, physicsPos.y, type, null)) {
                    System.out.println("Hier ist kein Platz für dieses Objekt.");
                    return;
                }

                // Eindeutige ID generieren
                String itemId = "dynamic_" + System.currentTimeMillis() + "_" + Math.random();

                // Item erstellen und zur Simulation hinzufügen
                createPhysicsItem(canvasX, canvasY, 0, type, itemId, true);


                // Item für Level erstellen
                Item placed = new Item(type, physicsPos.x, physicsPos.y, 0, itemId);

                // Menge im Inventar reduzieren
                int newAmount = currentAmount - 1;

                // Inventar aktualisieren
                updateAllowedItemAmount(type, newAmount);

                // Action mit den Mengeninformationen erstellen
                Action action = new Action(
                        placed,
                        "place",
                        type,
                        currentAmount,  // vorherige Menge merken
                        newAmount       // neue Menge merken
                );

                // Aktion zum UndoRedoController hinzufügen
                undoRedoController.addAction(action);

                event.setDropCompleted(true);
                updateEditorButtons();
                return;

            } catch (IllegalArgumentException e) {
                System.err.println("Ungültiger ItemType: " + db.getString());
            }
        }
    }


    /**
     * Initializes the controller and sets up necessary components and services for the application.
     * This method is automatically invoked when the view is loaded.
     * Various essential components such as the LevelService, WinConditionChecker,
     * UndoRedoController, and others are instantiated and configured within this method.
     * Additionally, the method initializes the simulation, editor controls,
     * and the simulation timer to prepare the application for use.
     * <p>
     * Exceptions that occur during initialization are caught and logged to the console.
     */
    public void initialize() {
        try {
            // Services initialisieren
            levelService = new LevelService();
            winConditionChecker = new WinConditionChecker();

            // InventoryController mit der View (this implementiert InventoryView) initialisieren
            inventoryController = new InventoryController((InventoryView) view, false);


            // Setup der anderen Komponenten
            undoRedoController.setSimulationController(this);
            undoRedoController.setController(this);

            // Rest der Initialisierung...
            initializeSimulation();
            initializeEditorControls();
            setupSimulationTimer();

        } catch (Exception e) {
            System.err.println("Fehler bei der Initialisierung: " + e.getMessage());
            e.printStackTrace();
        }
    }


    /**
     * Loads a specified level into the controller by its name.
     * This method performs the following actions:
     * 1. Sets the current level name to the provided name.
     * 2. Retrieves and loads the level data using the level service.
     * 3. Initializes the list of allowed items for the level.
     * 4. Creates the pre-configured level items within the simulation environment.
     * <p>
     * If an exception occurs during the process, it logs an error message to the console along with the exception stack trace.
     *
     * @param levelName the name of the level to be loaded, which corresponds to a predefined level file.
     */
    public void loadLevel(String levelName) {
        try {
            this.currentLevelName = levelName;
            Level level = levelService.loadLevel(levelName);
            this.currentLevel = level;
            undoRedoController.setCurrentLevel(level);
            initializeAllowedItemsList();
            createLevelItems();
        } catch (Exception e) {
            System.err.println("Fehler beim Laden des Levels: " + e.getMessage());
        }
    }

    /**
     * Initializes the allowed items list for the current level by delegating to the inventoryController.
     * The controller populates the ListView with the item types allowed in the level,
     * including visuals and available amounts.
     */
    private void initializeAllowedItemsList() {
        inventoryController.initializeAllowedItemsList(currentLevel.getAllowedItems());
    }

    /**
     * Updates the allowed amount of a specific item type and manages the UI components
     * accordingly by adding or removing the item type from the list and refreshing the display.
     *
     * @param type      the item type whose allowed amount is to be updated
     * @param newAmount the new allowed amount to be set for the specified item type
     */
    public void updateAllowedItemAmount(ItemType type, int newAmount) {
        inventoryController.updateAllowedItemAmount(type, newAmount, currentLevel.getAllowedItems());
    }

    /**
     * Creates the predefined items for the current level and places them within the simulation environment.
     * This method retrieves all items defined in the current level's configuration and instantiates them
     * with their specified properties such as position, angle, type, and ID.
     * <p>
     * Items are placed at their specified positions and marked as non-modifiable within the simulation.
     */
    private void createLevelItems() {
        if (currentLevel == null) return;

        for (Item item : currentLevel.getItems()) {
            createPhysicsItem(
                    item.getX() * PIXELS_PER_METER,
                    simulationCanvas.getHeight() - (item.getY() * PIXELS_PER_METER),
                    item.getAngle(),
                    item.getType(),
                    item.getId(),
                    false // LevelItems sind nicht modifizierbar
            );
        }
    }

    /**
     * Resets the simulation to its initial state, preparing it for a fresh start.
     * This method overrides the parent class implementation to perform additional level-specific reset tasks.
     * <p>
     * Specifically, it resets:
     * 1. The rest start time to null.
     * 2. The internal item collections for the current level and the displayed list of item types.
     * <p>
     * The method clears the current level's item list and repopulates it based on
     * the allowed items for the level. Additionally, it reloads the level configuration
     * using the stored current level name.
     * <p>
     * Steps performed by this method:
     * - Clears the list of items for the current level (`currentLevel.getItems().clear()`).
     * - Clears the items displayed in the associated `itemTypeList`.
     * - Iterates through the allowed items of the current level and populates the item type list
     * with their respective types.
     * - Invokes the `loadLevel` method to reload the level configuration and its associated elements.
     * <p>
     * This method ensures that the simulation environment is refreshed and consistent with
     * the current level's configuration, while maintaining compatibility with the base class behavior.
     */
    @Override
    public void resetSimulation() {
        stopSimulation();
        initializeWorld();
        dragLayer.getChildren().clear();

        // Level neu laden (enthält die vorplatzierten Items)
        Level originalLevel = levelService.loadLevel(currentLevelName);
        currentLevel.getItems().clear();

        loadLevel(currentLevelName);

        // Speichere die ursprünglichen Anzahlen der Items für jeden Typ
        Map<ItemType, Integer> originalAmounts = new HashMap<>();
        for (Item allowedItem : currentLevel.getAllowedItems()) {
            originalAmounts.put(allowedItem.getType(), allowedItem.getAmount());
        }

        // Wenn wir gespeicherte mutable Items haben, diese wiederherstellen
        if (savedMutableItems != null && !savedMutableItems.isEmpty()) {
            System.out.println("Wiederherstelle " + savedMutableItems.size() + " gespeicherte Items:");

            // ZUERST: Zähle platzierte Items pro Typ BEVOR savedMutableItems geleert wird
            Map<ItemType, Integer> placedCounts = new HashMap<>();
            for (Item item : savedMutableItems) {
                ItemType type = item.getType();
                placedCounts.put(type, placedCounts.getOrDefault(type, 0) + 1);
            }

            for (Item mutableItem : savedMutableItems) {
                System.out.println("- Wiederherstelle Item: " + mutableItem.getType() + " an Position (" + mutableItem.getX() + ", " + mutableItem.getY() + ") mit Winkel " + mutableItem.getAngle());

                // Item zur Physik-Welt hinzufügen mit korrektem Winkel
                simulationModel.createBody(
                        (float) mutableItem.getX(),
                        (float) mutableItem.getY(),
                        mutableItem.getAngle(),
                        mutableItem.getType(),
                        mutableItem.getId(),
                        true); // isMutable = true für gespeicherte Items)

                // Item zur Level-Liste hinzufügen
                currentLevel.getItems().add(mutableItem);
            }

            renderWorld();

            // Aktualisiere die Anzahl der verfügbaren Items für jeden Typ
            for (Item allowedItem : currentLevel.getAllowedItems()) {
                ItemType type = allowedItem.getType();
                int originalAmount = originalAmounts.getOrDefault(type, 0);
                int placedCount = placedCounts.getOrDefault(type, 0);
                // Setze die verbleibende Anzahl
                allowedItem.setAmount(originalAmount - placedCount);
            }

            // ERST NACH der Inventar-Aktualisierung: savedMutableItems zurücksetzen
            savedMutableItems.clear();
        } else {
            System.out.println("Keine gespeicherten mutable Items zum Wiederherstellen vorhanden.");
            // Stelle sicher, dass die ursprünglichen Mengen wiederhergestellt werden
            for (Item allowedItem : currentLevel.getAllowedItems()) {
                ItemType type = allowedItem.getType();
                int originalAmount = originalAmounts.getOrDefault(type, 0);
                allowedItem.setAmount(originalAmount);
            }
        }

        // Initialisiere die Liste der erlaubten Items vollständig neu
        initializeAllowedItemsList();

        // Button-States aktualisieren
        updateEditorButtons();
        view.setDeletionModeToggle(false);

        // DragDropManager zurücksetzen
        if (dragDropManager != null) {
            dragDropManager.setDeletionMode(false);
        }

        // Welt neu rendern
        renderWorld();
    }


    /**
     * Configures and initializes the simulation timer for the level controller.
     * This method sets up an {@link AnimationTimer} that executes a series of checks
     * and updates while the simulation is running. The timer continuously performs
     * its tasks on each frame update, ensuring that the simulation operates according
     * to the defined timing and state logic.
     * <p>
     * The following tasks are performed on each timer tick:
     * - Updates the simulation's elapsed time and remaining time display.
     * - Monitors and enforces the maximum simulation time, stopping the simulation
     * when the time limit is reached.
     * - Checks the resting state of the physics environment, stopping the simulation
     * and evaluating the win condition when the system remains stationary for the
     * specified duration.
     * <p>
     * The timer runs indefinitely once started and only performs its operations
     * when the simulation flag (`isSimulating`) is set to true. If this flag is
     * false, the timer effectively becomes passive and refrains from executing
     * any updates or checks.
     */
    private void setupSimulationTimer() {
        timerAnimation = new AnimationTimer() {
            @Override
            public void handle(long now) {
                if (!isSimulating) return;

                updateSimulationTime();
                checkTimeoutCondition();
                checkRestingState();
            }
        };
    }

    /**
     * Updates the display of the remaining simulation time and updates the text
     * on the simulate button accordingly. This method calculates the elapsed time
     * since the simulation started and determines the remaining time based on the
     * maximum allowed simulation duration.
     * <p>
     * The remaining time is calculated by subtracting the elapsed time from the
     * maximum simulation time and converting the result into seconds. The text
     * on the simulate button is updated to show the remaining time in seconds.
     * <p>
     * This method ensures that the remaining time displayed never goes below zero
     * by applying a minimum value check.
     */
    private void updateSimulationTime() {
        long elapsedTime = System.currentTimeMillis() - simulationStartTime;
        long remainingTime = Math.max(0, (MAX_SIMULATION_TIME - elapsedTime) / 1000);
        view.updateSimulationButtonText("Simulation (" + remainingTime + "s)");
    }

    /**
     * Checks if the simulation has exceeded the maximum allowed execution time.
     * If the elapsed time since the simulation started is greater than or equal to the defined maximum simulation time,
     * the simulation is stopped and the win condition is evaluated.
     */
    private void checkTimeoutCondition() {
        long elapsedTime = System.currentTimeMillis() - simulationStartTime;
        if (elapsedTime >= MAX_SIMULATION_TIME) {
            stopSimulation();
            checkWinCondition(true);
        }
    }

    /**
     * Evaluates the resting state of the system and performs corresponding actions.
     * <p>
     * The method checks if the system is in a "resting state" by invoking the `isWorldAtRest()` method.
     * If the world is not at rest, it resets the `restStartTime` to null and exits.
     * <p>
     * If the system enters a resting state and the `restStartTime` is null, it initializes
     * the `restStartTime` with the current system time.
     * <p>
     * If the system remains in a resting state, it calculates the elapsed resting duration.
     * If the elapsed resting duration exceeds or equals the defined `REST_DURATION`,
     * the simulation is stopped by invoking the `stopSimulation()` method and a win
     * condition check is executed by calling `checkWinCondition(false)`.
     */
    private void checkRestingState() {
        if (!isWorldAtRest()) {
            restStartTime = null;
            return;
        }

        if (restStartTime == null) {
            restStartTime = System.currentTimeMillis();
            return;
        }

        long restingDuration = System.currentTimeMillis() - restStartTime;
        if (restingDuration >= REST_DURATION) {
            stopSimulation();
            checkWinCondition(false);
        }
    }

    /**
     * Toggles the simulation state between active and inactive. When the simulation is activated,
     * it starts the game loop, initializes the simulation start time, and disables certain UI
     * components. When the simulation is stopped, the game loop and associated animations are
     * halted, and the UI components are re-enabled.
     * <p>
     * The method performs the following actions based on the simulation state:
     * - If the simulation is toggled to active:
     * - Updates the simulation start time to the current system time.
     * - Resets the rest start time.
     * - Updates the text of the simulation button to indicate its active state.
     * - Starts the game loop and the timer animation.
     * - Disables the Undo, Redo, and deletion mode toggle buttons.
     * - If the simulation is toggled to inactive:
     * - Updates the text of the simulation button to indicate its inactive state.
     * - Stops the game loop and the timer animation.
     */
    @Override
    public void toggleSimulation() {
        // 1) Basis-Implementierung aufrufen
        try {
            super.toggleSimulation();
        } catch (NullPointerException ignored) {
            // Im Test-Umfeld können interne SimulationController-Felder noch null sein
        }

        // 2) Dann erst die UI-Logik und andere Aktionen ausführen
        if (isSimulating) {
            // Simulation starten
            simulationStartTime = System.currentTimeMillis();
            restStartTime = null;
            view.updateSimulationButtonText("Simulation (10s)");

            // erstmal alle veränderbaren Items wegspeichern
            savedMutableItems = new ArrayList<>();
            for (Body body = simulationModel.getWorld().getBodyList(); body != null; body = body.getNext()) {
                if (PhysicsFactory.isMutable(body)) {
                    Vec2 pos = body.getPosition();
                    ItemType type = PhysicsFactory.getItemType(body);
                    String id = ((PhysicsFactory.ItemInfo) body.getUserData()).getId();

                    Item item = new Item(
                            type,
                            pos.x,
                            pos.y,
                            Math.toDegrees(body.getAngle()),
                            id
                    );
                    item.setMutable(true);
                    savedMutableItems.add(item);
                }
            }

            gameLoop.start();
            timerAnimation.start();
            view.setControlsEnabled(false);
        } else {
            view.updateSimulationButtonText("Simulate");
            gameLoop.stop();
            timerAnimation.stop();
            view.setControlsEnabled(true);
        }
    }

    /**
     * Stops the simulation by halting the timer animation and updating the UI state.
     * <p>
     * This method overrides the stopSimulation method from the superclass. It
     * stops the timer animation responsible for managing the simulation's timing
     * and resets the label text of the simulate button to "Simulate". This ensures
     * that the UI reflects the state of a halted simulation.
     * <p>
     * It is recommended to call this method when the simulation needs to be
     * terminated or paused.
     */
    @Override
    protected void stopSimulation() {
        super.stopSimulation();
        timerAnimation.stop();
        view.updateSimulationButtonText("Simulate");
    }

    /**
     * Handles the placement of an item on a field or canvas in response to a mouse event.
     * Performs checks to ensure the item can be placed based on the selection,
     * placement rules, and constraints such as maximum allowed item count and restricted zones.
     * This method is triggered when the user interacts with the primary mouse button.
     *
     * @param e the MouseEvent that triggers this handler, containing information such as the
     *          mouse button used and the cursor's coordinates on the screen.
     */
    @Override
    public void onPlace(MouseEvent e) {
        if (isSimulating) {
            return;
        }

        if (e.getButton() == MouseButton.PRIMARY) {
            ItemType selectedType = inventoryController.getSelectedItemType();
            if (selectedType == null) {
                System.out.println("Kein Objekttyp ausgewählt.");
                return;
            }

            // Prüfe zuerst, ob der Typ in allowedItems existiert
            boolean isAllowed = false;
            int currentAmount = 0;
            for (Item allowed : currentLevel.getAllowedItems()) {
                if (allowed.getType() == selectedType) {
                    isAllowed = true;
                    currentAmount = allowed.getAmount();
                    break;
                }
            }

            if (!isAllowed || currentAmount <= 0) {
                System.out.println("Keine weiteren Objekte dieses Typs verfügbar.");
                return;
            }

            // Konvertiere Bildschirmkoordinaten in Physik-Koordinaten
            Vec2 physicsPos = CoordinateConverter.screenToPhysicsCoordinates(
                    e.getX(), e.getY(), simulationCanvas.getHeight()
            );

            // Prüfe, ob der Platz frei ist
            if (simulationModel.isSpaceUsedByOtherObject(physicsPos.x, physicsPos.y, selectedType, null)) {
                System.out.println("Hier ist kein Platz für dieses Objekt.");
                return;
            }

            List<Float> dims = PhysicsConfig.getItemSize(selectedType);
            float width = dims.get(0);
            float height = dims.get(1);
            if (isInNoPlaceZone(e.getX(), e.getY(), width, height)) {
                System.out.println("Objekt kann nicht in der NoPlaceZone platziert werden!");
                return;
            }

            String itemId = "dynamic_" + System.currentTimeMillis() + "_" + Math.random();
            createPhysicsItem(e.getX(), e.getY(), 0, selectedType, itemId, true);

            physicsPos = CoordinateConverter.screenToPhysicsCoordinates(e.getX(), e.getY(), simulationCanvas.getHeight());

            Item placed = new Item(selectedType, physicsPos.x, physicsPos.y, 0, itemId);
            currentLevel.addItem(placed);

            // Action mit Amount-Informationen erstellen
            Action action = new Action(
                    placed,
                    "place",
                    selectedType,
                    currentAmount,
                    currentAmount - 1
            );

            undoRedoController.addAction(action);
            updateAllowedItemAmount(selectedType, currentAmount - 1);
            updateEditorButtons();
        }
    }

    @Override
    public void onDelete(MouseEvent e) {
        if (isSimulating) return;

        Vec2 wp = CoordinateConverter.screenToPhysicsCoordinates(
                e.getX(), e.getY(), simulationCanvas.getHeight()
        );
        Body b = findBodyAtPoint(wp);
        if (!PhysicsFactory.isMutable(b)) return;

        Vec2 p = b.getPosition();
        ItemType type = PhysicsFactory.getItemType(b);

        // Hole den aktuellen Amount für diesen ItemType
        int currentAmount = getCurrentAmount(type);

        Item del = new Item(
                type,
                p.x, p.y, b.getAngle(),
                b.getUserData().toString()
        );

        // Erstelle Action mit Amount-Information
        Action action = new Action(
                del,
                "remove",
                type,
                currentAmount,      // alter Amount
                currentAmount + 1   // neuer Amount nach dem Löschen
        );

        undoRedoController.addAction(action);
        removePhysicsItem(p.x, p.y);

        // Aktualisiere die Anzeige der verfügbaren Items
        updateAllowedItemAmount(type, currentAmount + 1);

        updateEditorButtons();
    }


    /**
     * Retrieves the current amount of items of a specified type.
     *
     * @param type The type of item for which the amount is to be retrieved.
     * @return The amount of items matching the specified type, or 0 if no matching items are found.
     */
    private int getCurrentAmount(ItemType type) {
        for (Item allowedItem : currentLevel.getAllowedItems()) {
            if (allowedItem.getType() == type) {
                return allowedItem.getAmount();
            }
        }
        return 0;
    }


    /**
     * Creates a user-placed item on the screen and updates the relevant systems.
     *
     * @param screenX the x-coordinate on the screen where the item is placed
     * @param screenY the y-coordinate on the screen where the item is placed
     * @param angle   the rotation angle of the item in degrees
     * @param type    the type of the item being placed
     * @param itemId  the unique identifier for the item
     */
    private void createUserPlacedItem(double screenX, double screenY, double angle, ItemType type, String itemId) {
        createPhysicsItem(screenX, screenY, angle, type, itemId, true);

        Vec2 physicsPos = CoordinateConverter.screenToPhysicsCoordinates(screenX, screenY, simulationCanvas.getHeight());
        Item placed = new Item(type, physicsPos.x, physicsPos.y, angle, itemId);
        currentLevel.addItem(placed);

        // Neue Action mit Amount-Informationen
        int currentAmount = getCurrentAmount(type);
        Action action = new Action(placed, "place", type, currentAmount, currentAmount - 1);
        undoRedoController.addAction(action);
        updateEditorButtons();
    }


    /**
     * Checks and handles the win condition of the current level and resets the simulation if necessary.
     *
     * @param isTimeout indicates whether the check is being performed due to a timeout
     */
    private void checkWinCondition(boolean isTimeout) {
        winConditionChecker.checkAndHandleWinCondition(simulationModel.getWorld(), currentLevel, isTimeout);
        resetSimulation();  // Nach dem Alert zurücksetzen
    }

    /**
     * Sets the navigation service to be used by this component and updates the navigation service
     * for the win condition checker if it is already initialized.
     *
     * @param navigationService the NavigationService instance to be set
     */
    public void setNavigationService(NavigationService navigationService) {
        this.navigationService = navigationService;
        if (winConditionChecker != null) {
            winConditionChecker.setNavigationService(navigationService);
        }

    }

    /**
     * Aktualisiert die UI nach einer Undo- oder Redo-Operation.
     * Diese Methode sollte von UndoRedoController aufgerufen werden,
     * um die UI zu aktualisieren, ohne direkten Zugriff auf UI-Elemente zu haben.
     */
    public void updateUIAfterUndoRedo() {
        // Aktualisiere die Anzeige der Items
        renderWorld();

        // Aktualisiere die Schaltflächen in der UI
        updateEditorButtons();

        // Aktualisiere die Ansicht für den Löschmodus
        if (view != null) {
            view.setDeletionModeToggle(false);
        }

        // Aktualisiere den DragDropManager
        if (dragDropManager != null) {
            dragDropManager.setDeletionMode(false);
        }
    }


}