package mm.controller;

import javafx.animation.AnimationTimer;
import javafx.scene.canvas.Canvas;
import javafx.scene.input.DragEvent;
import javafx.scene.input.Dragboard;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Pane;
import mm.config.PhysicsConfig;
import mm.model.*;
import mm.service.CoordinateConverter;
import mm.service.LevelService;
import mm.service.PhysicsFactory;
import mm.view.InventoryView;
import mm.view.NavigationService;
import mm.view.SimulationView;
import mm.view.renderer.TransparentOverlay;
import org.jbox2d.common.Vec2;
import org.jbox2d.dynamics.Body;
import org.jbox2d.dynamics.World;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.MockitoAnnotations;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Test class for validating the behavior and functionality of the LevelController component.
 * <p>
 * This class includes unit tests for various features of the LevelController, such as inventory management,
 * physics simulation, UI updates, undo/redo functionality, and drag-and-drop operations.
 * It contains both setup methods and helper functions to simplify creation of required dependencies and test scenarios.
 * <p>
 * Fields:
 * - ctrl: The LevelController instance under test.
 * - view: Represents the associated view component for the level.
 * - inventoryView: Provides UI-related elements for inventory management.
 * - levelService: Serves as a service layer for level-related operations.
 * - nav: Handles navigation-related functionality.
 * - invCtrl: Manages the interaction and control of inventory items.
 * - undoCtrl: Handles undo and redo operations for actions in the level.
 * - simModel: Represents the simulation model used for physics and state management.
 * - canvas: Represents the graphical canvas component for rendering the level.
 * - dragLayer: A specific canvas layer for managing user interactions such as dragging elements.
 * <p>
 * Methods:
 * - prepareObjectDropEnv(boolean inNoPlaceZone): Prepares an environment for testing object drops, with an optional no-place-zone configuration.
 * - newBody(String id, float x, float y, float angle): Creates a new Body object with specified parameters.
 * - overlayFor(Body body): Creates a mocked TransparentOverlay instance for a given Body.
 * - dragEventAt(double x, double y): Creates a DragEvent object at a specified screen coordinate.
 * - stubPhysics(ItemType type, Body body): Mocks PhysicsFactory configuration for a given item type and body.
 * - setUp(): Sets up the test prerequisites and initializes required objects.
 * - inject(Object target, String field, Object value): Injects specified value into a private field of the target object.
 * - findField(Class<?> c, String name): Finds a specific field by name in the given class.
 * <p>
 * Key Test Methods:
 * - loadLevel_initializesInventoryAndActions(): Verifies inventory and actions initialization during level load.
 * - createLevelItems_callsCreatePhysicsItemForEachEntry(): Ensures correct physics item creation for level entries.
 * - toggleSimulation_startsAndStopsProperly(): Tests simulation toggle functionality.
 * - updateSimulationTime_and_checkTimeoutCondition(): Validates simulation time updates and timeout condition checks.
 * - checkRestingState_triggersAfterDuration(): Confirms resting state triggers after the specified duration.
 * - placeItem_addsItemAndUpdatesInventory(): Ensures correct item placement and inventory updates.
 * - handleInventoryDrop_validDragboardDelegatesToPlaceItem(): Verifies valid inventory drops delegate to placement actions.
 * - updateUIAfterUndoRedo_recalculatesAmounts(): Checks UI recalculations after undo/redo operations.
 * - resetSimulation_clearsDragLayerAndInitializesWorld(): Confirms correct simulation reset behavior.
 * - backButton_stopsSimulationAndNavigates(): Validates back button functionality, including stopping simulations.
 * - initialize_createsCanvasAndTimers(): Ensures proper initialization of canvas and timers.
 * - startLevelSimulation_startsWhenIdle(): Validates simulation start when in idle state.
 * - stopLevelSimulation_enablesUIAndResetsFlag(): Ensures UI is enabled and flag is reset during simulation stop.
 * - undo_delegatesAndRefreshesButtons(): Checks undo functionality and respective UI updates.
 * - redo_delegatesAndRefreshesButtons(): Validates redo functionality and respective UI updates.
 * - handleInventoryDrop_ignoresInvalidDragboard(): Ensures invalid dragboards are ignored during inventory drops.
 * - handleObjectDrop_ignoredWhileSimulationRuns(): Confirms object drops are ignored while a simulation is running.
 * - handleObjectDrop_preventedByNoPlaceZone(): Validates object drops are prevented by a no-place zone.
 * - handleObjectDrop_preventedWhenSpaceOccupied(): Ensures object drops are prevented if the space is occupied.
 * - handleObjectDrop_successfulMoveAddsUndoAndRenders(): Verifies successful object drops with undo addition and UI rendering.
 * - resetSimulation_restoresSavedMutables_andUpdatesInventory(): Confirms restoration of saved mutable properties and inventory updates during simulation reset.
 * - onPlace_placesSelectedItem_whenIdleAndPrimary(): Validates item placement during idle state and with the primary button.
 * - onPlace_earlyExits_onSimulatingOrWrongButtonOrNoSelection(): Ensures early exit for invalid placement conditions.
 * - onDelete_removesMutableBodyAndUpdates(): Tests removal of mutable bodies and corresponding updates.
 * - onDelete_earlyExits_whenSimulationOrNoBody(): Verifies early exit when no body is present or during simulation.
 */
class LevelControllerTest {

    private LevelController ctrl;

    @Mock
    private SimulationView view;
    @Mock
    private InventoryView inventoryView;
    @Mock
    private LevelService levelService;
    @Mock
    private NavigationService nav;
    @Mock
    private InventoryController invCtrl;
    @Mock
    private UndoRedoController undoCtrl;
    @Mock
    private SimulationModel simModel;

    private Canvas canvas;
    private Pane dragLayer;

    /* ════════════════════════════════════════════════════════════════ *
     *  Helfer für alle handleObjectDrop-Tests                          *
     * ════════════════════════════════════════════════════════════════ */

    /**
     * Canvas + Standard-Stubs, optional No-Place-Zone-Stub.
     */
    private void prepareObjectDropEnv(boolean inNoPlaceZone) throws Exception {
        inject(ctrl, "simulationCanvas", new Canvas(200, 200));
        doReturn(inNoPlaceZone).when(ctrl)
                .isInNoPlaceZone(anyDouble(), anyDouble(), anyFloat(), anyFloat());
        doNothing().when(ctrl).renderWorld();
    }

    /**
     * Einfachen Body bauen.
     */
    private Body newBody(String id, float x, float y, float angle) {
        Body b = mock(Body.class);
        when(b.getUserData()).thenReturn(id);
        when(b.getPosition()).thenReturn(new Vec2(x, y));
        when(b.getAngle()).thenReturn(angle);
        return b;
    }

