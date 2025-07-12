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
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Refaktorierte SandboxController-Klasse ohne direkte GUI-Abhängigkeiten.
 * Alle UI-Elemente werden über die SimulationView und InventoryView injiziert.
 */
public class SandboxController extends SimulationController implements OnAmountChangedListener {
    private NavigationService navigationService;
    private final LevelService levelService = new LevelService();

    // ─── NEU: Felder zum Speichern des Vor-Simulations-Zustands ────────────────────
    /**
     * Alle dynamischen (mutable) Items zum Simulationsstart merken
     */
    private final List<Item> savedMutableItems = new ArrayList<>();
    /**
     * Bestände im Inventar zum Simulationsstart merken
     */
    private final Map<ItemType, Integer> savedInventoryAmounts = new HashMap<>();


    // → Views, die von JavaFXSandboxView injiziert werden
    private SimulationView view;

    // → Controller fürs Inventar
    private InventoryController inventoryController;

    // Das Sandbox-“Level” speichert gemutete Items
    private Level currentLevel = new Level("sandbox");

    /**
     * Wird von der View aufgerufen, um die SimulationView zu setzen.
     */
    public void setView(SimulationView view) {
        super.setView(view);
        this.view = view;
    }

    /**
     * Wird von der View aufgerufen, um die InventoryView zu setzen
     * und den InventoryController zu initialisieren.
     */
    public void setInventoryView(InventoryView iv) {
        this.inventoryController = new InventoryController(iv, true);
        this.inventoryController.setOnAmountChangedListener(this);
    }

    /**
     * Wird vom Save-Button der View aufgerufen.
     */
    public void onSaveButtonClicked() {
        view.showSaveLevelDialog((name, description) -> saveLevel(name, description));
    }

