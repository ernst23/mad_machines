package mm.controller;

import javafx.scene.canvas.Canvas;
import javafx.scene.input.DragEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Pane;
import mm.config.PhysicsConfig;
import mm.controller.InventoryController.OnAmountChangedListener;
import mm.model.Action;
import mm.model.Item;
import mm.model.ItemType;
import mm.model.Level;
import mm.service.CoordinateConverter;
import mm.service.LevelService;
import mm.service.PhysicsFactory;
import mm.view.InventoryView;
import mm.view.NavigationService;
import mm.view.SimulationView;
import mm.view.renderer.TransparentOverlay;
import org.jbox2d.common.Vec2;
import org.jbox2d.dynamics.Body;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Refaktorierte SandboxController-Klasse ohne direkte GUI-Abhängigkeiten.
 * Alle UI-Elemente werden über die SimulationView und InventoryView injiziert.
 */
@SuppressWarnings({
        "PMD.TooManyMethods",          // Framework-/UI-Controller: viele Callback-Hooks, bewusst zentral gehalten.
        "PMD.CyclomaticComplexity"     // Hohe Komplexität durch Event-Kaskaden; Aufsplitten würde API & Tests brechen.
})
public class SandboxController extends SimulationController implements OnAmountChangedListener {
    private NavigationService navigationService;
    LevelService levelService = new LevelService();

    // ─── NEU: Felder zum Speichern des Vor-Simulations-Zustands ────────────────────
    /**
     * Alle dynamischen (mutable) Items zum Simulationsstart merken
     */
    final List<Item> savedMutableItems = new ArrayList<>();
    /**
     * Bestände im Inventar zum Simulationsstart merken
     */
    final Map<ItemType, Integer> savedInventoryAmounts = new HashMap<>();


    // → Views, die von JavaFXSandboxView injiziert werden
    private SimulationView view;

    // → Controller fürs Inventar
    private InventoryController inventoryController;

    private Canvas simulationCanvas;
    private Pane dragLayer;

    // Das Sandbox-“Level” speichert gemutete Items
    Level currentLevel = new Level("sandbox");

    /**
     * Wird von der View aufgerufen, um die SimulationView zu setzen.
     */
    @Override
    public void setView(SimulationView view) {
        super.setView(view);
        this.view = view;
        this.simulationCanvas = view.getSimulationCanvas();
        this.dragLayer = view.getDragLayer();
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
        view.showSaveLevelDialog(this::saveLevel);
    }


    /**
     * Vom Test erwartete Methode.
     */
    public Level getCurrentLevel() {
        return currentLevel;
    }