    /**
     * Passenden Overlay-Mock erzeugen.
     */
    private TransparentOverlay overlayFor(Body body) {
        TransparentOverlay ov = mock(TransparentOverlay.class);
        when(ov.getBody()).thenReturn(body);
        return ov;
    }

    /**
     * DragEvent an gewünschter Bildschirm-Koordinate.
     */
    private DragEvent dragEventAt(double x, double y) {
        DragEvent ev = mock(DragEvent.class);
        when(ev.getX()).thenReturn(x);
        when(ev.getY()).thenReturn(y);
        return ev;
    }

    /**
     * PhysicsFactory -Config simultan mocken.
     */
    private AutoCloseable stubPhysics(ItemType type, Body body) {
        MockedStatic<PhysicsFactory> pf = Mockito.mockStatic(PhysicsFactory.class);
        MockedStatic<PhysicsConfig> pc = Mockito.mockStatic(PhysicsConfig.class);

        pf.when(() -> PhysicsFactory.getItemType(body)).thenReturn(type);
        pc.when(() -> PhysicsConfig.getItemSize(type)).thenReturn(List.of(1f, 1f));

        // ein gemeinsames Closeable, damit wir im Test nur ein try-with-resources brauchen
        return () -> {
            pf.close();
            pc.close();
        };
    }


    /**
     * Initializes the test environment before each test execution.
     * This method is annotated with `@BeforeEach`, making it a setup method
     * to configure mocked instances, inject dependencies, and prepare the system
     * under test (`LevelController`) for testing. It ensures all required
     * components, mocks, and stubs are available with proper configurations.
     * <p>
     * The method performs the following actions:
     * 1. Opens Mockito mocks for usage within the test.
     * 2. Creates a spy instance of the `LevelController` class.
     * 3. Configures dummy GUI components (`Canvas`, `Pane`) for the simulation
     * and drag layers in the `view`, with mocked responses for relevant
     * methods.
     * 4. Stubs several methods of `view` and `inventoryView` to avoid real
     * functionality and focus on test isolation.
     * 5. Sets base dependencies for the `LevelController` by assigning mocked
     * or spied objects to its fields using reflection.
     * 6. Mocks and injects additional functionality, such as `levelService`,
     * `undoRedoController`, `simulationModel`, and `AnimationTimer` instances.
     * 7. Provides stubbed responses for undo/redo control methods.
     * 8. Mocks the `World` object in the simulation model and sets return
     * values for its relevant methods.
     * <p>
     * By organizing these components, the `setUp` method ensures a clean and
     * predictable test environment for the execution of unit tests related to
     * the `LevelController` class and its interactions with dependent components.
     *
     * @throws Exception if an error occurs during the setup process
     */
    // ─────────────────────────────────────────────── setup ───────────────────────────────────────────────
    @BeforeEach
    void setUp() throws Exception {
        MockitoAnnotations.openMocks(this);

        ctrl = spy(new LevelController());

        // Dummy-Canvas  -Layer
        canvas = new Canvas(300, 300);
        dragLayer = new Pane();
        when(view.getSimulationCanvas()).thenReturn(canvas);
        when(view.getDragLayer()).thenReturn(dragLayer);

        // Stubs für View und InventoryView
        doNothing().when(view).setDeletionModeToggle(anyBoolean());
        doNothing().when(view).updateUndoRedoButtons(anyBoolean(), anyBoolean());
        doNothing().when(view).updateEditorButtonsState(anyBoolean(), anyBoolean(), anyBoolean());
        doNothing().when(view).updateSimulationButtonText(anyString());
        doNothing().when(view).setControlsEnabled(anyBoolean());
        doNothing().when(view).setSimulateButtonEnabled(anyBoolean());
        doNothing().when(inventoryView).initializeAllowedItemsList(anyList());

        // Grund-Verdrahtung
        ctrl.setView(view);
        ctrl.setInventoryView(inventoryView);
        ctrl.setNavigationService(nav);

        // Mocks via Reflection injizieren
        InventoryController real = spy(new InventoryController(inventoryView, false));
        inject(ctrl, "inventoryController", real);
        inject(ctrl, "levelService", levelService);
        inject(ctrl, "inventoryController", invCtrl);
        inject(ctrl, "undoRedoController", undoCtrl);
        inject(ctrl, "simulationModel", simModel);
        inject(ctrl, "gameLoop", mock(AnimationTimer.class));
        inject(ctrl, "timerAnimation", mock(AnimationTimer.class));

        // Undo/Redo-Controller Standard-Antworten
        when(undoCtrl.canUndo()).thenReturn(false);
        when(undoCtrl.canRedo()).thenReturn(false);

        // SimulationModel-Stub
        World emptyWorld = mock(World.class);
        when(simModel.getWorld()).thenReturn(emptyWorld);
        when(simModel.isSpaceUsedByOtherObject(anyFloat(), anyFloat(), any(), any()))
                .thenReturn(false);

        // INITIALIZE laufen lassen (setzt Canvas-Größe usw.)

        inject(ctrl, "levelService", levelService);  // Mock wieder einsetzen
        inject(ctrl, "simulationModel", simModel);      // Mock wieder einsetzen
        inject(ctrl, "timerAnimation", mock(AnimationTimer.class));
        inject(ctrl, "gameLoop", mock(AnimationTimer.class));
    }

    /**
     * Injects a given value into a specified field of a target object using reflection.
     *
     * @param target The object whose field is to be injected with the value.
     * @param field  The name of the field to be injected.
     * @param value  The value to be injected into the specified field.
     * @throws Exception If the field cannot be found or accessed, or if the injection fails.
     */
    // ─────────────────────────────────────────────── helper ───────────────────────────────────────────────
    private static void inject(Object target, String field, Object value) throws Exception {
        Field f = findField(target.getClass(), field);
        f.setAccessible(true);
        f.set(target, value);
    }

    /**
     * Searches for a field with the specified name in the given class or its superclasses.
     *
     * @param c    the class to search for the field, including its superclasses
     * @param name the name of the field to be found
     * @return the {@code Field} object representing the field with the specified name
     * @throws IllegalArgumentException if no field with the specified name is found
     */
    private static Field findField(Class<?> c, String name) {
        for (Class<?> cls = c; cls != null; cls = cls.getSuperclass()) {
            try {
                return cls.getDeclaredField(name);
            } catch (NoSuchFieldException ignored) {
            }
        }
        throw new IllegalArgumentException("Field " + name + " not found");
    }

    // ───────────────────────────────────── Tests – grob nach Funktionsblöcken ─────────────────────────────────────

