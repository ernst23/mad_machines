package mm.controller;

import javafx.animation.AnimationTimer;
import javafx.scene.input.DragEvent;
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
import mm.view.SimulationView;
import mm.view.renderer.TransparentOverlay;
import org.jbox2d.common.Vec2;
import org.jbox2d.dynamics.Body;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Refaktorierte LevelController-Klasse ohne direkte GUI-Abhängigkeiten.
 * Alle UI-Elemente werden über SimulationView und InventoryView injiziert.
 */
public class LevelController extends SimulationController {
    private InventoryController inventoryController;
    private InventoryView inventoryView;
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
    private Map<ItemType, Integer> initialAllowedAmounts = new HashMap<>();

    /**
     * Injiziert die NavigationService-Instanz.
     */
    public void setNavigationService(NavigationService navigationService) {
        this.navigationService = navigationService;
        if (winConditionChecker != null) {
            winConditionChecker.setNavigationService(navigationService);
        }
    }

    /**
     * Setzt die InventoryView und initialisiert den InventoryController.
     */
    public void setInventoryView(InventoryView inventoryView) {
        this.inventoryView = inventoryView;
        this.inventoryController = new InventoryController(inventoryView, false);
    }

    @Override
    public void setView(SimulationView view) {
        super.setView(view);
    }

    @Override
    public boolean canUndo() {
        return undoRedoController.canUndo();
    }

    @Override
    public boolean canRedo() {
        return undoRedoController.canRedo();
    }

    @Override
    public void undo() {
        if (undoRedoController.canUndo()) {
            undoRedoController.undo();
            updateUIAfterUndoRedo();
        }
    }

    @Override
    public void redo() {
        if (undoRedoController.canRedo()) {
            undoRedoController.redo();
            updateUIAfterUndoRedo();
        }
    }

    @Override
    public void onBack() {
        if (isSimulating) {
            // Laufende Simulation abbrechen
            isSimulating = false;
            gameLoop.stop();
            view.updateSimulationButtonText("Simulate");
            view.setSimulateButtonEnabled(true);
            view.setControlsEnabled(true);
        }

        navigationService.showMenu();
    }

    @Override
    public void handleObjectDrop(TransparentOverlay overlay, DragEvent event) {
        if (isSimulating) return;

        // 1) NoPlaceZone-Check
        List<Float> dims = PhysicsConfig.getItemSize(PhysicsFactory.getItemType(overlay.getBody()));
        float width = dims.get(0);
        float height = dims.get(1);
        if (isInNoPlaceZone(event.getX(), event.getY(), width, height)) {
            System.out.println("[LevelController] Cannot move into NoPlaceZone");
            return;
        }

        // 2) Platz-Verfügbarkeit prüfen
        Body body = overlay.getBody();
        float worldX = (float) (event.getX() / PhysicsConfig.PIXELS_PER_METER);
        float worldY = (float) ((simulationCanvas.getHeight() - event.getY()) / PhysicsConfig.PIXELS_PER_METER);
        ItemType type = PhysicsFactory.getItemType(body);
        if (simulationModel.isSpaceUsedByOtherObject(worldX, worldY, type, body)) return;

        // 3) Move + Undo-Action
        Vec2 oldPos = body.getPosition();
        Item before = new Item(type, oldPos.x, oldPos.y, body.getAngle(), body.getUserData().toString());
        simulationModel.moveBody(body, worldX, worldY, body.getAngle());
        Item after = new Item(type, worldX, worldY, body.getAngle(), body.getUserData().toString());
        undoRedoController.addAction(new Action(after, before, "move"));

        // 4) Finish
        event.setDropCompleted(true);
        renderWorld();
    }

    @Override
    public void handleInventoryDrop(DragEvent event) {
        if (isSimulating) return;
        if (!event.getDragboard().hasString()) return;
        try {
            ItemType type = ItemType.valueOf(event.getDragboard().getString());
            placeItem(type, event.getX(), event.getY());
            event.setDropCompleted(true);
        } catch (IllegalArgumentException ignore) {
            // ungültiger ItemType im Dragboard
        }
    }

    public void initialize() {
        levelService = new LevelService();
        winConditionChecker = new WinConditionChecker();
        undoRedoController.setSimulationController(this);
        undoRedoController.setController(this);
        initializeSimulation();
        initializeEditorControls();
        setupSimulationTimer();
    }