    /**
     * Wird vom Load-Button der View aufgerufen.
     */
    public void onLoadButtonClicked() {
        System.out.println("[SandboxController] onLoadButtonClicked");
        // Liste aller vorhandenen Level ermitteln
        List<String> available = levelService.getAvailableLevels();
        // Dialog anzeigen und Callback behandeln
        view.showLoadLevelDialog(available, levelName -> {
            try {
                // 1) Leveldaten laden
                currentLevel = levelService.loadLevel(levelName);

                // 2) Simulation/Welt komplett zurücksetzen
                stopSimulation();
                initializeWorld();
                dragLayer.getChildren().clear();

                // 3) Inventar mit den erlaubten Items neu befüllen
                inventoryController.initializeAllowedItemsList(currentLevel.getAllowedItems());

                // 4) Alle Items aus currentLevel in die Physik-Welt und auf's Canvas legen
                for (Item item : currentLevel.getItems()) {
                    // Physik-Position zurück in Screen-Koordinaten und Overlay anlegen
                    double screenX = item.getX() * PhysicsConfig.PIXELS_PER_METER;
                    double screenY = simulationCanvas.getHeight() - (item.getY() * PhysicsConfig.PIXELS_PER_METER);
                    createPhysicsItem(
                            screenX,
                            screenY,
                            item.getAngle(),      // Winkel in Grad, so wie ihr ihn speichert
                            item.getType(),
                            item.getId(),
                            item.isMutable()
                    );
                }

                // 5) Buttons und Modus zurücksetzen
                view.setDeletionModeToggle(false);
                if (dragDropManager != null) {
                    dragDropManager.setDeletionMode(false);
                }
                updateEditorButtons();

                System.out.println("[SandboxController] Level „" + levelName + "“ geladen.");
            } catch (Exception ex) {
                ex.printStackTrace();
                view.showErrorMessage("Fehler beim Laden des Levels: " + ex.getMessage());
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

    public void onPlace(MouseEvent e) {
        if (isSimulating || e.getButton() != MouseButton.PRIMARY) return;
        ItemType sel = inventoryController.getSelectedItemType();
        if (sel == null) {
            System.out.println("[Sandbox] onPlace: kein Typ ausgewählt");
            return;
        }
        placeItem(sel, e.getX(), e.getY());
    }

    /**
     * Legt ein neues Item an, updatet Inventar & Undo/Redo, rendert neu.
     */
    private void placeItem(ItemType type, double x, double y) {
        // 1) aktuellen Bestand holen und prüfen entfällt

        // 2) Physics-Koord. + Raumprüfung
        Vec2 phys = CoordinateConverter.screenToPhysicsCoordinates(x, y, simulationCanvas.getHeight());
        if (simulationModel.isSpaceUsedByOtherObject(phys.x, phys.y, type, null)) {
            System.out.println("[Sandbox] Platz belegt");
            return;
        }

        // 3) NoPlaceZone prüfen entfällt

        // 4) Item in Physik-Welt + Overlay anlegen
        String id = "sandbox_" + System.currentTimeMillis();
        createPhysicsItem(x, y, 0, type, id, true);

        // 5) Modell, Inventar & Undo/Eingabe
        Item placed = new Item(type, phys.x, phys.y, 0, id);
        placed.setMutable(true);
        currentLevel.addItem(placed);
        undoRedoController.addAction(new Action(placed, "place"));

        // 6) UI neu zeichnen
        renderWorld();
        updateEditorButtons();
    }


    @Override
    public void handleObjectDrop(TransparentOverlay overlay, DragEvent event) {
        if (isSimulating) return;

        // NoPlaceZone prüfen
        ItemType type = PhysicsFactory.getItemType(overlay.getBody());
        List<Float> d = PhysicsConfig.getItemSize(type);
        if (isInNoPlaceZone(event.getX(), event.getY(), d.get(0), d.get(1))) {
            System.out.println("[Sandbox] Cannot move into NoPlaceZone");
            return;
        }

        // Raumprüfung
        Body body = overlay.getBody();
        float wx = (float) (event.getX() / PhysicsConfig.PIXELS_PER_METER);
        float wy = (float) ((simulationCanvas.getHeight() - event.getY()) / PhysicsConfig.PIXELS_PER_METER);
        if (simulationModel.isSpaceUsedByOtherObject(wx, wy, type, body)) {
            System.out.println("[Sandbox] Space occupied");
            return;
        }

        // Move + Undo
        Vec2 old = body.getPosition();
        Item before = new Item(type, old.x, old.y, body.getAngle(), body.getUserData().toString());
        simulationModel.moveBody(body, wx, wy, body.getAngle());
        Item after = new Item(type, wx, wy, body.getAngle(), body.getUserData().toString());
        undoRedoController.addAction(new Action(after, before, "move"));

        event.setDropCompleted(true);
        renderWorld();
        updateEditorButtons();
    }


    /**
     * Verarbeitet das Ablegen eines Inventar-Items.
     */
    @Override
    public void handleInventoryDrop(DragEvent event) {
        if (isSimulating || !event.getDragboard().hasString()) return;
        try {
            ItemType type = ItemType.valueOf(event.getDragboard().getString());
            placeItem(type, event.getX(), event.getY());
            event.setDropCompleted(true);
        } catch (IllegalArgumentException ignored) {
            // ungültiger Typ im Dragboard
        }
    }


    /**
     * Initialisiert Controller, Simulation und Inventar.
     */
    public void initialize() {
        // 1) Simulation (Canvas, Events, Physik, Undo/Redo) initialisieren
        initializeSimulation();

        // 2) Editor-Controls (Undo/Redo, Delete-Toggle) einrichten
        initializeEditorControls();

        // Delete-Toggle am Anfang off
        view.setDeletionModeToggle(false);

        // 3) Sandbox-Inventar mit allen ItemTypes (Anzahl 0)
        List<Item> defaults = new ArrayList<>();
        for (ItemType t : ItemType.values()) {
            Item i = new Item(t, 0);
            i.setIsMutable(true);
            defaults.add(i);
        }
        currentLevel.setAllowedItems(defaults);
        inventoryController.initializeAllowedItemsList(defaults);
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
        // 1) Wenn wir gerade *starten*, Zustand sichern
        if (!isSimulating) {
            savedMutableItems.clear();
            // a) Mutable-Bodies in Item-Objekte umwandeln
            for (Body b = simulationModel.getWorld().getBodyList(); b != null; b = b.getNext()) {
                if (PhysicsFactory.isMutable(b)) {
                    Vec2 p = b.getPosition();
                    savedMutableItems.add(new Item(
                            PhysicsFactory.getItemType(b),
                            p.x, p.y,
                            Math.toDegrees(b.getAngle()),    // Winkel merken in Grad
                            b.getUserData().toString()
                    ));
                }
            }
            // b) Inventar-Bestände merken
            savedInventoryAmounts.clear();
            for (Item inv : inventoryController.getCurrentAllowedItems()) {
                savedInventoryAmounts.put(inv.getType(), inv.getAmount());
            }
        }

        // 2) Basis-Logik (start/stop AnimationTimer + Button-Text) aufrufen
        super.toggleSimulation();

        // 3) Wenn wir gerade *stoppen*, Zustand wiederherstellen
        if (!isSimulating) {
            // a) Physik-Welt und Overlays neu initialisieren
            initializeWorld();
            dragLayer.getChildren().clear();

            // b) Inventar neu befüllen mit den gesicherten Beständen
            List<Item> allowed = new ArrayList<>();
            for (Map.Entry<ItemType, Integer> e : savedInventoryAmounts.entrySet()) {
                Item it = new Item(e.getKey(), e.getValue());
                it.setIsMutable(true);
                allowed.add(it);
            }
            inventoryController.initializeAllowedItemsList(allowed);

            // c) Alle gespeicherten mutable Items wieder anlegen
            for (Item item : savedMutableItems) {
                double screenX = item.getX() * PhysicsConfig.PIXELS_PER_METER;
                double screenY = simulationCanvas.getHeight()
                        - (item.getY() * PhysicsConfig.PIXELS_PER_METER);
                // Winkel zurück in Bogenmaß konvertieren
                double angleRad = Math.toRadians(item.getAngle());
                createPhysicsItem(
                        screenX, screenY,
                        angleRad,
                        item.getType(),
                        item.getId(),
                        true
                );
            }

            // d) UI-Modi und Buttons zurücksetzen
            view.setDeletionModeToggle(false);
            updateEditorButtons();
        }
    }

    /**
     * Reset der Simulation und Re-Initialisierung der Items.
     */
    @Override
    public void resetSimulation() {
        // 1) Undo/Redo-Stack clearen
        actions.clear();
        actions.add(new Action(null, "init"));
        undoRedoController.setActions(actions);
        undoRedoController.setPointer(actions.size());
        view.updateUndoRedoButtons(false, false);

        // 2) Simulation & Welt neu beginnen
        stopSimulation();
        initializeWorld();
        dragLayer.getChildren().clear();

        // 3) Inventar auf 0 zurücksetzen
        for (Item it : inventoryController.getCurrentAllowedItems()) {
            it.setAmount(0);
        }
        inventoryController.initializeAllowedItemsList(inventoryController.getCurrentAllowedItems());

        // 4) Delete-Toggle & Buttons
        view.setDeletionModeToggle(false);
        if (dragDropManager != null) dragDropManager.setDeletionMode(false);

        // 5) Neu rendern
        renderWorld();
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
    private void saveLevel(String levelName, String description) {
        System.out.println("[SandboxController] saveLevel: " + levelName + " – " + description);
        try {
            // 1) Level-Objekt komplett zusammenbauen
            Level levelToSave = createCurrentLevel(levelName);
            // 2) Beschreibung setzen
            levelToSave.setLevelDescription(description);
            // 3) Über Service speichern (nutzt saveLevel(Level))
            levelService.saveLevel(levelToSave);
            // 4) aktuelles Level updaten und Benutzer informieren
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
        level.setLevelDescription(""); // Standard, wird später vom saveLevel überschrieben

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