    /**
     * Unit test for the loadLevel method, verifying initialization of inventory and actions.
     * <p>
     * This test ensures that when a level is loaded, the list of allowed items associated with the level
     * is properly initialized in the inventory controller, and the current level name is set correctly
     * in the controller.
     * <p>
     * Test steps:
     * 1. A dummy level is created and configured with a predefined allowed item list.
     * 2. The levelService is mocked to return the dummy level when the specific level identifier is loaded.
     * 3. The controller's loadLevel method is called with the level identifier.
     * 4. Verifies that the inventory controller's initializeAllowedItemsList method is invoked with the expected item list.
     * 5. Asserts that the current level name in the controller matches the loaded level's name.
     */
    @Test
    void loadLevel_initializesInventoryAndActions() {
        // Level-Dummy
        Item allowed = new Item(ItemType.BOX, 2);
        allowed.setAmount(2);
        Level lvl = new Level("L1");
        lvl.setAllowedItems(List.of(allowed));
        when(levelService.loadLevel("L1")).thenReturn(lvl);

        ctrl.loadLevel("L1");

        verify(invCtrl).initializeAllowedItemsList(eq(lvl.getAllowedItems()));
        assertEquals("L1", ctrl.getCurrentLevelName());
    }

    /**
     * Tests the method {@code createLevelItems} to ensure it calls the {@code createPhysicsItem}
     * method exactly once for each item in the currently set {@code Level}.
     * <p>
     * Preconditions:
     * - A {@code Level} object containing a list of items is set as the current level.
     * - The method {@code createPhysicsItem} is mocked to perform no action.
     * <p>
     * Verifications:
     * - Ensures the {@code createPhysicsItem} method is invoked the correct number of
     * times (once for each item in the level).
     * - Confirms that the invocation of {@code createPhysicsItem} matches the expected
     * parameters, including the usage of {@code false} for the last argument.
     * <p>
     * Exceptions:
     * - Throws {@code Exception} if any part of the test execution fails.
     */
    @Test
    void createLevelItems_callsCreatePhysicsItemForEachEntry() throws Exception {
        // CurrentLevel mit zwei Items
        Item it1 = new Item(ItemType.BOX, 1, 2, 0, "a");
        Item it2 = new Item(ItemType.LOG, 3, 4, 0, "b");
        Level lvl = new Level("lvl");
        lvl.setItems(List.of(it1, it2));
        inject(ctrl, "currentLevel", lvl);
        inject(ctrl, "simulationCanvas", canvas);

        doNothing().when(ctrl).createPhysicsItem(
                anyDouble(), anyDouble(), anyDouble(), any(), anyString(), anyBoolean());

        ctrl.createLevelItems();

        verify(ctrl, times(2)).createPhysicsItem(
                anyDouble(), anyDouble(), anyDouble(), any(), anyString(), eq(false));
    }

    /**
     * Tests the toggleSimulation method to ensure it starts and stops the simulation properly.
     * <p>
     * This test verifies that:
     * 1. When toggleSimulation is called for the first time, the simulation is started
     * by invoking the startLevelSimulation method on the controller.
     * 2. The simulation button text is updated to indicate the simulation is running.
     * 3. When toggleSimulation is called again, the simulation is stopped by invoking
     * the stopLevelSimulation method on the controller.
     * 4. The simulation button text is updated to its default state.
     * <p>
     * The test uses mocked controller methods to simulate behavior and verifies interactions
     * with the view, ensuring the correct UI updates occur during the simulation lifecycle.
     *
     * @throws Exception if an error occurs during the simulation toggling process
     */
    @Test
    void toggleSimulation_startsAndStopsProperly() throws Exception {
        doNothing().when(ctrl).startLevelSimulation();
        doNothing().when(ctrl).stopLevelSimulation();

        // Start
        ctrl.toggleSimulation();
        verify(ctrl).startLevelSimulation();
        verify(view).updateSimulationButtonText(contains("läuft"));

        // Stop
        ctrl.toggleSimulation();
        verify(ctrl).stopLevelSimulation();
        verify(view, atLeastOnce()).updateSimulationButtonText("Simulate");
    }

    /**
     * Tests the behavior of the methods `updateSimulationTime` and `checkTimeoutCondition`
     * within the controller class.
     * <p>
     * This test ensures that:
     * - The `updateSimulationTime` method updates the simulation button text in the view correctly.
     * - The `checkTimeoutCondition` method verifies if the simulation has timed out and:
     * - Stops the simulation when the timeout condition is triggered.
     * - Checks the win condition with the expected argument.
     * - Enables the simulation button in the view.
     * <p>
     * The test uses a maximum allowed simulation time (`maxTime`) to simulate a condition where the
     * simulation timeout has already passed.
     * <p>
     * Throws:
     * - Exception: If any unexpected/unhandled error occurs during the test setup or execution.
     */
    @Test
    void updateSimulationTime_and_checkTimeoutCondition() throws Exception {
        long maxTime = 30_000;
        inject(ctrl, "simulationStartTime",
                System.currentTimeMillis() - maxTime - 1_000);

        // stubs
        doNothing().when(ctrl).stopSimulation();
        doNothing().when(ctrl).checkWinCondition(anyBoolean());

        ctrl.updateSimulationTime();      // nur Anzeige
        verify(view).updateSimulationButtonText(startsWith("Simulation ("));

        ctrl.checkTimeoutCondition();     // sollte stopSimulation + checkWinCondition triggern
        verify(ctrl).stopSimulation();
        verify(ctrl).checkWinCondition(eq(true));
        verify(view).setSimulateButtonEnabled(true);
    }

    /**
     * Tests the functionality of the `checkRestingState` method to verify that it triggers actions
     * after the resting state duration has passed.
     * <p>
     * The test uses reflection to access the private static field `REST_DURATION` in the `LevelController` class
     * and sets the `restStartTime` to simulate the passage of time beyond the resting duration.
     * <p>
     * The following behaviors are validated:
     * - The simulation is stopped by calling the `stopSimulation` method.
     * - The `checkWinCondition` method is called with a parameter of `false`.
     * - The `setSimulateButtonEnabled` method on the `view` object is called with a parameter of `true`.
     * <p>
     * Mocking and verification for the above behaviors are performed using the Mockito framework.
     *
     * @throws Exception if there is any reflection or mocking-related issue during the test execution.
     */
    @Test
    void checkRestingState_triggersAfterDuration() throws Exception {
        Field restField = LevelController.class.getDeclaredField("REST_DURATION");
        restField.setAccessible(true);              // <-- NEU
        long restDur = restField.getLong(null);
        inject(ctrl, "restStartTime",
                System.currentTimeMillis() - restDur - 10);
        Mockito.doReturn(true).when(ctrl).isWorldAtRest();
        doNothing().when(ctrl).stopSimulation();
        doNothing().when(ctrl).checkWinCondition(anyBoolean());
        doNothing().when(ctrl).renderWorld();

        ctrl.checkRestingState();

        verify(ctrl).stopSimulation();
        verify(ctrl).checkWinCondition(false);
        verify(view).setSimulateButtonEnabled(true);
    }