    public void loadLevel(String levelName) {
        try {
            this.currentLevelName = levelName;
            Level level = levelService.loadLevel(levelName);
            this.currentLevel = level;

            // Puffer für initiale Mengen …
            initialAllowedAmounts.clear();
            for (Item allowed : level.getAllowedItems()) {
                initialAllowedAmounts.put(allowed.getType(), allowed.getAmount());
            }

            undoRedoController.setCurrentLevel(level);

            inventoryController.initializeAllowedItemsList(level.getAllowedItems());
            initializeAllowedItemsList();

            createLevelItems();
        } catch (Exception e) {
            System.err.println("Fehler beim Laden des Levels: " + e.getMessage());
        }

        // ── NEU: Deletion-Mode ausschalten ──
        if (dragDropManager != null) {
            dragDropManager.setDeletionMode(false);
        }
        view.setDeletionModeToggle(false);
        updateEditorButtons();

    }

    /**
     * Initialisiert das Inventar in der View mit den erlaubten Items des aktuellen Levels.
     */
    private void initializeAllowedItemsList() {
        // currentLevel muss vorher nicht-null sein
        inventoryController.initializeAllowedItemsList(currentLevel.getAllowedItems());
    }

    private void createLevelItems() {
        for (Item item : currentLevel.getItems()) {
            createPhysicsItem(
                    item.getX() * PhysicsConfig.PIXELS_PER_METER,
                    simulationCanvas.getHeight() - (item.getY() * PhysicsConfig.PIXELS_PER_METER),
                    item.getAngle(), item.getType(), item.getId(), false);
        }
    }

    @Override
    public void toggleSimulation() {
        isSimulating = !isSimulating;
        if (isSimulating) {
            gameLoop.start();
            view.updateSimulationButtonText("Simulation läuft...");
            view.setSimulateButtonEnabled(false); // Button sperren
        } else {
            gameLoop.stop();
            view.updateSimulationButtonText("Simulate");
            view.setSimulateButtonEnabled(true); // Button wieder aktivieren
        }
        view.setControlsEnabled(!isSimulating);

        if (isSimulating) startLevelSimulation();
        else stopLevelSimulation();
    }

    private void startLevelSimulation() {
        simulationStartTime = System.currentTimeMillis();
        restStartTime = null;
        savedMutableItems = new ArrayList<>();
        for (Body b = simulationModel.getWorld().getBodyList(); b != null; b = b.getNext()) {
            if (PhysicsFactory.isMutable(b)) {
                Vec2 p = b.getPosition();
                savedMutableItems.add(new Item(PhysicsFactory.getItemType(b), p.x, p.y, Math.toDegrees((b.getAngle())), b.getUserData().toString()));
            }
        }
        gameLoop.start();
        timerAnimation.start();
        view.setControlsEnabled(false);
    }

    private void stopLevelSimulation() {
        view.updateSimulationButtonText("Simulate");
        gameLoop.stop();
        timerAnimation.stop();
        view.setControlsEnabled(true);
        view.setSimulateButtonEnabled(true);
    }

    private void setupSimulationTimer() {
        timerAnimation = new AnimationTimer() {
            public void handle(long now) {
                if (!isSimulating) return;
                updateSimulationTime();
                checkTimeoutCondition();
                checkRestingState();
            }
        };
    }

    private void updateSimulationTime() {
        long rem = Math.max(0, (MAX_SIMULATION_TIME - (System.currentTimeMillis() - simulationStartTime)) / 1000);
        view.updateSimulationButtonText("Simulation (" + rem + "s)");
    }

    private void checkTimeoutCondition() {
        if (System.currentTimeMillis() - simulationStartTime >= MAX_SIMULATION_TIME) {
            stopSimulation();
            checkWinCondition(true);
            view.setSimulateButtonEnabled(true);
        }
    }

    private void checkRestingState() {
        if (!isWorldAtRest()) {
            restStartTime = null;
            return;
        }
        if (restStartTime == null) {
            restStartTime = System.currentTimeMillis();
            return;
        }
        if (System.currentTimeMillis() - restStartTime >= REST_DURATION) {
            stopSimulation();
            checkWinCondition(false);
            view.setSimulateButtonEnabled(true);
        }
    }

