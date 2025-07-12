package mm.controller;

import javafx.scene.input.DragEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import mm.config.PhysicsConfig;
import mm.controller.InventoryController.OnAmountChangedListener;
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
import java.util.List;

/**
 * Refaktorierte SandboxController-Klasse ohne direkte GUI-Abhängigkeiten.
 * Alle UI-Elemente werden über die SimulationView und InventoryView injiziert.
 */
public class SandboxController extends SimulationController implements OnAmountChangedListener {
    private NavigationService navigationService;
    private LevelService levelService;
    private InventoryController inventoryController;
    private InventoryView inventoryView;
    private Level currentLevel;

    /**
     * Wird vom Save-Button der View aufgerufen.
     */
    public void onSaveButtonClicked() {
        System.out.println("[SandboxController] onSaveButtonClicked");
        view.showSaveLevelDialog(this::saveLevel);
    }

    /**
     * Wird vom Load-Button der View aufgerufen.
     */
    public void onLoadButtonClicked() {
        System.out.println("[SandboxController] onLoadButtonClicked");
        List<String> available = levelService.getAvailableLevels();
        view.showLoadLevelDialog(available, levelName -> {
            try {
                currentLevel = levelService.loadLevel(levelName);
                // Simulation und Canvas zurücksetzen
                stopSimulation();
                initializeWorld();
                renderWorld();
                // Inventar aktualisieren
                inventoryController.initializeAllowedItemsList(currentLevel.getAllowedItems());
            } catch (Exception ex) {
                view.showErrorMessage("Fehler beim Laden: " + ex.getMessage());
            }
        });
    }

    /**
     * Wird vom Set-Target-Button der View aufgerufen.
     */
    public void onSetTargetButtonClicked() {
        System.out.println("[SandboxController] onSetTargetButtonClicked");
        List<Item> winZones = getCurrentWinZones();
        List<Item> targets = getPotentialTargets();
        view.showTargetSelectionDialog(winZones, targets, this::setTarget);
    }


    /**
     * Injiziert die NavigationService-Instanz.
     */
    public void setNavigationService(NavigationService navigationService) {
        this.navigationService = navigationService;
    }

    /**
     * Setzt die SimulationView für die SimulationController-Basis.
     */
    @Override
    public void setView(SimulationView view) {
        super.setView(view);
    }

    /**
     * Injiziert die InventoryView und initialisiert den InventoryController.
     */
    public void setInventoryView(InventoryView inventoryView) {
        this.inventoryView = inventoryView;
        this.inventoryController = new InventoryController(inventoryView, true);
        this.inventoryController.setOnAmountChangedListener(this);
    }

    /**
     * Liefert zurück, ob eine Undo-Operation möglich ist.
     */
    @Override
    public boolean canUndo() {
        return undoRedoController.canUndo();
    }

    /**
     * Liefert zurück, ob eine Redo-Operation möglich ist.
     */
    @Override
    public boolean canRedo() {
        return undoRedoController.canRedo();
    }

    /**
     * Führt eine Undo-Operation aus.
     */
    @Override
    public void undo() {
        undoRedoController.undo();
    }

    /**
     * Führt eine Redo-Operation aus.
     */
    @Override
    public void redo() {
        undoRedoController.redo();
    }

    /**
     * Navigiert zurück zum Menü.
     */
    @Override
    public void onBack() {
        navigationService.showMenu();
    }