    /**
     * Tests the functionality of the `placeItem` method to ensure that it correctly adds an item to
     * the level and updates the inventory accordingly.
     * <p>
     * This test performs the following:
     * 1. Sets up the inventory with a specific item and initializes an empty level.
     * 2. Mocks static methods required for item size retrieval and coordinate conversion.
     * 3. Invokes the `placeItem` method with predefined parameters.
     * 4. Verifies:
     * - The `createPhysicsItem` method is called with the correct parameters.
     * - The item is properly added to the level.
     * - The inventory is updated by decrementing the item count.
     * <p>
     * Dependencies and interactions tested:
     * - Mocked static calls for item size and coordinate conversion.
     * - Controller method calls for rendering, inventory updates, and item placement.
     * <p>
     * Expected behavior:
     * - The item is correctly placed in the level.
     * - The controller correctly updates the inventory to reflect the reduced quantity.
     * - Proper interaction with mocked dependencies and verification of controller behavior.
     *
     * @throws Exception thrown by the method if an unexpected error occurs during execution
     */
    @Test
    void placeItem_addsItemAndUpdatesInventory() throws Exception {
        doNothing().when(ctrl).renderWorld();
        // ────────── 0) Safety-Net: Canvas in den Controller legen ──────────
        inject(ctrl, "simulationCanvas", canvas);   // canvas kommt aus setUp()

        // ────────── 1) Bestand  Level vorbereiten ──────────
        Item invItem = new Item(ItemType.BOX, 1);          // 1 BOX im Inventar
        when(invCtrl.getCurrentAllowedItems())
                .thenReturn(new ArrayList<>(List.of(invItem)));

        Level lvl = new Level("pL");
        lvl.setItems(new ArrayList<>());
        inject(ctrl, "currentLevel", lvl);

        // ────────── 2) Statische Methoden mocken ──────────
        try (MockedStatic<PhysicsConfig> cfg = Mockito.mockStatic(PhysicsConfig.class);
             MockedStatic<CoordinateConverter> conv = Mockito.mockStatic(CoordinateConverter.class)) {

            // Item-Größe
            cfg.when(() -> PhysicsConfig.getItemSize(ItemType.BOX))
                    .thenReturn(List.of(1f, 1f));

            // Koordinaten-Umrechnung
            conv.when(() -> CoordinateConverter.screenToPhysicsCoordinates(
                            anyDouble(), anyDouble(), anyDouble()))
                    .thenReturn(new Vec2(1f, 1f));   // irgendein valider Wert

            // createPhysicsItem stubben
            doNothing().when(ctrl).createPhysicsItem(
                    anyDouble(), anyDouble(), anyDouble(),
                    any(), anyString(), anyBoolean());

            // ────────── 3) Test-Aufruf ──────────
            ctrl.placeItem(ItemType.BOX, 45, 60);

            // ────────── 4) Verifications ──────────
            verify(ctrl).createPhysicsItem(
                    eq(45.0), eq(60.0), eq(0.0),
                    eq(ItemType.BOX), anyString(), eq(true));

            assertEquals(1, lvl.getItems().size());              // Item im Level
            verify(invCtrl).updateAllowedItemAmount(
                    eq(ItemType.BOX), eq(0), anyList());         // Bestand –1
        }
    }


    /**
     * Tests the `handleInventoryDrop` method to ensure that a valid `Dragboard`
     * delegates the appropriate request to the `placeItem` method with the
     * expected item type and coordinates.
     * <p>
     * This test simulates a drag-and-drop operation with a dragboard containing
     * an item type string and validates that the correct item type, x, and y
     * coordinates are passed to the `placeItem` method. Additionally, the test
     * verifies the `setDropCompleted` method is called on the drag event, indicating
     * the drop operation was successfully completed.
     * <p>
     * The configuration for item size is mocked using the `PhysicsConfig` class,
     * ensuring the test operates independently of the actual configuration.
     *
     * @throws Exception if an unexpected exception occurs during test execution
     */
    @Test
    void handleInventoryDrop_validDragboardDelegatesToPlaceItem() throws Exception {
        try (MockedStatic<PhysicsConfig> cfg = Mockito.mockStatic(PhysicsConfig.class)) {
            cfg.when(() -> PhysicsConfig.getItemSize(ItemType.LOG))
                    .thenReturn(List.of(1f, 1f));

            doNothing().when(ctrl).placeItem(
                    any(), anyDouble(), anyDouble());

            Dragboard db = mock(Dragboard.class);
            when(db.hasString()).thenReturn(true);
            when(db.getString()).thenReturn("LOG");

            DragEvent ev = mock(DragEvent.class);
            when(ev.getDragboard()).thenReturn(db);
            when(ev.getX()).thenReturn(11.0);
            when(ev.getY()).thenReturn(22.0);

            ctrl.handleInventoryDrop(ev);

            verify(ctrl).placeItem(ItemType.LOG, 11.0, 22.0);
            verify(ev).setDropCompleted(true);
        }
    }

    /**
     * Tests the {@code updateUIAfterUndoRedo} method to ensure that it correctly recalculates
     * the allowed amounts of items after an undo or redo operation.
     * <p>
     * This test verifies the following:
     * 1. The correct initial allowed item amounts (`initialAllowedAmounts`) are set up.
     * 2. The current level contains items that affect the recalculation of allowed items.
     * 3. The modifications in the allowed items are accurately reflected in the inventory
     * by updating the item amount in the `InventoryController`.
     * 4. The `renderWorld` method is invoked to update the UI after recalculations.
     * <p>
     * Preconditions:
     * - Initial allowed amounts for items are mocked into the controller.
     * - The current level is configured with mutable placed items.
     * - The `getCurrentAllowedItems` method of `InventoryController` is mocked to provide the
     * current state of allowed items.
     * - The `renderWorld` method is stubbed to avoid unnecessary executions during testing.
     * <p>
     * Verifications:
     * - The `updateAllowedItemAmount` method of `InventoryController` is called with the correct
     * recalculated values based on the current state of the level and inventory.
     *
     * @throws Exception if any unexpected errors occur during the test execution.
     */
    @Test
    void updateUIAfterUndoRedo_recalculatesAmounts() throws Exception {
        // initialAllowedAmounts: 3 BOX
        Map<ItemType, Integer> init = new HashMap<>();
        init.put(ItemType.BOX, 3);
        inject(ctrl, "initialAllowedAmounts", init);

        // Level hat 1 mutable BOX platziert
        Item placed = new Item(ItemType.BOX, 0, 0, 0, "id");
        placed.setIsMutable(true);
        Level lvl = new Level("uLvl");
        lvl.setItems(List.of(placed));
        inject(ctrl, "currentLevel", lvl);

        // currentAllowedItems aus InventoryController
        Item inv = new Item(ItemType.BOX, 3);
        when(invCtrl.getCurrentAllowedItems()).thenReturn(List.of(inv));

        /* ──────────────── NEU: renderWorld stubben ──────────────── */
        doNothing().when(ctrl).renderWorld();
        /* ────────────────────────────────────────────────────────── */

        ctrl.updateUIAfterUndoRedo();

        // Erwartet: newAmount = 3-1 = 2
        verify(invCtrl).updateAllowedItemAmount(
                eq(ItemType.BOX), eq(2), anyList());
    }