    @Override
    protected void stopSimulation() {
        super.stopSimulation();
        timerAnimation.stop();
        view.updateSimulationButtonText("Simulate");
    }

    private void checkWinCondition(boolean isTimeout) {
        winConditionChecker.checkAndHandleWinCondition(simulationModel.getWorld(), currentLevel, isTimeout);
        resetSimulation();
    }

    @Override
    public void resetSimulation() {
        // 1) Simulation stoppen und Canvas/Overlays leeren
        stopSimulation();
        initializeWorld();
        dragLayer.getChildren().clear();

        // 2) Level komplett neu laden (darin sind nur die fixen, non-mutable Items)
        Level originalLevel = levelService.loadLevel(currentLevelName);
        currentLevel.getItems().clear();
        loadLevel(currentLevelName);

        // 3) Ursprüngliche Bestände merken
        Map<ItemType, Integer> originalAmounts = new HashMap<>();
        for (Item allowedItem : currentLevel.getAllowedItems()) {
            originalAmounts.put(allowedItem.getType(), allowedItem.getAmount());
        }

        // 4) Falls wir vor der Simulation mutable Items gespeichert haben, diese zurücklegen
        if (savedMutableItems != null && !savedMutableItems.isEmpty()) {
            // 4a) Zähle, wie viele Items pro Typ wiederhergestellt werden
            Map<ItemType, Integer> placedCounts = new HashMap<>();
            for (Item item : savedMutableItems) {
                placedCounts.merge(item.getType(), 1, Integer::sum);
            }

            // 4b) Alle savedMutableItems wieder anlegen
            for (Item mutableItem : savedMutableItems) {
                Body body = simulationModel.createBody(
                        (float) mutableItem.getX(),
                        (float) mutableItem.getY(),
                        mutableItem.getAngle(),
                        mutableItem.getType(),
                        mutableItem.getId(),
                        true  // mutable
                );
                createBodyWithOverlay(body);
            }
            renderWorld();

            // 4c) Inventar-Counts an die Original-Mengen minus platzierte mutables anpassen
            for (Item allowedItem : currentLevel.getAllowedItems()) {
                ItemType type = allowedItem.getType();
                int orig = originalAmounts.getOrDefault(type, 0);
                int placed = placedCounts.getOrDefault(type, 0);
                allowedItem.setAmount(orig - placed);
            }

            // 4d) Liste zurücksetzen
            savedMutableItems.clear();
        } else {
            // 5) Kein mutable-Restore nötig → Inventar auf Original-Mengen zurücksetzen
            for (Item allowedItem : currentLevel.getAllowedItems()) {
                ItemType type = allowedItem.getType();
                allowedItem.setAmount(originalAmounts.getOrDefault(type, 0));
            }
        }

        // 6) UI/Initalisierung aufrufen
        initializeAllowedItemsList();
        updateEditorButtons();
        view.setDeletionModeToggle(false);
        if (dragDropManager != null) {
            dragDropManager.setDeletionMode(false);
        }
        view.setSimulateButtonEnabled(true);

        // Undo/Redo-Historie komplett zurücksetzen ───
        actions.clear();
        actions.add(new Action(null, "init"));
        undoRedoController.setActions(actions);
        undoRedoController.setPointer(actions.size());
        //Buttons gleich neu rendern
        view.updateUndoRedoButtons(false, false);

        // Noch einmal rendern
        renderWorld();
    }


    private Level getLevelCopy(String name) {
        return levelService.loadLevel(name);
    }

    public void updateUIAfterUndoRedo() {
        super.initializeEditorControls();
        super.renderWorld(); // rendert Welt & Buttons

        // Gehe jeden ItemType durch und berechne neuen Bestand:
        for (Item invItem : inventoryController.getCurrentAllowedItems()) {
            ItemType type = invItem.getType();
            int original = initialAllowedAmounts.getOrDefault(type, 0);

            // Zähle nur die dynamisch platzierbaren (mutable) Items dieses Typs:
            long placedCount = currentLevel.getItems().stream()
                    .filter(i -> i.getType() == type && i.isMutable())
                    .count();

            int newAmount = original - (int) placedCount;
            // Nie unter 0 gehen:
            if (newAmount < 0) {
                newAmount = 0;
            }

            inventoryController.updateAllowedItemAmount(
                    type,
                    newAmount,
                    inventoryController.getCurrentAllowedItems()
            );
        }
    }