    /**
     * Verarbeitet das Ablegen eines TransparentOverlay-Objekts.
     */
    @Override
    public void handleObjectDrop(TransparentOverlay overlay, DragEvent event) {
        if (isSimulating) return;
        Body body = overlay.getBody();
        float worldX = (float) (event.getX() / PhysicsConfig.PIXELS_PER_METER);
        float worldY = (float) ((simulationCanvas.getHeight() - event.getY()) /
                PhysicsConfig.PIXELS_PER_METER);
        ItemType type = PhysicsFactory.getItemType(body);
        if (simulationModel.isSpaceUsedByOtherObject(worldX, worldY, type, body)) {
            System.out.println("Hier ist kein Platz für dieses Objekt.");
            return;
        }
        Vec2 oldPos = body.getPosition();
        Item itemBefore = new Item(type, oldPos.x, oldPos.y, (float) Math.toDegrees(body.getAngle()), body.getUserData().toString());
        simulationModel.moveBody(body, worldX, worldY, (float) Math.toDegrees(body.getAngle()));
        Item itemAfter = new Item(type, worldX, worldY, (float) Math.toDegrees(body.getAngle()), body.getUserData().toString());
        Action action = new Action(itemAfter, itemBefore, "move");
        undoRedoController.addAction(action);
        event.setDropCompleted(true);
        renderWorld();
    }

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

            // Prüfe, ob der Platz frei ist
            if (simulationModel.isSpaceUsedByOtherObject(phys.x, phys.y, type, null)) {
                System.out.println("Hier ist kein Platz für dieses Objekt.");
                return;
            }

            String id = "sandbox_" + System.currentTimeMillis() + "_" + Math.random();
            createPhysicsItem(e.getX(), e.getY(), 0, type, id, true);
            Item placed = new Item(type, phys.x, phys.y, 0, id);