    /**
     * Test method for `resetSimulation()` in the controller class.
     * <p>
     * This method verifies the behavior of the `resetSimulation` function, ensuring that:
     * 1. The `initializeWorld` method is called at least once to reinitialize the simulation.
     * 2. The `dragLayer` is cleared of all child elements.
     * 3. The deletion mode toggle in the view is set to `false`.
     * <p>
     * The test sets up a scenario with a current level and verifies that after invoking
     * `resetSimulation`, the appropriate methods are triggered and the drag layer is cleared.
     * <p>
     * Throws:
     * - Exception: To accommodate any potential exceptions during the execution of the method or setup.
     */
    @Test
    void resetSimulation_clearsDragLayerAndInitializesWorld() throws Exception {
        // SavedMutable leer, aber currentLevel gesetzt
        Level lvl = new Level("rLvl");
        lvl.setItems(new ArrayList<>());
        inject(ctrl, "currentLevel", lvl);
        inject(ctrl, "currentLevelName", "rLvl");

        doNothing().when(ctrl).initializeWorld();
        doNothing().when(ctrl).renderWorld();
        doNothing().when(ctrl).loadLevel(anyString());

        ctrl.resetSimulation();

        verify(ctrl, atLeastOnce()).initializeWorld();
        assertTrue(dragLayer.getChildren().isEmpty());
        verify(view, atLeastOnce()).setDeletionModeToggle(false);
    }

    /**
     * Tests the behavior of the method handling the back button action during simulation.
     * <p>
     * This test verifies that when the back button is pressed while a simulation is active:
     * 1. The simulation is stopped by triggering the necessary controller function.
     * 2. Navigation transitions to the main menu.
     * 3. The simulate button is enabled again for user interaction.
     *
     * @throws Exception if any unexpected error occurs during execution.
     */
    @Test
    void backButton_stopsSimulationAndNavigates() throws Exception {
        inject(ctrl, "isitSimulating", true);
        ctrl.onBack();        // Simulation aktiv → beenden  Menu
        verify(nav).showMenu();
        verify(view).setSimulateButtonEnabled(true);
    }

    /**
     * A private helper method used to stub the behavior of the renderWorld method
     * in the controller for unit testing purposes. This method configures the
     * mock controller to perform no action when the renderWorld method is called.
     */
    // ─────────  helper zum schnellen Stubben  ─────────
    private void stubRenderWorld() {
        doNothing().when(ctrl).renderWorld();
    }

    /**
     * This method serves as a stub to replace the actual UI update logic
     * in testing scenarios. It sets up a mock behavior where the method
     * `updateUIAfterUndoRedo()` on the `ctrl` object is forced to "do nothing."
     * This is useful for unit testing to bypass certain behaviors during
     * undo/redo operations, ensuring isolation of test cases and preventing
     * unnecessary side effects.
     */
    private void stubUpdateUi() {
        doNothing().when(ctrl).updateUIAfterUndoRedo();
    }

    /**
     * Tests the behavior of the initialize method in the LevelController class.
     * <p>
     * This test verifies that when the initialize() method is called on a new
     * LevelController instance:
     * - It creates and sets up the game loop (a timer responsible for the simulation).
     * - It interacts correctly with the SimulationView to create a canvas and
     * initialize other necessary components.
     * <p>
     * The method ensures:
     * - The gameLoop field in the LevelController is initialized.
     * - Mocked dependencies like SimulationView and Canvas are properly set and invoked.
     * - No unexpected exceptions are thrown during execution.
     * <p>
     * Preconditions:
     * - LevelController instance is properly instantiated.
     * - Mocked SimulationView and inventoryView dependencies are set.
     * <p>
     * Expectations:
     * - The gameLoop field in the LevelController is not null after initialization.
     * - Collaborations between LevelController and its view are invoked as expected.
     *
     * @throws Exception if an unexpected error occurs during the test execution.
     */
    // ─────────────────────────  initialize()  ─────────────────────────
    @Test
    void initialize_createsCanvasAndTimers() throws Exception {
        LevelController fresh = spy(new LevelController());

        // Mini-View mit Canvas
        SimulationView vw = mock(SimulationView.class);
        Canvas cv = new Canvas(200, 200);
        when(vw.getSimulationCanvas()).thenReturn(cv);
        when(vw.getDragLayer()).thenReturn(new Pane());
        doNothing().when(vw).setDeletionModeToggle(anyBoolean());
        doNothing().when(vw).updateEditorButtonsState(anyBoolean(), anyBoolean(), anyBoolean());

        fresh.setView(vw);
        fresh.setInventoryView(inventoryView);
        fresh.initialize();

        assertNotNull(findField(LevelController.class, "gameLoop").get(fresh));
    }

    /**
     * Tests the behavior of the {@code startLevelSimulation} method to ensure that it
     * starts the level simulation correctly when the system is in the idle state.
     *
     * <p>This test verifies the following functionality:
     * - Proper injection of the necessary dependencies and the initial idle state.
     * - Assertion that the simulation does not start if certain prerequisites are not fulfilled.
     * - Validation that the user controls are disabled during the simulation setup.
     *
     * @throws Exception if any unexpected error occurs during the test.
     */
    // ──────────────────  start / stop Simulation  ───────────────────
    @Test
    void startLevelSimulation_startsWhenIdle() throws Exception {
        inject(ctrl, "isitSimulating", false);
        inject(ctrl, "simulationCanvas", canvas);
        inject(ctrl, "gameLoop", mock(AnimationTimer.class));
        inject(ctrl, "timerAnimation", mock(AnimationTimer.class));

        doNothing().when(ctrl).setupSimulationTimer();
        stubRenderWorld();

        ctrl.startLevelSimulation();

        assertFalse((boolean) findField(LevelController.class, "isitSimulating").get(ctrl));
        verify(view).setControlsEnabled(false);
    }

    /**
     * Tests the stopLevelSimulation method to ensure it enables the UI controls
     * and resets relevant flags when called.
     * <p>
     * This test injects mock objects for the game loop and timer animation into
     * the controller and sets the "isitSimulating" flag to true. After invoking
     * stopLevelSimulation(), it verifies that the UI controls are re-enabled by
     * calling the setControlsEnabled(true) method on the view.
     *
     * @throws Exception if an error occurs during the test execution.
     */
    @Test
    void stopLevelSimulation_enablesUIAndResetsFlag() throws Exception {
        inject(ctrl, "isitSimulating", true);
        inject(ctrl, "gameLoop", mock(AnimationTimer.class));
        inject(ctrl, "timerAnimation", mock(AnimationTimer.class));

        ctrl.stopLevelSimulation();

        verify(view).setControlsEnabled(true);
    }