    /**
     * Vom Test erwartet, um die Items-Liste ins View zu treiben.
     */
    public void initializeAllowedItemsList(List<Item> items) {
        inventoryController.initializeAllowedItemsList(items);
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
                undoRedoController.setCurrentLevel(currentLevel);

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
                            item.getAngle(),
                            item.getType(),
                            item.getId(),
                            true
                    );
                }

                // 5) Buttons und Modus zurücksetzen
                if (dragDropManager != null) {
                    dragDropManager.setDeletionMode(false);
                }

                //6 Json anpassen
                view.updateJsonEditor();
            } catch (Exception e) {
                e.printStackTrace();   // ① komplette Spur in die Konsole
                throw e;               // ② Programm knallt absichtlich ab
            }
        });
    }

    /**
     * Wird vom Set-Target-Button der View aufgerufen.
     */
    public void onSetTargetButtonClicked() {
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
     * Checks whether a redo operation can be performed.
     *
     * @return true if a redo operation is possible, false otherwise
     */
    @Override
    public boolean canRedo() {
        return undoRedoController.canRedo();
    }

    /**
     * Performs an undo operation by delegating to the undoRedoController.
     * This method reverses the last action performed, if undo is possible.
     */
    @Override
    public void undo() {
        undoRedoController.undo();
        view.updateJsonEditor();
    }

    /**
     * Redoes the last undone operation by delegating the call to the {@code undoRedoController}.
     * This method ensures that the next action in the redo stack is executed using the controller's logic.
     */
    @Override
    public void redo() {
        undoRedoController.redo();
        view.updateJsonEditor();
    }

    /**
     * Handles the action to be performed when the "Back" operation is triggered.
     * <p>
     * This method is invoked to navigate the user back to the main menu of the
     * application. It utilizes the {@code navigationService} to display the
     * central menu screen, facilitating a transition away from the current view.
     */
    @Override
    public void onBack() {
        navigationService.showMenu();
    }

    /**
     * Handles the placement of an item in the sandbox environment when a mouse event occurs.
     * The method checks whether the simulation is active, validates the mouse button used for the event,
     * retrieves the selected item type from the inventory, and places the item on the canvas at the
     * specified coordinates if all conditions are met.
     *
     * @param e the mouse event that triggered the item placement. Contains information such as
     *          the mouse button used and the x, y coordinates of the cursor.
     */
    @Override
    public void onPlace(MouseEvent e) {
        if (isitSimulating || e.getButton() != MouseButton.PRIMARY) return;
        ItemType sel = inventoryController.getSelectedItemType();
        if (sel == null) {
            System.out.println("[Sandbox] onPlace: kein Typ ausgewählt");
            return;
        }
        placeItem(sel, e.getX(), e.getY());
        view.updateJsonEditor();
    }

    /**
     * Places an item of a specified type at the given coordinates within the simulation environment.
     * This method performs various checks to ensure that the item can be placed without conflicts,
     * adds the item to the simulation, and updates the user interface and undo/redo mechanisms.
     *
     * @param type the type of the item to be placed, defined by the {@code ItemType} enum
     * @param x    the x-coordinate where the item should be placed in screen coordinates
     * @param y    the y-coordinate where the item should be placed in screen coordinates
     */
    public void placeItem(ItemType type, double x, double y) {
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


    /**
     * Handles the drop of an object within the simulation environment.
     * This method verifies whether the drop position is valid and updates
     * the simulation state accordingly. It ensures that the object is not
     * placed in an occupied space, moves the object to the target location,
     * adds the action to the undo/redo stack, and updates the simulation view.
     *
     * @param overlay the TransparentOverlay object representing the visual
     *                and interactive representation of the dragged item.
     * @param event   the DragEvent containing information about the drag-and-drop
     *                operation, including the coordinates of the drop action.
     */
    @Override
    public void handleObjectDrop(TransparentOverlay overlay, DragEvent event) {
        if (isitSimulating) return;

        Body body = overlay.getBody();
        ItemType type = PhysicsFactory.getItemType(body);

        // --- ID aus dem Body ziehen (ItemInfo empfohlen) ---
        String id;
        Object ud = body.getUserData();
        if (ud instanceof PhysicsFactory.ItemInfo) {
            id = ((PhysicsFactory.ItemInfo) ud).getId();
        } else {
            id = String.valueOf(ud);
        }

        // --- Zielkoordinaten (Weltmeter) berechnen ---
        float wx = (float) (event.getX() / PhysicsConfig.PIXELS_PER_METER);
        float wy = (float) ((simulationCanvas.getHeight() - event.getY()) / PhysicsConfig.PIXELS_PER_METER);

        // --- Platzprüfung: kein anderes Objekt (Zones ignorieren -> wie gehabt) ---
        if (simulationModel.isSpaceUsedByOtherObject(wx, wy, type, body)) {
            System.out.println("[Sandbox] Space occupied → Drop abgebrochen.");
            event.setDropCompleted(false);
            return;
        }

        // --- Vorher-Snapshot (Grad!) ---
        Vec2 oldPos = body.getPosition();
        double oldDeg = Math.toDegrees(body.getAngle());
        Item before = new Item(type, oldPos.x, oldPos.y, oldDeg, id);

        // --- Physik verschieben (Winkel unverändert) ---
        simulationModel.moveBody(body, wx, wy, body.getAngle());

        // --- Nachher-Snapshot ---
        double newDeg = Math.toDegrees(body.getAngle());
        Item after = new Item(type, wx, wy, newDeg, id);

        // --- Modell *in-place* updaten (ID-basiert!) ---
        currentLevel.getItems().stream()
                .filter(it -> id.equals(it.getId()))
                .findFirst()
                .ifPresent(it -> {
                    it.setX(wx);
                    it.setY(wy);
                    it.setAngle(newDeg);
                });

        // (Falls das Item wider Erwarten nicht im Modell war → hinzufügen, damit Undo funktioniert)
        if (currentLevel.getItems().stream().noneMatch(it -> id.equals(it.getId()))) {
            Item copy = new Item(type, wx, wy, newDeg, id);
            copy.setIsMutable(true);
            currentLevel.addItem(copy);
            System.out.println("[Sandbox] handleObjectDrop: Item war nicht im Modell → hinzugefügt.");
        }

        // --- Undo/Redo eintragen ---
        undoRedoController.addAction(new Action(after, before, "move"));

        // --- UI ---
        event.setDropCompleted(true);
        renderWorld();
        updateEditorButtons();
        view.updateJsonEditor();
    }


    /**
     * Handles the drop of an inventory item within the simulation environment.
     * This method processes a drag-and-drop operation, verifies the item type,
     * and places the item at the specified coordinates if the operation is valid.
     *
     * @param event the DragEvent that triggered the inventory drop. Contains
     *              details about the drag-and-drop operation, such as the
     *              dragged item's data and the drop location's coordinates.
     */
    @Override
    public void handleInventoryDrop(DragEvent event) {
        if (event == null || event.getDragboard() == null) return;
        if (isitSimulating || !event.getDragboard().hasString()) return;
        try {
            ItemType type = ItemType.valueOf(event.getDragboard().getString());
            placeItem(type, event.getX(), event.getY());
            event.setDropCompleted(true);
            view.updateJsonEditor();
        } catch (IllegalArgumentException ignored) {
            // ungültiger Typ im Dragboard
        }
    }

    /**
     * Handles the rotation of an object in the simulation when a mouse event occurs.
     * Updates the physics rotation, maintains undo/redo actions, and synchronizes
     * the rotation angle of the object with the current level in the sandbox context.
     *
     * @param e the MouseEvent that triggered the rotation operation. Includes information
     *          about the cursor's position and other event-related data.
     */
    @Override
    protected void onRotate(MouseEvent e) {
        Vec2 wp = CoordinateConverter.screenToPhysicsCoordinates(e.getX(), e.getY(), simulationCanvas.getHeight());
        Body b = findBodyAtPoint(wp);
        if (b == null || !PhysicsFactory.isMutable(b)) return;

        PhysicsFactory.ItemInfo info = (PhysicsFactory.ItemInfo) b.getUserData();
        String id = info.getId();
        Vec2 pos = b.getPosition();

        double oldDeg = Math.toDegrees(b.getAngle());
        double newDeg = normDeg(oldDeg + 22.5);

        simulationModel.moveBody(b, pos.x, pos.y, (float) Math.toRadians(newDeg));

        Item before = new Item(PhysicsFactory.getItemType(b), pos.x, pos.y, oldDeg, id);
        Item after = new Item(PhysicsFactory.getItemType(b), pos.x, pos.y, newDeg, id);
        undoRedoController.addAction(new Action(after, before, "move"));

        currentLevel.getItems().stream()
                .filter(it -> id.equals(it.getId()))
                .findFirst()
                .ifPresent(it -> it.setAngle(newDeg));

        updateEditorButtons();
        view.updateJsonEditor();
        renderWorld();
    }


    /**
     * Initializes the sandbox environment by performing the following steps:
     * <p>
     * 1. Sets up the simulation, including canvas, events, physics, and undo/redo mechanisms.
     * 2. Configures editor controls such as undo/redo functionality and the deletion toggle, ensuring the deletion mode is initially off.
     * 3. Creates the sandbox inventory by populating it with all available item types, setting their initial amounts to zero
     * and marking them as mutable.
     * <p>
     * This method ensures that the sandbox is properly initialized, allowing users to interact with the simulation and
     * editor features effectively.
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
        undoRedoController.setCurrentLevel(currentLevel);
    }

    /**
     * Updates the amount of a specific item type within the current level's allowed items.
     * This change is triggered by the view with the purpose of reflecting modifications
     * in the inventory or simulation settings.
     *
     * @param type      the type of the item to be updated, as defined by the {@code ItemType} enum
     * @param newAmount the new amount to be set for the specified item type
     */
    @Override
    public void onAmountChanged(ItemType type, int newAmount) {
        List<Item> allowed = currentLevel.getAllowedItems();
        // 1) Versuch, das Item zu finden
        Item existing = allowed.stream()
                .filter(i -> i.getType() == type)
                .findFirst()
                .orElse(null);

        if (existing != null) {
            // 2a) Update oder Entfernen
            if (newAmount > 0) {
                existing.setAmount(newAmount);
            } else {
                allowed.remove(existing);
            }
        } else if (newAmount > 0) {
            // 2b) Neu anlegen, wenn’s vorher nicht da war
            Item fresh = new Item(type, newAmount);
            fresh.setIsMutable(true);
            allowed.add(fresh);
        }
        // 3) JSON neu rendern
        view.updateJsonEditor();
    }

    /**
     * Toggles the simulation state between running and stopped. When the simulation starts,
     * this method saves the current state, including mutable items and inventory amounts.
     * When the simulation stops, the saved state is restored, ensuring that the simulation
     * environment and inventory are returned to their pre-simulation state.
     * <p>
     * The method performs the following actions:
     * 1. If the simulation is starting:
     * - Clears the saved state and saves all mutable items by converting them to `Item` objects.
     * - Saves the current inventory amounts for allowed items.
     * 2. Calls the base implementation to handle animation toggling and UI updates.
     * 3. If the simulation is stopping:
     * - Reinitializes the physics world and UI overlays.
     * - Restores the inventory with saved item amounts.
     * - Recreates all previously saved mutable items in their original positions and orientations.
     * - Resets UI modes and updates editor buttons.
     */
    @Override
    public void toggleSimulation() {
        // 1) Wenn wir gerade *starten*, Zustand sichern
        if (!isitSimulating) {
            savedMutableItems.clear();
            // a) Mutable-Bodies in Item-Objekte umwandeln
            for (Body b = simulationModel.getWorld().getBodyList(); b != null; b = b.getNext()) {
                if (b == null) break;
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
        if (!isitSimulating) {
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
                createPhysicsItem(
                        screenX, screenY,
                        item.getAngle(),
                        item.getType(),
                        item.getId(),
                        true
                );
            }

            // d) UI-Modi und Buttons zurücksetzen
            view.setDeletionModeToggle(false);
            updateEditorButtons();
            view.updateSimulationButtonText("Simulate");
        }
    }

    /**
     * Resets the simulation to its initial state.
     * <p>
     * This method performs the following actions:
     * - Clears the undo/redo stack and re-initializes it with an initial action.
     * - Stops any ongoing simulation and re-initializes the world state.
     * - Clears the drag layer to remove all currently rendered elements.
     * - Resets the inventory quantities of all allowed items to zero and re-initializes the inventory list.
     * - Disables deletion mode by updating the related toggle and drag-and-drop manager state.
     * - Renders the world to reflect the reset state.
     * <p>
     * This method ensures that the simulation returns to a clean and consistent starting condition.
     */
    @Override
    public void resetSimulation() {

        currentLevel.getItems().clear();
        currentLevel.getAllowedItems().clear();


        // 1) Undo/Redo-Stack clearen
        actions.clear();
        actions.add(new Action(null, "init"));
        undoRedoController.setActions(actions);
        undoRedoController.setPointer(actions.size());
        undoRedoController.setCurrentLevel(currentLevel);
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
        view.updateJsonEditor();
        view.updateSimulationButtonText("Simulate");
    }


    /**
     * Returns a list of all current "win zone" items within the simulation environment.
     * <p>
     * The method first checks the physics simulation world for any items of type WIN_ZONE
     * and collects them. If none are found, it falls back to the items defined in the
     * current level and collects "win zone" items from there.
     *
     * @return a list of {@code Item} objects representing the current "win zones" in the simulation.
     * The list is empty if no "win zones" are found.
     */
    // NOPMD - PMD.CyclomaticComplexity: kurze Doppellogik (Welt + Fallback Level) bewusst inline für Lesbarkeit
    List<Item> getCurrentWinZones() {
        List<Item> winZones = new ArrayList<>();
        // 1) Aus der laufenden Physik-Welt
        if (simulationModel != null && simulationModel.getWorld() != null) {
            org.jbox2d.dynamics.World world = simulationModel.getWorld();
            Body body = world.getBodyList();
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

    @Override
    public void onDelete(MouseEvent e) {
        if (isSimulating) return;
        if (simulationCanvas == null) return;

        // 1) Body finden (Screen -> Physics)
        Vec2 wp = CoordinateConverter.screenToPhysicsCoordinates(
                e.getX(), e.getY(), simulationCanvas.getHeight()
        );
        Body b = findBodyAtPoint(wp);
        if (b == null) {
            return;
        }

        // Nur mutable löschen? → Sandbox darf ALLES mutable machen; prüfe aber:
        if (!PhysicsFactory.isMutable(b)) {
            return;
        }

        // 2) Item-Daten sichern (für Undo)
        ItemType type = PhysicsFactory.getItemType(b);
        String id = ((PhysicsFactory.ItemInfo) b.getUserData()).getId();
        Vec2 pos = b.getPosition();
        double deg = Math.toDegrees(b.getAngle());

        Item deleted = new Item(type, pos.x, pos.y, deg, id);

        // 3) Undo/Redo-Action
        undoRedoController.addAction(new Action(deleted, "remove"));

        // 4) Aus currentLevel entfernen (nach ID)
        currentLevel.getItems().removeIf(it -> id.equals(it.getId()));

        // 5) Physikalisch entfernen + Overlay weg
        dragLayer.getChildren().removeIf(n ->
                n instanceof TransparentOverlay
                        && ((TransparentOverlay) n).getBody() == b);
        simulationModel.removeBody(b);

        // 6) UI aktualisieren
        renderWorld();
        updateEditorButtons();
        view.updateJsonEditor();
    }


    /**
     * Retrieves a list of potential target items from the current level.
     * This method filters items by excluding certain types, such as WIN_ZONE,
     * NO_PLACE_ZONE, PLANK, and LOG, and only includes items that satisfy
     * the selection criteria.
     *
     * @return a list of {@code Item} objects representing potential targets based on
     * the current level's configuration. If no valid targets exist, an empty list is returned.
     */
    List<Item> getPotentialTargets() {
        List<Item> targets = new ArrayList<>();

        // 2) Fallback auf currentLevel
        if (currentLevel != null && currentLevel.getItems() != null) {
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
     * Saves the current level with the given name and description.
     * This method creates a Level object based on the current state,
     * associates it with the provided description, and persists it using the level service.
     * If the level contains WIN_ZONE items, their target IDs will be logged.
     * Displays a success or error message to the user depending on whether the saving process succeeds or fails.
     *
     * @param levelName   the name of the level to be saved
     * @param description the description associated with the level
     */
    void saveLevel(String levelName, String description) {
        System.out.println("[SandboxController] saveLevel: " + levelName + " – " + description);
        try {
            // 1) Level-Objekt zusammenbauen (inkl. allowedItems durch createCurrentLevel)
            Level levelToSave = createCurrentLevel(levelName);
            // 2) Beschreibung übernehmen
            levelToSave.setLevelDescription(description);
            // 3) Überladenen Service-Call verwenden (speichert Items + allowedItems + description)
            for (Item i : levelToSave.getItems()) {
                if (i.getType() == ItemType.WIN_ZONE) {
                    System.out.println("[About to save] WIN_ZONE id="
                            + i.getId() + " has targetId=" + i.getTargetId());
                }
            }

            levelService.saveLevel(levelToSave);
            view.showSuccessMessage("Level erfolgreich gespeichert: " + levelName);
        } catch (Exception e) {
            view.showErrorMessage("Fehler beim Speichern des Levels: " + e.getMessage());
        }
    }

    /**
     * Creates a new level based on the current state of the sandbox environment.
     * The new level is initialized with the specified name, copies of all allowed
     * items with a positive amount, and all items present in the current level at their
     * respective positions and states.
     *
     * @param levelName the name to assign to the newly created level
     * @return a Level object representing the state of the sandbox, populated with
     * allowed items and current items
     */
    public Level createCurrentLevel(String levelName) {
        // 1) Neues Level mit dem gewünschten Namen erstellen
        Level level = new Level(levelName);
        level.setLevelDescription(""); // Standard, wird später vom saveLevel überschrieben

        // 2) Nur Inventar‐Items mit amount > 0 übernehmen
        List<Item> allowed = new ArrayList<>();
        for (Item i : currentLevel.getAllowedItems()) {
            if (i.getAmount() > 0) {
                Item copy = new Item(i.getType(), i.getAmount());
                copy.setIsMutable(true);
                allowed.add(copy);
            }
        }
        level.setAllowedItems(allowed);

        // 3) Items direkt aus currentLevel übernehmen
        List<Item> items = currentLevel.getItems().stream()
                .map(orig -> {
                    Item copy = new Item(
                            orig.getType(),
                            orig.getX(),
                            orig.getY(),
                            orig.getAngle(),
                            orig.getId()
                    );
                    copy.setIsMutable(orig.isMutable());
                    copy.setTargetId(orig.getTargetId());
                    return copy;
                })
                .collect(Collectors.toList());
        level.setItems(items);

        return level;
    }

    /**
     * Sets the target ID for a specific WIN_ZONE item within the current level.
     * <p>
     * The method iterates through all items in the current level to locate the WIN_ZONE
     * item that matches the given winZoneId. Upon finding the matching item, it updates
     * its target ID with the provided targetId.
     *
     * @param winZoneId the identifier of the WIN_ZONE item to be updated
     * @param targetId  the identifier of the target to be associated with the WIN_ZONE
     */
    private void setTarget(String winZoneId, String targetId) {
        System.out.println("[SandboxController] setTarget: winZoneId=" + winZoneId + ", targetId=" + targetId);
        // Ziel in currentLevel speichern
        if (currentLevel != null && currentLevel.getItems() != null) {
            for (Item item : currentLevel.getItems()) {
                if (item.getType() == ItemType.WIN_ZONE && winZoneId.equals(item.getId())) {
                    item.setTargetId(targetId);
                    view.updateJsonEditor();
                    System.out.println("[SandboxController] Target für WIN_ZONE " + winZoneId + " gesetzt auf " + targetId);
                    break;
                }
            }
        }
    }

    /**
     * Sets the simulation controller for this instance.
     *
     * @param simCtrl the SimulationController instance to be set
     */
    public void setSimulationController(SimulationController simCtrl) {
        this.simulationController = simCtrl;
    }

    /**
     * Alias für die Tests:
     */
    /**
     * @deprecated only here for legacy tests; calls placeItem(ItemType,..) not itself
     */
    @Deprecated
    public void placeItem(double x, double y) {
        // legacy shim: place currently selected type
        ItemType sel = inventoryController.getSelectedItemType();
        if (sel != null) {
            placeItem(sel, x, y);
        }
    }

    /**
     * Updates the allowed amount of a specific item type within the inventory system.
     *
     * @param type      the type of the item for which the allowed amount needs to be updated
     * @param newAmount the new allowed amount for the specified item type
     */
    @Override
    public void updateAllowedItemAmount(ItemType type, int newAmount) {
        inventoryController.updateAllowedItemAmount(type, newAmount, currentLevel.getAllowedItems());
    }


}