            // Action mit Menge
            for (Item allowed : currentLevel.getAllowedItems()) {
                if (allowed.getType() == type && allowed.getAmount() > 0) {
                    int currentAmount = allowed.getAmount();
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

            // WIN_ZONE zum Level hinzufügen
            if (type == ItemType.WIN_ZONE) {
                if (currentLevel.getItems() == null) {
                    currentLevel.setItems(new ArrayList<>());
                }
                Item item = new Item(type, phys.x, phys.y, 0, id);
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
     * Verarbeitet das Ablegen eines Inventar-Items.
     */
    @Override
    public void handleInventoryDrop(DragEvent event) {
        if (isSimulating) return;
        if (event.getDragboard().hasString()) {
            try {
                double x = event.getX();
                double y = event.getY();
                float worldX = (float) (x / PhysicsConfig.PIXELS_PER_METER);
                float worldY = (float) ((simulationCanvas.getHeight() - y) /
                        PhysicsConfig.PIXELS_PER_METER);
                String id = "sandbox_" + System.currentTimeMillis() + "_" + Math.random();
                ItemType type = ItemType.valueOf(event.getDragboard().getString());
                if (simulationModel.isSpaceUsedByOtherObject(worldX, worldY, type, null)) {
                    System.out.println("Hier ist kein Platz für dieses Objekt.");
                    return;
                }
                createPhysicsItem(x, y, 0, type, id, true);
                Item placed = new Item(type, worldX, worldY, 0, id);
                // Action mit Menge
                for (Item allowed : currentLevel.getAllowedItems()) {
                    if (allowed.getType() == type && allowed.getAmount() > 0) {
                        int currentAmount = allowed.getAmount();
                        undoRedoController.addAction(new Action(
                                placed, "place", type,
                                currentAmount, currentAmount - 1
                        ));
                        break;
                    }
                }
                updateEditorButtons();
            } catch (IllegalArgumentException e) {
                System.err.println("Ungültiger ItemType: " + event.getDragboard().getString());
            }
        }
    }

    /**
     * Initialisiert Controller, Simulation und Inventar.
     */
    public void initialize() {
        levelService = new LevelService();
        currentLevel = new Level("sandbox");
        undoRedoController.setSimulationController(this);
        undoRedoController.setController(this);
        actions.add(new Action(null, "init"));
        initializeSimulation();
        initializeEditorControls();
        // Inventory initialisieren
        List<Item> defaultItems = createDefaultItems();
        currentLevel.setAllowedItems(defaultItems);
        inventoryController.initializeAllowedItemsList(defaultItems);
    }

    private List<Item> createDefaultItems() {
        List<Item> items = new ArrayList<>();
        for (ItemType type : ItemType.values()) {
            Item it = new Item(type, 0);
            it.setIsMutable(true);
            items.add(it);
        }
        return items;
    }

    /**
     * Listener für Inventar-Änderungen.
     */
    @Override
    public void onAmountChanged(ItemType type, int newAmount) {
        for (Item allowed : currentLevel.getAllowedItems()) {
            if (allowed.getType() == type) {
                allowed.setAmount(newAmount);
                break;
            }
        }
    }

    /**
     * Überschriebene Simulation um Button-Text via View zu setzen.
     */
    @Override
    public void toggleSimulation() {
        super.toggleSimulation();
        // SimulationView kümmert sich um Button-Text und Controls
    }

    /**
     * Reset der Simulation und Re-Initialisierung der Items.
     */
    @Override
    public void resetSimulation() {
        super.resetSimulation();
        initializeSimulation();
        initializeEditorControls();
        inventoryController.initializeAllowedItemsList(currentLevel.getAllowedItems());
    }

    /**
     * Liefert alle aktuell in der Simulation vorhandenen WIN_ZONE‐Items.
     * Zuerst aus der Physik-Welt, falls nichts gefunden wird als Fallback aus currentLevel.getItems().
     */
    private List<Item> getCurrentWinZones() {
        List<Item> winZones = new ArrayList<>();
        // 1) Aus der laufenden Physik-Welt
        if (simulationModel != null && simulationModel.getWorld() != null) {
            org.jbox2d.dynamics.World world = simulationModel.getWorld();
            org.jbox2d.dynamics.Body body = world.getBodyList();
            while (body != null) {
                Object ud = body.getUserData();
                if (ud instanceof Item) {
                    Item item = (Item) ud;
                    if (item.getType() == ItemType.WIN_ZONE) {
                        winZones.add(item);
                    }
                }
                body = body.getNext();
            }
        }
        // 2) Fallback auf currentLevel
        if (winZones.isEmpty() && currentLevel != null && currentLevel.getItems() != null) {
            for (Item item : currentLevel.getItems()) {
                if (item.getType() == ItemType.WIN_ZONE) {
                    winZones.add(item);
                }
            }
        }
        return winZones;
    }

    /**
     * Liefert alle möglichen Zielobjekte (alles außer WIN_ZONE, NO_PLACE_ZONE, PLANK, LOG).
     * Zuerst aus der Physik-Welt, falls nichts gefunden als Fallback aus currentLevel.getItems().
     */
    private List<Item> getPotentialTargets() {
        List<Item> targets = new ArrayList<>();
        // 1) Aus der laufenden Physik-Welt
        if (simulationModel != null && simulationModel.getWorld() != null) {
            org.jbox2d.dynamics.World world = simulationModel.getWorld();
            org.jbox2d.dynamics.Body body = world.getBodyList();
            while (body != null) {
                ItemType itemType = PhysicsFactory.getItemType(body);
                if (itemType != null
                        && itemType != ItemType.WIN_ZONE
                        && itemType != ItemType.NO_PLACE_ZONE
                        && itemType != ItemType.PLANK
                        && itemType != ItemType.LOG) {

                    Vec2 pos = body.getPosition();
                    String id = body.getUserData() != null ? body.getUserData().toString() : "unknown";
                    double angleDeg = Math.toDegrees(body.getAngle());
                    Item item = new Item(itemType, pos.x, pos.y, angleDeg, id);
                    targets.add(item);
                }
                body = body.getNext();
            }
        }
        // 2) Fallback auf currentLevel
        if (targets.isEmpty() && currentLevel != null && currentLevel.getItems() != null) {
            for (Item item : currentLevel.getItems()) {
                ItemType type = item.getType();
                if (type != ItemType.WIN_ZONE
                        && type != ItemType.NO_PLACE_ZONE
                        && type != ItemType.PLANK
                        && type != ItemType.LOG) {
                    targets.add(item);
                }
            }
        }
        return targets;
    }

    /**
     * Speichert das aktuelle Sandbox-Level unter dem angegebenen Namen.
     *
     * @param levelName der Name, unter dem das Level gespeichert werden soll
     */
    private void saveLevel(String levelName) {
        System.out.println("[SandboxController] saveLevel: " + levelName);
        try {
            // Erstelle eine Kopie des aktuellen Levels inkl. Items und Inventar
            Level levelToSave = createCurrentLevel(levelName);
            // Speichere über den Service
            levelService.saveLevel(levelToSave);
            // Aktualisiere das aktuelle Level-Objekt
            currentLevel = levelToSave;
            view.showSuccessMessage("Level erfolgreich gespeichert: " + levelName);
        } catch (Exception e) {
            view.showErrorMessage("Fehler beim Speichern des Levels: " + e.getMessage());
        }
    }

    /**
     * Erzeugt ein neues Level-Objekt (mit Name, Inventar und allen aktuellen Items),
     * das anschließend von saveLevel() verwendet wird.
     *
     * @param levelName Name des zu erstellenden Levels
     * @return das komplett aufgebaute Level
     */
    private Level createCurrentLevel(String levelName) {
        // 1) Neues Level mit dem gewünschten Namen erstellen
        Level level = new Level(levelName);

        // 2) Nur Inventar‐Items mit amount > 0 übernehmen
        if (currentLevel != null && currentLevel.getAllowedItems() != null) {
            List<Item> allowedItems = new ArrayList<>();
            for (Item allowedItem : currentLevel.getAllowedItems()) {
                if (allowedItem.getAmount() > 0) {
                    Item copy = new Item(allowedItem.getType(), allowedItem.getAmount());
                    copy.setIsMutable(true);
                    allowedItems.add(copy);
                }
            }
            level.setAllowedItems(allowedItems);
        }

        // 3) Alle aktuell in der Physik‐Welt liegenden Items einsammeln
        List<Item> currentItems = new ArrayList<>();
        if (simulationModel != null && simulationModel.getWorld() != null) {
            org.jbox2d.dynamics.World world = simulationModel.getWorld();
            org.jbox2d.dynamics.Body body = world.getBodyList();
            while (body != null) {
                ItemType itemType = PhysicsFactory.getItemType(body);
                if (itemType != null) {
                    Vec2 pos = body.getPosition();
                    String id = body.getUserData() != null
                            ? body.getUserData().toString()
                            : "unknown";
                    double angleDeg = Math.toDegrees(body.getAngle());

                    // Neues Item anlegen (nicht mutable im gespeicherten Level)
                    Item item = new Item(itemType, pos.x, pos.y, angleDeg, id);
                    item.setIsMutable(false);

                    // WIN_ZONE‐Targets übernehmen, falls vorhanden
                    if (itemType == ItemType.WIN_ZONE
                            && currentLevel != null
                            && currentLevel.getItems() != null) {
                        for (Item lvlItem : currentLevel.getItems()) {
                            if (lvlItem.getType() == ItemType.WIN_ZONE
                                    && lvlItem.getId().equals(id)) {
                                item.setTargetId(lvlItem.getTargetId());
                                break;
                            }
                        }
                    }

                    currentItems.add(item);
                }
                body = body.getNext();
            }
        }
        level.setItems(currentItems);

        return level;
    }

    /**
     * Wird aufgerufen, wenn der User im "Set Target"-Dialog ein Target auswählt.
     *
     * @param winZoneId Die ID der ausgewählten WIN_ZONE
     * @param targetId  Die ID des ausgewählten Ziel-Objekts
     */
    private void setTarget(String winZoneId, String targetId) {
        System.out.println("[SandboxController] setTarget: winZoneId=" + winZoneId + ", targetId=" + targetId);
        // Ziel in currentLevel speichern
        if (currentLevel != null && currentLevel.getItems() != null) {
            for (Item item : currentLevel.getItems()) {
                if (item.getType() == ItemType.WIN_ZONE && winZoneId.equals(item.getId())) {
                    item.setTargetId(targetId);
                    System.out.println("[SandboxController] Target für WIN_ZONE " + winZoneId + " gesetzt auf " + targetId);
                    break;
                }
            }
        }
    }


}