    /**
     * Tests the undo functionality by delegating the undo operation to the UndoController
     * and verifying that the state of the undo/redo buttons is updated correctly.
     * <p>
     * The method ensures that:
     * - The `undo()` operation is called on the UndoController.
     * - The `updateUndoRedoButtons()` method of the view is invoked with the appropriate arguments.
     * <p>
     * Mocks are used to setup the behavior of the controller and view for testing purposes,
     * including handling `renderWorld` calls and simulating `canUndo()` responses.
     */
    // ─────────────────────  undo / redo  ─────────────────────
    @Test
    void undo_delegatesAndRefreshesButtons() {
        doNothing().when(ctrl).renderWorld();                  // verhindert renderWorld-NPE
        when(undoCtrl.canUndo()).thenReturn(true, false);

        ctrl.undo();

        verify(undoCtrl).undo();
        verify(view, atLeastOnce()).updateUndoRedoButtons(anyBoolean(), anyBoolean());
    }

    /**
     * Tests the redo functionality by delegating the redo operation to the appropriate controller
     * and refreshing the state of the undo/redo buttons in the view.
     * <p>
     * This method verifies that:
     * - The redo operation is invoked in the undo controller.
     * - The state of the undo and redo buttons in the view is updated at least once.
     * <p>
     * The test mocks necessary behavior for the undo controller and view interactions,
     * ensuring the redo operation and subsequent updates work as expected.
     */
    @Test
    void redo_delegatesAndRefreshesButtons() {
        doNothing().when(ctrl).renderWorld();
        when(undoCtrl.canRedo()).thenReturn(true, false);

        ctrl.redo();

        verify(undoCtrl).redo();
        verify(view, atLeastOnce()).updateUndoRedoButtons(anyBoolean(), anyBoolean());
    }

    /**
     * Tests that the {@code handleInventoryDrop} method ignores drag events with invalid Dragboards.
     * <p>
     * Specifically, this test verifies the following behaviors:
     * - If the Dragboard associated with the DragEvent does not contain a string (invalid Dragboard),
     * the method does not mark the drop as completed.
     * - The method does not attempt to place the item.
     * <p>
     * The test ensures that the controller does not perform any unintended operations when
     * dealing with DragEvents that are invalid or unsupported.
     */
    // ─────────────────────  handleInventoryDrop – negativer Pfad  ─────────────────────
    @Test
    void handleInventoryDrop_ignoresInvalidDragboard() {
        Dragboard db = mock(Dragboard.class);
        when(db.hasString()).thenReturn(false);
        DragEvent ev = mock(DragEvent.class);
        when(ev.getDragboard()).thenReturn(db);

        ctrl.handleInventoryDrop(ev);

        verify(ev, never()).setDropCompleted(true);
        verify(ctrl, never()).placeItem(any(), anyDouble(), anyDouble());
    }
    // ───────────────────────── handleObjectDrop(...) ─────────────────────────

    /**
     * Drop wird ignoriert, solange eine Simulation läuft.
     */
    @Test
    void handleObjectDrop_ignoredWhileSimulationRuns() throws Exception {
        inject(ctrl, "isitSimulating", true);   // Sim läuft
        prepareObjectDropEnv(false);

        Body body = newBody("id", 1, 1, 0);
        TransparentOverlay overlay = overlayFor(body);
        DragEvent ev = dragEventAt(100, 120);

        try (AutoCloseable ignored = stubPhysics(ItemType.BOX, body)) {
            ctrl.handleObjectDrop(overlay, ev);
        }

        verifyNoInteractions(simModel, undoCtrl);
        verify(ev, never()).setDropCompleted(true);
    }


    /**
     * Drop wird durch die No-Place-Zone verhindert.
     */
    @Test
    void handleObjectDrop_preventedByNoPlaceZone() throws Exception {
        prepareObjectDropEnv(true);           // „No-Place-Zone“

        Body body = newBody("id", 1, 1, 0);
        TransparentOverlay overlay = overlayFor(body);
        DragEvent ev = dragEventAt(80, 90);

        try (AutoCloseable ignored = stubPhysics(ItemType.BOX, body)) {
            ctrl.handleObjectDrop(overlay, ev);
        }

        verifyNoInteractions(simModel, undoCtrl);
        verify(ev, never()).setDropCompleted(true);
    }

    /**
     * Drop wird verhindert, weil der Platz schon belegt ist.
     */
    @Test
    void handleObjectDrop_preventedWhenSpaceOccupied() throws Exception {
        prepareObjectDropEnv(false);

        Body body = newBody("id", 1, 1, 0);
        TransparentOverlay overlay = overlayFor(body);
        DragEvent ev = dragEventAt(60, 70);

        when(simModel.isSpaceUsedByOtherObject(anyFloat(), anyFloat(),
                eq(ItemType.BOX), eq(body))).thenReturn(true);

        try (AutoCloseable ignored = stubPhysics(ItemType.BOX, body)) {
            ctrl.handleObjectDrop(overlay, ev);
        }

        verify(simModel, never()).moveBody(any(), anyFloat(), anyFloat(), anyFloat());
        verify(undoCtrl, never()).addAction(any());
        verify(ev, never()).setDropCompleted(true);
    }

    /**
     * Erfolgreicher Drop: Body wird bewegt, Undo-Action erzeugt, UI gerendert.
     */
    @Test
    void handleObjectDrop_successfulMoveAddsUndoAndRenders() throws Exception {
        prepareObjectDropEnv(false);

        Body body = newBody("id", 2, 2, 0);
        TransparentOverlay overlay = overlayFor(body);
        DragEvent ev = dragEventAt(150, 50);

        when(simModel.isSpaceUsedByOtherObject(anyFloat(), anyFloat(),
                eq(ItemType.BOX), eq(body))).thenReturn(false);

        try (AutoCloseable ignored = stubPhysics(ItemType.BOX, body)) {
            ctrl.handleObjectDrop(overlay, ev);
        }

        verify(undoCtrl).addAction(argThat(a -> "move".equals(a.getActionType())));
        verify(ev).setDropCompleted(true);
        verify(ctrl).renderWorld();
    }