    @Override
    public void onPlace(MouseEvent e) {
        if (isSimulating || e.getButton() != MouseButton.PRIMARY) return;
        ItemType selectedType = inventoryController.getSelectedItemType();
        if (selectedType == null) {
            System.out.println("[LevelController] onPlace: Kein Objekttyp ausgewählt.");
            return;
        }
        placeItem(selectedType, e.getX(), e.getY());
    }


    private void placeItem(ItemType type, double screenX, double screenY) {
        // 1) Aktuellen Bestand holen
        int currentAmount = inventoryController.getCurrentAllowedItems().stream()
                .filter(i -> i.getType() == type)
                .findFirst().map(Item::getAmount)
                .orElse(0);
        if (currentAmount <= 0) {
            System.out.println("[LevelController] placeItem: Kein Bestand für " + type);
            return;
        }

        // 2) Platz prüfen (Screen→Physics)
        Vec2 phys = CoordinateConverter.screenToPhysicsCoordinates(
                screenX, screenY, simulationCanvas.getHeight());
        if (simulationModel.isSpaceUsedByOtherObject(phys.x, phys.y, type, null)) {
            System.out.println("[LevelController] placeItem: Platz belegt bei (" + phys.x + "," + phys.y + ")");
            return;
        }

        // 3) No-Place-Zone check
        List<Float> dims = PhysicsConfig.getItemSize(type);
        if (isInNoPlaceZone(screenX, screenY, dims.get(0), dims.get(1))) {
            System.out.println("[LevelController] placeItem: NoPlaceZone verhindert Platzierung");
            return;
        }

        // 4) Physics-Item und Overlay anlegen
        String itemId = "dynamic_" + System.currentTimeMillis() + "_" + Math.random();
        createPhysicsItem(screenX, screenY, 0, type, itemId, true);

        // 5) Level-Model aktualisieren
        Item placed = new Item(type, phys.x, phys.y, 0, itemId);
        currentLevel.addItem(placed);

        // 6) Inventory aktualisieren
        inventoryController.updateAllowedItemAmount(
                type, currentAmount - 1, inventoryController.getCurrentAllowedItems());

        // 7) Undo/Redo-Eintrag
        undoRedoController.addAction(new Action(
                placed, "place", type, currentAmount, currentAmount - 1));

        // 8) UI updaten
        renderWorld();
        updateEditorButtons();
    }

    @Override
    public void onDelete(MouseEvent e) {
        if (isSimulating) return;

        // 1) Körper finden
        Vec2 wp = CoordinateConverter.screenToPhysicsCoordinates(
                e.getX(), e.getY(), simulationCanvas.getHeight()
        );
        Body b = findBodyAtPoint(wp);
        if (b == null || !PhysicsFactory.isMutable(b)) return;

        // 2) Item-Daten auslesen
        String id = b.getUserData().toString();
        ItemType type = PhysicsFactory.getItemType(b);

        // 3) Alter Bestand aus InventoryController
        int currentAmount = inventoryController.getCurrentAllowedItems().stream()
                .filter(it -> it.getType() == type)
                .findFirst()
                .map(Item::getAmount)
                .orElse(0);

        // 4) Item aus LevelModel entfernen
        currentLevel.getItems().removeIf(item -> id.equals(item.getId()));

        // 5) Undo-Action anlegen (remove → dann beim Undo +1 Bestand)
        Item deleted = new Item(type, b.getPosition().x, b.getPosition().y, b.getAngle(), id);
        Action action = new Action(
                deleted,
                "remove",
                type,
                currentAmount,
                currentAmount + 1
        );
        undoRedoController.addAction(action);

        // 6) Physikalisches Item entfernen
        removePhysicsItem(wp.x, wp.y);

        // 7) InventoryController updaten
        inventoryController.updateAllowedItemAmount(
                type,
                currentAmount + 1,
                inventoryController.getCurrentAllowedItems()
        );

        // 8) Buttons updaten
        updateEditorButtons();
    }

}