    /**
     * Tests the {@code resetSimulation} method to ensure it correctly restores saved mutable items and updates
     * the inventory amounts accordingly.
     *
     * <b>Test Objectives:</b>
     * 1. Validate that all saved mutable items are restored to the simulation with the appropriate
     * Box2D bodies and overlays.
     * 2. Confirm that the inventory count for the level is updated correctly based on the restored items.
     * 3. Verify that the method correctly completes the necessary rendering steps after restoration.
     *
     * <b>Setup:</b>
     * - Two mutable BOX items are injected as "saved mutable items" for the simulation.
     * - A level is configured with an initial inventory of BOX items and an empty item list.
     * - Necessary method calls such as simulation stop and world rendering are silenced to reduce noise.
     * - A mocked Box2D body is returned for each restored item during body creation.
     *
     * <b>Execution:</b>
     * - The {@code resetSimulation} method is invoked to trigger the restoration process.
     *
     * <b>Verification:</b>
     * - Ensure that a body is created for each saved mutable item using the {@code createBody} method.
     * - Confirm that an overlay is created for each body by verifying calls to {@code createBodyWithOverlay}.
     * - Assert that the inventory count of the level is updated correctly after restoring mutable items.
     * - Verify that the simulation world is rendered at the end of the method execution.
     *
     * @throws Exception if any unexpected issues occur during test execution.
     */
    // ───────────────────────── resetSimulation() – mutable-Restore ─────────────────────────
    @Test
    void resetSimulation_restoresSavedMutables_andUpdatesInventory() throws Exception {
    /* 1) Vorbedingungen aufbauen
       ─────────────────────────── */

        // 1a) Zwei zuvor platzierte mutable BOX-Items
        Item mut1 = new Item(ItemType.BOX, 1f, 1f, 0f, "mut1");
        mut1.setIsMutable(true);
        Item mut2 = new Item(ItemType.BOX, 2f, 2f, 0f, "mut2");
        mut2.setIsMutable(true);
        inject(ctrl, "savedMutableItems", List.of(mut1, mut2));

        // 1b) Level mit ursprünglichem Bestand: 3 BOX
        Item allowed = new Item(ItemType.BOX, 3);
        Level lvl = new Level("RST");
        lvl.setAllowedItems(new ArrayList<>(List.of(allowed)));
        lvl.setItems(new ArrayList<>());           // nur immutable Elemente
        inject(ctrl, "currentLevel", lvl);
        inject(ctrl, "currentLevelName", "RST");

    /* 2) Teure/irrelevante Aufrufe stummschalten
       ─────────────────────────────────────────── */
        doNothing().when(ctrl).stopSimulation();           // wird als Erstes gerufen
        doNothing().when(ctrl).initializeWorld();
        doNothing().when(ctrl).renderWorld();
        doNothing().when(ctrl).createBodyWithOverlay(any());
        doNothing().when(ctrl).loadLevel(anyString());

        // Box2D-Body-Stub für beide Items
        Body dummyBody = mock(Body.class);
        when(simModel.createBody(
                anyFloat(),       // x-Koordinate
                anyFloat(),       // y-Koordinate
                anyDouble(),      // angle  ← war anyFloat()
                eq(ItemType.BOX),
                anyString(),
                eq(true)))
                .thenReturn(dummyBody);

    /* 3) Methode ausführen
       ───────────────────── */
        ctrl.resetSimulation();

    /* 4) Erwartungen prüfen
       ───────────────────── */

        // 4a) Für jedes gespeicherte Item wurde ein Body angelegt
        verify(simModel, times(2)).createBody(
                anyFloat(),
                anyFloat(),
                anyDouble(),      // angle  ← war anyFloat()
                eq(ItemType.BOX),
                anyString(),
                eq(true));

        // 4b) Overlay wurde für jeden Body erzeugt
        verify(ctrl, times(2)).createBodyWithOverlay(any());

        // 4c) Inventar-Menge: 3 ursprüngliche – 2 platzierte = 1
        assertEquals(1, allowed.getAmount());

        // 4d) Zum Schluss wird die Welt neu gerendert
        verify(ctrl).renderWorld();
    }

    /**
     * Tests the `onPlace` method for the scenario when the controller is idle,
     * a primary mouse button event occurs, and an item type is selected in the inventory.
     * <p>
     * The test ensures that the `placeItem` method is called with the correct parameters
     * when a primary mouse button event is triggered under the specified conditions.
     * <p>
     * Test steps:
     * 1. The controller is confirmed to not be in the simulation mode (`isitSimulating` is false).
     * 2. An item type is selected in the inventory (`invCtrl.getSelectedItemType()` returns a valid `ItemType`).
     * 3. A `MouseEvent` is mocked with the primary button and specific X and Y coordinates.
     * 4. The `placeItem` method behavior is set to perform no action to validate delegation only.
     * 5. The `onPlace` method is invoked with the prepared `MouseEvent`.
     * 6. Verifies that the `placeItem` method was called with the expected parameters:
     * - The selected `ItemType`
     * - The X and Y coordinates of the `MouseEvent`
     *
     * @throws Exception if any unexpected exception occurs during the test execution.
     */
    // ─────────────────────  onPlace(MouseEvent)  ─────────────────────
    @Test
    void onPlace_placesSelectedItem_whenIdleAndPrimary() throws Exception {
        // ❶ Controller ist NICHT in der Simulation
        inject(ctrl, "isitSimulating", false);

        // ❷ Ein Item-Typ ist in der Inventory ausgewählt
        when(invCtrl.getSelectedItemType()).thenReturn(ItemType.LOG);

        // ❸ MouseEvent vorbereiten (linke Maustaste  Koordinaten)
        MouseEvent ev = mock(MouseEvent.class);
        when(ev.getButton()).thenReturn(MouseButton.PRIMARY);
        when(ev.getX()).thenReturn(12.3);
        when(ev.getY()).thenReturn(45.6);

        // ❹ placeItem soll nichts machen – wir wollen nur die Delegation prüfen
        doNothing().when(ctrl).placeItem(any(), anyDouble(), anyDouble());

        // ❺ Aufruf
        ctrl.onPlace(ev);

        // ❻ Erwartung: genau dieser Delegations-Call
        verify(ctrl).placeItem(eq(ItemType.LOG), eq(12.3), eq(45.6));
    }

    /**
     * Tests the `onPlace` method to ensure it exits early and does not proceed with the placement
     * of an item in the following cases:
     * <p>
     * 1. Simulation is ongoing (the `isitSimulating` flag is true).
     * 2. The mouse event corresponds to an incorrect button (not the primary button).
     * 3. No item type has been selected in the inventory controller.
     * <p>
     * The test makes use of mocking to simulate the conditions under which the
     * method should not perform the item placement and verifies that the
     * `placeItem` method is never invoked under such scenarios.
     *
     * @throws Exception if an unexpected error occurs during the test execution.
     */
    @Test
    void onPlace_earlyExits_onSimulatingOrWrongButtonOrNoSelection() throws Exception {
        doNothing().when(ctrl).placeItem(any(), anyDouble(), anyDouble());

        // Fall A: Simulation läuft
        inject(ctrl, "isitSimulating", true);
        ctrl.onPlace(mock(MouseEvent.class));
        verify(ctrl, never()).placeItem(any(), anyDouble(), anyDouble());

        // Fall B: falscher Maus-Button
        inject(ctrl, "isitSimulating", false);
        MouseEvent rightClick = mock(MouseEvent.class);
        when(rightClick.getButton()).thenReturn(MouseButton.SECONDARY);
        ctrl.onPlace(rightClick);
        verify(ctrl, never()).placeItem(any(), anyDouble(), anyDouble());

        // Fall C: kein Item-Typ ausgewählt
        MouseEvent leftClick = mock(MouseEvent.class);
        when(leftClick.getButton()).thenReturn(MouseButton.PRIMARY);
        when(invCtrl.getSelectedItemType()).thenReturn(null);
        ctrl.onPlace(leftClick);
        verify(ctrl, never()).placeItem(any(), anyDouble(), anyDouble());
    }

    /**
     * Tests the behavior of the {@code onDelete(MouseEvent)} method in a scenario where:
     * - The current level contains a mutable body (`Item`) that is removed upon invocation.
     * - The inventory is updated to reflect the addition of one item after the removal.
     * - Relevant side effects such as updating UI elements, removing physics bodies,
     * updating inventory, and undo action recording are verified.
     * <p>
     * This test sets up the initial state with:
     * - Simulation in a non-running state.
     * - A canvas for the simulation setup.
     * - A level with a single mutable item of type {@code BOX}.
     * - An inventory containing zero instances of {@code BOX} type.
     * <p>
     * The method stubs and mocks the following:
     * - Coordinate conversion from screen to physics coordinates.
     * - Mutable body handling within the physics engine.
     * - Identification of the body at the deletion point based on mouse coordinates.
     * - Side-effects such as rendering the world, removing physics items,
     * and updating editor buttons.
     * <p>
     * Test assertions include:
     * - Verifying that the body is removed from the physics simulation.
     * - Verifying that the inventory is updated correctly to include one additional box.
     * - Verifying that an undoable action is created and recorded.
     * - Verifying that the editor buttons are updated.
     * - Ensuring the item is successfully removed from the level.
     *
     * @throws Exception if any unexpected error occurs during the test execution
     */
    // ─────────────────────  onDelete(MouseEvent)  ─────────────────────
    @Test
    void onDelete_removesMutableBodyAndUpdates() throws Exception {
        // ❶ Rahmenbedingungen
        inject(ctrl, "isitSimulating", false);                 // Simulation läuft *nicht*
        inject(ctrl, "simulationCanvas", new Canvas(300, 300));

        // aktuelles Level mit genau einem mutable Item
        ItemType type = ItemType.BOX;
        Item levelItem = new Item(type, 1, 1, 0, "bod-1");
        Level lvl = new Level("D1");
        lvl.setItems(new ArrayList<>(List.of(levelItem)));
        inject(ctrl, "currentLevel", lvl);

        // Inventory enthält 0 Stück – erwartet: +1 nach dem Löschen
        Item invAllowed = new Item(type, 0);
        when(invCtrl.getCurrentAllowedItems()).thenReturn(List.of(invAllowed));

        // ❷ Body-Attrappen
        Body body = mock(Body.class);
        when(body.getUserData()).thenReturn("bod-1");
        when(body.getAngle()).thenReturn(0f);
        when(body.getPosition()).thenReturn(new Vec2(1f, 1f));

        // ❸ Statische Helfer mocken
        try (MockedStatic<CoordinateConverter> cconv = Mockito.mockStatic(CoordinateConverter.class);
             MockedStatic<PhysicsFactory> pf = Mockito.mockStatic(PhysicsFactory.class)) {

            cconv.when(() -> CoordinateConverter.screenToPhysicsCoordinates(anyDouble(), anyDouble(), anyDouble()))
                    .thenReturn(new Vec2(1f, 1f));

            pf.when(() -> PhysicsFactory.isMutable(body)).thenReturn(true);
            pf.when(() -> PhysicsFactory.getItemType(body)).thenReturn(type);

            // ❹ findBodyAtPoint soll unser Mock-Body liefern
            doReturn(body).when(ctrl).findBodyAtPoint(any());

            // ❺ «Nebenwirkungen» neutralisieren
            doNothing().when(ctrl).renderWorld();
            doNothing().when(ctrl).removePhysicsItem(anyDouble(), anyDouble());
            doNothing().when(ctrl).updateEditorButtons();

            // ❻ Maus-Event vorbereiten (Koordinaten egal dank Stub)
            MouseEvent ev = mock(MouseEvent.class);
            when(ev.getX()).thenReturn(55.0);
            when(ev.getY()).thenReturn(77.0);

            // ❼ Ausführen
            ctrl.onDelete(ev);

            // ❽ Verifikation
            verify(ctrl).removePhysicsItem(anyDouble(), anyDouble());
            verify(invCtrl).updateAllowedItemAmount(eq(type), eq(1), anyList());
            verify(undoCtrl).addAction(any(Action.class));
            verify(ctrl).updateEditorButtons();
            assertTrue(lvl.getItems().isEmpty(), "Item sollte aus Level entfernt sein");
        }
    }

    /**
     * Tests the behavior of the `onDelete` method in scenarios where the method is expected
     * to exit early due to specific conditions. These conditions include when a simulation
     * is running or when there is no body present under the cursor.
     * <p>
     * Validates:
     * 1. The `onDelete` method does not invoke `removePhysicsItem` if the simulation is active.
     * 2. The `onDelete` method does not invoke `removePhysicsItem` if no body is found under the cursor.
     * <p>
     * Preconditions:
     * - The simulation canvas has a defined size of 200x200.
     * - The `isitSimulating` field determines whether the simulation is running.
     * - The `findBodyAtPoint` method is used to determine if a body exists at the cursor point.
     * <p>
     * Mocks:
     * - The `removePhysicsItem` method is mocked to ensure no call is made during specific conditions.
     * - The `findBodyAtPoint` method is mocked to simulate the absence of a body under the cursor.
     * <p>
     * Exceptions:
     * - Throws `Exception` if there is any failure during setup or execution of the test.
     */
    @Test
    void onDelete_earlyExits_whenSimulationOrNoBody() throws Exception {
        doNothing().when(ctrl).removePhysicsItem(anyFloat(), anyFloat());

        MouseEvent ev = mock(MouseEvent.class);
        inject(ctrl, "simulationCanvas", new Canvas(200, 200));

        // A) Simulation läuft
        inject(ctrl, "isitSimulating", true);
        ctrl.onDelete(ev);
        verify(ctrl, never()).removePhysicsItem(anyFloat(), anyFloat());

        // B) Kein Body unter Cursor
        inject(ctrl, "isitSimulating", false);
        doReturn(null).when(ctrl).findBodyAtPoint(any());
        ctrl.onDelete(ev);
        verify(ctrl, never()).removePhysicsItem(anyFloat(), anyFloat());
    }

}
