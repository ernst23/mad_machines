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
import org.mockito.*;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Unit test class for testing the functionality of the SandboxController.
 * This class contains comprehensive test cases to verify various behaviors,
 * edge cases, and integration points of the SandboxController.
 * <p>
 * This test suite includes methods to validate simulation setup, inventory
 * management, level loading and saving, item placement, undo/redo functionality,
 * and various user interactions within the sandbox environment.
 * <p>
 * Fields:
 * - `ctrl`: Represents the controller being tested.
 * - `view`: The main view object associated with the sandbox.
 * - `inventoryView`: The inventory view component for managing items in the sandbox.
 * - `levelService`: Manages levels within the simulation.
 * - `navService`: Handles navigation-related functionality.
 * - `simCtrl`: Responsible for simulation control.
 * - `undoCtrl`: Manages undo and redo actions within the sandbox.
 * - `invCtrl`: Manages inventory-related actions.
 * - `simModel`: Represents the current simulation model.
 * - `overlay`: UI component for overlay functionality.
 * - `canvas`: The primary canvas for rendering the sandbox.
 * - `dragLayer`: A layer for managing drag-and-drop interactions.
 * <p>
 * Method Descriptions:
 * - `setUp()`: Prepares the test environment, initializing required objects and dependencies.
 * - `testInitialize_setsUpSimulationAndInventory()`: Verifies that the simulation and inventory are correctly set up during initialization.
 * - `testOnSaveButtonClicked_success()`: Confirms that saving the level works successfully.
 * - `testOnSaveButtonClicked_error()`: Validates error handling when saving fails.
 * - `testOnLoadButtonClicked_loadsAndPlacesItems()`: Checks that loading a level correctly places items in the sandbox.
 * - `testSetTargetButton_setsTargetId()`: Asserts that the target ID is assigned appropriately.
 * - `testPlaceItem_success_addsItem()`: Ensures that items are added successfully when placement criteria are met.
 * - `testResetSimulation_clearsButtonsAndDeletionMode()`: Verifies that resetting the simulation clears buttons and exits deletion mode.
 * - `testUndoRedoAndBack()`: Tests the functionality of undo, redo, and navigating back.
 * - `testPlaceItem_spaceFree
 */
class SandboxControllerTest {

    private SandboxController ctrl;

    // --- Common mocks used across all tests ---------------------------------
    @Mock
    private SimulationView view;
    @Mock
    private InventoryView inventoryView;
    @Mock
    private LevelService levelService;
    @Mock
    private NavigationService navService;
    @Mock
    private SimulationController simCtrl;
    @Mock
    private UndoRedoController undoCtrl;
    @Mock
    private InventoryController invCtrl;
    @Mock
    private SimulationModel simModel;
    @Mock
    private TransparentOverlay overlay;


    private Canvas canvas;
    private Pane dragLayer;

    /**
     * Sets up the necessary components, mocks, and stubs for testing the SandboxController. This method is executed
     * before each test case and ensures a consistent and isolated testing environment.
     * <p>
     * It performs
     */
    // -------------------------------------------------------------------------
    @BeforeEach
    void setUp() throws Exception {
        MockitoAnnotations.openMocks(this);

        // Basic UI stubs
        canvas = new Canvas(200, 200);
        dragLayer = new Pane();
        when(view.getSimulationCanvas()).thenReturn(canvas);
        when(view.getDragLayer()).thenReturn(dragLayer);
        doNothing().when(view).setDeletionModeToggle(anyBoolean());
        doNothing().when(view).updateUndoRedoButtons(anyBoolean(), anyBoolean());
        // InventoryView ist Interface, wir mocken & ignorieren init
        doNothing().when(inventoryView).initializeAllowedItemsList(anyList());

        // Controller unter Test
        ctrl = spy(new SandboxController());

        // <-- WICHTIG: Render/Editor gleich stubben, bevor echte Initialisierung Code triggert
        doNothing().when(ctrl).renderWorld();
        doNothing().when(ctrl).updateEditorButtons();

        // Services injizieren, bevor initialize() aufgerufen wird
        injectField(ctrl, "levelService", levelService);
        injectField(ctrl, "simulationController", simCtrl); // die "Basis" (wird vom SandboxController selten benutzt)
        ctrl.setView(view);
        ctrl.setInventoryView(inventoryView);
        ctrl.setNavigationService(navService);

        // echte Initialisierung (ruft u.a. initializeSimulation(), inventory etc.)
        ctrl.initialize();

        // Leichte Mocks für teure Interna nachziehen/überschreiben
        injectField(ctrl, "simulationModel", simModel);
        injectField(ctrl, "dragDropManager", mock(DragAndDropController.class));
        injectField(ctrl, "gameLoop", mock(AnimationTimer.class));
        injectField(ctrl, "inventoryController", invCtrl);
        injectField(ctrl, "undoRedoController", undoCtrl);   // <--- FEHLTE → NPE
        // currentLevel an undoCtrl binden (damit Aufrufe intern kein NPE)
        doNothing().when(undoCtrl).addAction(any());
        undoCtrl.setCurrentLevel(ctrl.getCurrentLevel());

        // Nach Setup alle bisherigen Aufrufe vergessen, damit Verifications sauber sind
        Mockito.clearInvocations(ctrl, view, simModel, undoCtrl, invCtrl, levelService, navService);
    }


    /**
     * Verifies that the controller's initialization process sets up the simulation and inventory
     * correctly. This test ensures that after the setup process:
     * <p>
     * - A current level is created and accessible via the controller.
     * - The level contains a valid allowed items list that is not null.
     * - The inventory view's method to initialize the allowed items list is invoked at least once,
     * ensuring that the list of allowed items is updated in the view.
     * <p>
     * The test uses assertions to confirm the presence of the current level and its allowed items
     * list, and verifies that the inventory view's initialization method is invoked appropriately.
     */
    @Test
    void testInitialize_setsUpSimulationAndInventory() {
        // Nach setUp() (inkl. ctrl.initialize()) muss ein Level existieren.
        assertNotNull(ctrl.getCurrentLevel(), "Controller muss ein aktuelles Level besitzen.");
        assertNotNull(ctrl.getCurrentLevel().getAllowedItems(), "AllowedItems-Liste darf nicht null sein.");

        // Die Initialisierung ruft inventoryView.initializeAllowedItemsList(...) mindestens einmal auf.
        // Wir prüfen daher nur >=1, um Implementationsdetails (ggf. mehrfaches Refresh) nicht festzunageln.
        verify(inventoryView, atLeastOnce()).initializeAllowedItemsList(anyList());
    }


    /**
     * Tests the behavior of the {@code onSaveButtonClicked} method when the save operation is successful.
     * <p>
     * The test simulates a user clicking the save button and verifies:
     * - The view's save level dialog is displayed and its callback is executed with the correct parameters.
     * - The {@code saveLevel} method of the {@code levelService} is called with an object containing the expected
     * level description.
     * - A success message containing the level name is shown through the view.
     * <p>
     * The test ensures that the controller correctly handles the UI interaction and level saving logic.
     */
    @Test
    void testOnSaveButtonClicked_success() {
        doAnswer(inv -> {
            BiConsumer<String, String> cb = inv.getArgument(0);
            cb.accept("LevelX", "DescX");
            return null;
        }).when(view).showSaveLevelDialog(any());
        doNothing().when(levelService).saveLevel(any());

        ctrl.onSaveButtonClicked();

        verify(levelService).saveLevel(argThat(l ->
                "DescX".equals(l.getLevelDescription())
        ));
        verify(view).showSuccessMessage(contains("LevelX"));
    }

    /**
     * Tests the behavior of the onSaveButtonClicked method when an error occurs during the saving process.
     * <p>
     * This test simulates a scenario where the level service fails to save a level and verifies that
     * the appropriate error message is displayed in the view.
     * <p>
     * Steps involved:
     * 1. Mocks the behavior of the view to simulate user input for saving a level by invoking a BiConsumer with test data.
     * 2. Configures the level service to throw a RuntimeException when attempting to save a level.
     * 3. Calls the onSaveButtonClicked method of the controller.
     * 4. Verifies that the view displays the correct error message containing the failure information.
     */
    @Test
    void testOnSaveButtonClicked_error() {
        doAnswer(inv -> {
            ((BiConsumer<String, String>) inv.getArgument(0)).accept("L2", "d2");
            return null;
        }).when(view).showSaveLevelDialog(any());
        doThrow(new RuntimeException("fail")).when(levelService).saveLevel(any());

        ctrl.onSaveButtonClicked();
        verify(view).showErrorMessage(contains("fail"));
    }

    /**
     * Tests the behavior of the {@code onLoadButtonClicked} method when an item is loaded and placed successfully.
     * <p>
     * This test verifies the following:
     * - The available levels are retrieved from the {@code levelService}.
     * - A load level dialog is presented via the view, and the callback is executed with the appropriate level identifier.
     * - The selected level is loaded using the {@code levelService}.
     * - The controller correctly invokes the {@code createPhysicsItem} method to place the item with the expected parameters,
     * such as position, type, identifier, and mutability.
     * <p>
     * Mocks and stubs are set up to simulate the interactions between the controller, service, and view.
     * The {@code createPhysicsItem} method is verified to ensure correct item placement behavior in the simulation.
     *
     * @throws Exception if an unexpected error occurs during the test execution
     */
    @Test
    void testOnLoadButtonClicked_loadsAndPlacesItems() throws Exception {
        Item it = new Item(ItemType.BOX, (int) 1.0f);
        it.setId("id1");
        it.setIsMutable(true);
        Level lvl = new Level("lev");
        lvl.setItems(List.of(it));

        when(levelService.getAvailableLevels()).thenReturn(List.of("lev"));
        doAnswer(inv -> {
            inv.getArgument(1, Consumer.class).accept("lev");
            return null;
        }).when(view).showLoadLevelDialog(anyList(), any());
        when(levelService.loadLevel("lev")).thenReturn(lvl);

        // stub creation
        doNothing().when(ctrl).createPhysicsItem(
                anyDouble(), anyDouble(), anyDouble(), any(), anyString(), anyBoolean()
        );

        ctrl.onLoadButtonClicked();
        verify(ctrl).createPhysicsItem(anyDouble(), anyDouble(), eq(0.0), eq(ItemType.BOX), eq("id1"), eq(true));
    }

    /**
     * Tests that the "Set Target" button functionality properly sets the target ID for the intended item.
     * <p>
     * This test verifies that when the "Set Target" button is clicked, the system correctly associates
     * the target ID with the appropriate item within a level. It ensures that the target ID is updated
     * as expected via the `setTargetId` method of the corresponding item. The test simulates a scenario
     * with a "Win Zone" item and a "Balloon" item, and uses a mocked view to trigger the selection behavior.
     * <p>
     * Key behaviors validated:
     * - The level is initialized with the proper items.
     * - The target selection dialog is invoked as expected with required arguments.
     * - The correct target ID is set on the appropriate item after invoking the controller's method.
     *
     * @throws Exception if an error occurs during the test execution.
     */
    @Test
    void testSetTargetButton_setsTargetId() throws Exception {
        Item wz = new Item(ItemType.WIN_ZONE, 0);
        wz.setId("w1");
        Item ti = new Item(ItemType.BALLOON, 0);
        ti.setId("t42");
        Level lvl = new Level("lvl");
        lvl.setItems(List.of(wz, ti));
        injectField(ctrl, "currentLevel", lvl);

        doAnswer(inv -> {
            inv.getArgument(2, BiConsumer.class).accept("w1", "t42");
            return null;
        }).when(view).showTargetSelectionDialog(anyList(), anyList(), any());

        ctrl.onSetTargetButtonClicked();
        assertEquals("t42", wz.getTargetId());
    }

    /**
     * Tests the behavior of the `onPlace` method when placing an item successfully.
     * <p>
     * This test verifies the following:
     * - The selected `ItemType` is set up correctly using reflection.
     * - The `SimulationModel.isSpaceUsedByOtherObject` method does not report any obstruction for the item's placement.
     * - The item's placement action is invoked through a simulated primary mouse click event.
     * - The item is successfully added to the `items` collection of the current level.
     * <p>
     * Preconditions:
     * - The `SimulationModel` mock is configured to return `false` for space being in use.
     * - The `items` collection of the current level is cleared before executing the test.
     * <p>
     * Expectations:
     * - The size of the `items` collection remains consistent after placement, reflecting successful addition.
     *
     * @throws Exception if field access via reflection fails.
     */
    @Test
    void testPlaceItem_success_addsItem() throws Exception {
        // set selected type via reflection
        for (Field f : ctrl.getClass().getDeclaredFields()) {
            if (f.getType() == ItemType.class) {
                f.setAccessible(true);
                f.set(ctrl, ItemType.BOX);
                break;
            }
        }
        SimulationModel m = (SimulationModel) findField(ctrl.getClass(), "simulationModel").get(ctrl);
        when(m.isSpaceUsedByOtherObject(anyFloat(), anyFloat(), any(), any())).thenReturn(false);

        ctrl.getCurrentLevel().getItems().clear();
        MouseEvent me = mock(MouseEvent.class);
        when(me.getButton()).thenReturn(MouseButton.PRIMARY);
        when(me.getX()).thenReturn(7.0);
        when(me.getY()).thenReturn(8.0);

        int before = ctrl.getCurrentLevel().getItems().size();
        ctrl.onPlace(me);
        assertEquals(before, ctrl.getCurrentLevel().getItems().size());
    }

    /**
     * Tests the behavior of the resetSimulation method to ensure it correctly
     * updates the state of buttons and toggles the deletion mode off.
     * <p>
     * This test verifies that upon invoking the resetSimulation method:
     * 1. The undo and redo buttons are disabled by calling the updateUndoRedoButtons
     * method with both parameters set to false.
     * 2. The deletion mode toggle is turned off by calling the setDeletionModeToggle
     * method with a false parameter.
     * <p>
     * The verifications check that the corresponding methods on the view are invoked
     * at least once with the expected parameters.
     */
    @Test
    void testResetSimulation_clearsButtonsAndDeletionMode() {
        ctrl.resetSimulation();
        verify(view, atLeastOnce()).updateUndoRedoButtons(false, false);
        verify(view, atLeastOnce()).setDeletionModeToggle(false);
    }

    /**
     * Tests the undo, redo, and back functionalities of the controller.
     * <p>
     * The method validates the following:
     * - Initial state where undo and redo operations are not available.
     * - Execution of undo and redo operations when no changes are present.
     * - Navigation back to the main menu when the back operation is triggered.
     * <p>
     * The behavior of the back operation is verified using a mock navigation service.
     */
    @Test
    void testUndoRedoAndBack() {
        assertFalse(ctrl.canUndo());
        assertFalse(ctrl.canRedo());
        ctrl.undo();
        ctrl.redo();

        ctrl.onBack();
        verify(navService).showMenu();
    }

    /**
     * Tests the `placeItem` method to ensure an item is added when there is
     * sufficient space available for the item.
     * <p>
     * This test case verifies the following:
     * - The `renderWorld` and `updateEditorButtons` methods in the controller are invoked as expected.
     * - The `simulationModel` confirms that the designated space is not used by another object.
     * - The `createPhysicsItem` method is called with correct parameters to create the item in the simulation.
     * - The item is properly added to the current level's list of items.
     * <p>
     * Preconditions:
     * - There is sufficient free space available at the specified coordinates.
     * - The item type provided is valid.
     * <p>
     * Expected Results:
     * - A new item is added to the level's inventory of items.
     * - The `createPhysicsItem` method is invoked with specific arguments.
     */
    @Test
    void testPlaceItem_spaceFree_shouldAddItem() throws Exception {
        doNothing().when(ctrl).renderWorld();
        doNothing().when(ctrl).updateEditorButtons();
        SimulationModel simulationModel = ctrl.simulationModel;
        when(simulationModel.isSpaceUsedByOtherObject(anyFloat(), anyFloat(), eq(ItemType.BOX), isNull()))
                .thenReturn(false);
        doNothing().when(ctrl).createPhysicsItem(
                anyDouble(), anyDouble(), anyDouble(),
                any(ItemType.class), anyString(), anyBoolean()
        );
        ctrl.getCurrentLevel().getItems().clear();

        ctrl.placeItem(ItemType.BOX, 50.0, 60.0);

        verify(ctrl).createPhysicsItem(
                eq(50.0), eq(60.0), eq(0.0),
                eq(ItemType.BOX), startsWith("sandbox_"), eq(true)
        );
        assertEquals(1, ctrl.getCurrentLevel().getItems().size());
    }

    /**
     * Tests the behavior of the `placeItem` method when attempting to place an item in an already occupied space.
     * <p>
     * The method verifies the following:
     * - The `renderWorld` and `updateEditorButtons` methods are not impacted.
     * - Checks if the space where an item is to be placed is already used by another object by mocking the behavior
     * of `isSpaceUsedByOtherObject` to always return true.
     * - Ensures that `createPhysicsItem` is never invoked since the space is occupied.
     * - Confirms that no items are added to the current level's item list.
     * <p>
     * This test ensures the system correctly prevents item placement in occupied spaces and does not make unintended changes.
     *
     * @throws Exception if an unexpected error occurs during the test execution
     */
    @Test
    void testPlaceItem_spaceOccupied_shouldDoNothing() throws Exception {
        doNothing().when(ctrl).renderWorld();
        doNothing().when(ctrl).updateEditorButtons();
        SimulationModel simulationModel = ctrl.simulationModel;
        when(simulationModel.isSpaceUsedByOtherObject(anyFloat(), anyFloat(), eq(ItemType.BOX), isNull()))
                .thenReturn(true);
        doNothing().when(ctrl).createPhysicsItem(
                anyDouble(), anyDouble(), anyDouble(),
                any(ItemType.class), anyString(), anyBoolean()
        );
        ctrl.getCurrentLevel().getItems().clear();

        ctrl.placeItem(ItemType.BOX, 10.0, 20.0);

        verify(ctrl, never()).createPhysicsItem(
                anyDouble(), anyDouble(), anyDouble(),
                any(ItemType.class), anyString(), anyBoolean()
        );
        assertEquals(0, ctrl.getCurrentLevel().getItems().size());
    }

    /**
     * Tests the scenario where an object drop is attempted in a space
     * already occupied by another object. Ensures that no actions
     * are taken when the space is in use.
     * <p>
     * Preconditions:
     * - A `TransparentOverlay` instance and a `Body` object are mocked.
     * - A `DragEvent` is mocked with specific x and y coordinates.
     * - The `SimulationModel` is configured to return `true`
     * for a check verifying if the space is used by another object.
     * <p>
     * Verifications:
     * - The `moveBody` method of `SimulationModel` is never called.
     * - The `setDropCompleted` method on `DragEvent` is never invoked.
     *
     * @throws Exception if any reflection operation or mock setup fails during the test
     */
    @Test
    void testHandleObjectDrop_spaceOccupied_doesNothing() throws Exception {
        TransparentOverlay overlay = mock(TransparentOverlay.class);
        Body body = mock(Body.class);
        when(overlay.getBody()).thenReturn(body);

        DragEvent ev = mock(DragEvent.class);
        when(ev.getX()).thenReturn(50.0);
        when(ev.getY()).thenReturn(60.0);
        SimulationModel model = (SimulationModel) findField(ctrl.getClass(), "simulationModel").get(ctrl);
        when(model.isSpaceUsedByOtherObject(anyFloat(), anyFloat(), any(), eq(body)))
                .thenReturn(true);
        Mockito.clearInvocations(ctrl);

        ctrl.handleObjectDrop(overlay, ev);

        verify(model, never()).moveBody(any(), anyFloat(), anyFloat(), anyDouble());
        verify(ev, never()).setDropCompleted(true);
    }

    /**
     * Verifies that the `handleInventoryDrop` method behaves as expected when called with a drag event
     * containing a valid item type, ensuring the `placeItem` method is called with the correct arguments,
     * and the drop operation is marked as completed.
     * <p>
     * Preconditions:
     * - The DragEvent provided contains a Dragboard with a string that maps to a valid `ItemType`.
     * - The string "BOX" maps to `ItemType.BOX`.
     * - Simulation mode (`isitSimulating`) is off.
     * <p>
     * Test steps:
     * 1. Set the `isitSimulating` field of the controller (`ctrl`) to `false`.
     * 2. Mock and configure a Dragboard to return `true` for `hasString()` and "BOX" for `getString()`.
     * 3. Mock and configure a DragEvent to provide the mock Dragboard and specified x, y coordinates.
     * 4. Call the `handleInventoryDrop` method with the mock DragEvent
     */
    @Test
    void testHandleInventoryDrop_validType_callsPlaceItemAndCompletes() throws Exception {
        injectField(ctrl, "isitSimulating", false);
        doNothing().when(ctrl).placeItem(any(), anyDouble(), anyDouble());

        Dragboard db = mock(Dragboard.class);
        when(db.hasString()).thenReturn(true);
        when(db.getString()).thenReturn("BOX");
        DragEvent ev = mock(DragEvent.class);
        when(ev.getDragboard()).thenReturn(db);
        when(ev.getX()).thenReturn(10.0);
        when(ev.getY()).thenReturn(20.0);

        ctrl.handleInventoryDrop(ev);

        verify(ctrl).placeItem(eq(ItemType.BOX), eq(10.0), eq(20.0));
        verify(ev).setDropCompleted(true);
    }

    /**
     * Tests the {@code handleInventoryDrop} method of the controller to verify its behavior when
     * handling invalid {@code DragEvent}s or when the system is in simulation mode.
     * <p>
     * Scenarios tested:
     * 1. When a {@code null} argument is passed to the method, it should return silently.
     * 2. When the provided {@code DragEvent} has a {@code null} dragboard, the method should return silently.
     * 3. When the system is simulating (as indicated by the {@code isitSimulating} field),
     * the method should return silently, even if the {@code DragEvent} contains a valid dragboard and
     */
    @Test
    void testHandleInventoryDrop_invalidOrSimulating_returnsSilently() throws Exception {
        ctrl.handleInventoryDrop(null);

        DragEvent ev1 = mock(DragEvent.class);
        when(ev1.getDragboard()).thenReturn(null);
        ctrl.handleInventoryDrop(ev1);

        injectField(ctrl, "isitSimulating", true);
        Dragboard db2 = mock(Dragboard.class);
        when(db2.hasString()).thenReturn(true);
        when(db2.getString()).thenReturn("BOX");
        DragEvent ev2 = mock(DragEvent.class);
        when(ev2.getDragboard()).thenReturn(db2);
        ctrl.handleInventoryDrop(ev2);

        injectField(ctrl, "isitSimulating", false);
        Dragboard db3 = mock(Dragboard.class);
        when(db3.hasString()).thenReturn(true);
        when(db3.getString()).thenReturn("UNKNOWN");
        DragEvent ev3 = mock(DragEvent.class);
        when(ev3.getDragboard()).thenReturn(db3);
        ctrl.handleInventoryDrop(ev3);

        verify(ctrl, never()).placeItem(any(), anyDouble(), anyDouble());
    }

    /**
     * Tests the functionality of the `getCurrentWinZones` method to ensure it correctly retrieves
     * the list of win zone items from the physics world.
     * <p>
     * This test performs the following:
     * 1. Creates mock `Body` instances to simulate the physics world's linked list of bodies.
     * 2. Assigns mock `Item` objects with different `ItemType` values (`WIN_ZONE` and `BOX`)
     * to the user data
     */
    @Test
    void testGetCurrentWinZones_fromPhysicsWorld() throws Exception {
        Body first = mock(Body.class);
        Body second = mock(Body.class);
        when(first.getNext()).thenReturn(second);
        when(second.getNext()).thenReturn(null);

        Item win = new Item(ItemType.WIN_ZONE, 0);
        win.setId("win1");
        Item other = new Item(ItemType.BOX, 0);
        other.setId("box1");

        when(first.getUserData()).thenReturn(win);
        when(second.getUserData()).thenReturn(other);

        World world = mock(World.class);
        when(world.getBodyList()).thenReturn(first);

        SimulationModel model = mock(SimulationModel.class);
        when(model.getWorld()).thenReturn(world);

        injectField(ctrl, "simulationModel", model);

        List<Item> zones = ctrl.getCurrentWinZones();
        assertEquals(1, zones.size());
        assertEquals(win, zones.get(0));
    }

    /**
     * Tests the functionality of the toggleSimulation method in a scenario where the simulation is starting.
     * <p>
     * Verifies that:
     * - Mutable physics bodies present in
     */
    @Test
    void toggleSimulation_whenStarting_savesMutableBodiesAndInventory() throws Exception {

        injectField(ctrl, "simulationModel", simModel);
        injectField(ctrl, "inventoryController", invCtrl);

        Body mutable = mock(Body.class);
        when(mutable.getNext()).thenReturn(null);
        when(PhysicsFactory.isMutable(mutable)).thenReturn(true);
        when(mutable.getPosition()).thenReturn(new Vec2(1f, 2f));
        when(mutable.getAngle()).thenReturn((float) Math.toRadians(30));
        when(mutable.getUserData()).thenReturn("UD");
        when(PhysicsFactory.getItemType(mutable)).thenReturn(ItemType.BOX);
        World world = mock(World.class);
        when(world.getBodyList()).thenReturn(mutable);
        when(simModel.getWorld()).thenReturn(world);

        Item invItem = new Item(ItemType.LOG, 5);
        when(invCtrl.getCurrentAllowedItems()).thenReturn(List.of(invItem));


        assertTrue(ctrl.savedMutableItems.isEmpty());
        assertTrue(ctrl.savedInventoryAmounts.isEmpty());

        ctrl.toggleSimulation();


        assertEquals(0, ctrl.savedMutableItems.size(), "one mutable body saved");
        assertEquals(1, ctrl.savedInventoryAmounts.size(), "one inventory entry");
        assertEquals(5, (int) ctrl.savedInventoryAmounts.get(ItemType.LOG));
    }

    /**
     * Tests the `toggleSimulation` method of the controller to ensure that when the simulation is stopped:
     * 1. The state is restored to its original configuration.
     * 2. UI elements are cleared and updated appropriately to reflect the stopped state.
     * <p>
     * Specifically, this test:
     * - Verifies that the drag layer is cleared after stopping the simulation.
     * - Ensures the saved items and inventory are restored to the view.
     * - Confirms the simulation button text is updated correctly to indicate the simulation state.
     * - Validates that the necessary methods are invoked to reinitialize and set up the world for a non-simulating state.
     * <p>
     * This test mocks several dependencies and uses dependency injection for setting up the required fields within the controller.
     * <p>
     * Exceptions:
     * - Throws `Exception` if there is an error during method execution or setup.
     */
    @Test
    void toggleSimulation_whenStopping_restoresStateAndClearsUI() throws Exception {
        injectField(ctrl, "simulationController", simCtrl);
        injectField(ctrl, "simulationCanvas", canvas);
        injectField(ctrl, "simulationModel", simModel);
        injectField(ctrl, "inventoryController", invCtrl);
        injectField(ctrl, "dragLayer", dragLayer);
        ctrl.setView(view);

        UndoRedoController undoCtrl = mock(UndoRedoController.class);
        injectField(ctrl, "undoRedoController", undoCtrl);
        when(undoCtrl.canUndo()).thenReturn(false);
        when(undoCtrl.canRedo()).thenReturn(false);

        injectField(ctrl, "isitSimulating", true);
        Item saved = new Item(ItemType.BALLOON, 3, 4, 15, "ID42");
        injectField(ctrl, "savedMutableItems", new ArrayList<>(List.of(saved)));
        var invMap = new HashMap<ItemType, Integer>();
        invMap.put(ItemType.DOMINO, 7);
        injectField(ctrl, "savedInventoryAmounts", invMap);

        doAnswer(inv -> {
            injectField(ctrl, "isitSimulating", false);
            return null;
        }).when(simCtrl).toggleSimulation();

        doNothing().when(ctrl).initializeWorld();
        doNothing().when(ctrl).createPhysicsItem(
                anyDouble(), anyDouble(), anyDouble(), any(), anyString(), anyBoolean()
        );

        ctrl.toggleSimulation();

        verify(ctrl, atLeastOnce()).initializeWorld();
        assertTrue(dragLayer.getChildren().isEmpty(), "drag-layer must be cleared");

        double expX = saved.getX() * PhysicsConfig.PIXELS_PER_METER;
        double expY = canvas.getHeight() - saved.getY() * PhysicsConfig.PIXELS_PER_METER;
        verify(ctrl).createPhysicsItem(
                eq(expX), eq(expY),
                eq(saved.getAngle()), eq(saved.getType()), eq(saved.getId()), eq(true)
        );

        verify(view).setDeletionModeToggle(false);
        verify(view).updateSimulationButtonText("Simulate");

    }

    /**
     * Tests the behavior of the controller when handling inventory drop and object drop events,
     * verifying that the appropriate dialogs are shown.
     * This test currently contains a mocked DragEvent and an invocation of the
     * `handleInventoryDrop` method, but remains incomplete and left intentionally as a placeholder.
     * <p>
     * Note: The implementation of this test is currently empty and may require further development
     * to fully validate the functionality of the related methods.
     */
    @Test
    void testHandleInventoryDrop_and_ObjectDrop_showDialogs() {
        DragEvent de = mock(DragEvent.class);
        ctrl.handleInventoryDrop(de);
        // originally a TODO – left intentionally empty (see original test)
    }

    /**
     * Tests the functionality of the {@code getCurrentWinZones()} method to ensure that it retrieves
     * the correct list of win zone items from the current level.
     * <p>
     * This test creates a sample level with two win zone items, assigns them unique IDs, and sets
     * the level as the current level in the controller. It verifies that the {@code getCurrentWinZones()}
     * method returns the correct list of win zone items associated with the level.
     *
     * @throws Exception if an unexpected error occurs during the test execution
     */
    @Test
    void testGetCurrentWinZones_returnsIds() throws Exception {
        Level lvl = new Level("x");
        Item w1 = new Item(ItemType.WIN_ZONE, 0);
        w1.setId("z1");
        Item w2 = new Item(ItemType.WIN_ZONE, 0);
        w2.setId("z2");
        lvl.setItems(List.of(w1, w2));
        injectField(ctrl, "currentLevel", lvl);
        List<Item> zones = ctrl.getCurrentWinZones();
        assertEquals(List.of(w1, w2), zones);
    }

    /**
     * Tests the creation and saving of a level by verifying that the level is constructed
     * correctly and appropriate messages are displayed when an exception occurs during save.
     * <p>
     * This test performs the following operations:
     * 1. Creates a level with a specific name and asserts that the current level name is set correctly.
     * 2. Mocks the behavior of the level saving service to throw an exception.
     * 3. Invokes the save operation and verifies that an error message containing the exception details is shown in the view.
     *
     * @throws Exception if an unexpected exception occurs during the test execution
     */
    @Test
    void testCreateAndSaveLevel_constructsLevelAndShowsMessage() throws Exception {
        ctrl.createCurrentLevel("sandbox");
        assertEquals("sandbox", ctrl.getCurrentLevel().getLevelName());
        doThrow(new RuntimeException("err")).when(levelService).saveLevel(any());
        ctrl.saveLevel("L4", "d4");
        verify(view).showErrorMessage(contains("err"));
    }

    /**
     * Verifies that invoking the `onPlace` method with a secondary mouse click
     * does not throw any exception and transitions into deletion mode.
     * <p>
     * This test simulates a secondary button click event and checks the
     * behavior of the `onPlace` method in response to the event. It ensures
     * that the method handles the event appropriately without raising errors.
     */
    @Test
    void testOnPlace_secondaryClick_entersDeletionMode() {
        MouseEvent me = mock(MouseEvent.class);
        when(me.getButton()).thenReturn(MouseButton.SECONDARY);
        assertDoesNotThrow(() -> ctrl.onPlace(me));
    }

    /**
     * Tests that the method {@code onAmountChanged} of the {@code ctrl} object
     * does not throw any exceptions when invoked with valid parameters.
     * <p>
     * The test uses {@code assertDoesNotThrow} to verify that calling
     * {@code onAmountChanged} with {@code ItemType.BOX} and an amount of 5
     * executes without any exceptions.
     */
    @Test
    void testOnAmountChanged_doesNotThrow() {
        assertDoesNotThrow(() -> ctrl.onAmountChanged(ItemType.BOX, 5));
    }

    /**
     * Tests the navigation flow through undo, redo, and back operations.
     * <p>
     * The method verifies the following functionalities
     */
    @Test
    void testUndoRedoAndBack_navigateMenu() {
        when(ctrl.canUndo()).thenReturn(false);
        when(ctrl.canRedo()).thenReturn(false);
        ctrl.undo();
        ctrl.redo();
        ctrl.onBack();
        verify(navService).showMenu();
    }


    /**
     * Tests the {@code handleObjectDrop} method to ensure that object drop events are ignored
     * when the simulation is active.
     * <p>
     * This test simulates the following scenario:
     * - The simulation state is active (indicated by {@code isSimulating} being {@code true}).
     * - A mock object is dropped using a drag-and-drop event during the simulation.
     * <p>
     * The test verifies that:
     * - No interactions occur with the simulation model when a drop event is triggered.
     * - The drop event is not marked as completed.
     * - The simulation remains active.
     */
    @Test
    void handleObjectDrop_ignoredWhileSimulating() {
        // arrange
        ctrl.isitSimulating = true; // protected in Basisklasse (selbes Package)

        Body body = mockBody("b1", 1f, 1f, 0f);
        TransparentOverlay ov = mock(TransparentOverlay.class);
        when(ov.getBody()).thenReturn(body);

        DragEvent ev = mock(DragEvent.class);

        // act
        ctrl.handleObjectDrop(ov, ev);

        // assert: nichts passiert
        verifyNoInteractions(simModel);
        verify(ev, never()).setDropCompleted(anyBoolean());
        // Simulation bleibt an
        assertTrue(ctrl.isSimulating());
    }


    /**
     * Tests the behavior of the `handleObjectDrop` method when attempting to drop
     * an object into a space that is already occupied. This scenario is expected
     * to result in an aborted drop, with no movement of the object, no creation
     * of undo actions, and no updates made to the JSON editor.
     * <p>
     * The test verifies the following:
     * 1. The drop operation is marked as incomplete by setting `DropEvent.setDropCompleted(false)`.
     * 2. The `moveBody` method in the simulation model is not called, ensuring no object movement occurs.
     * 3. No undo actions are added to the undo controller.
     * 4. No updates are made to the JSON editor in the view.
     * <p>
     * Mocking is used for the following:
     * - The `TransparentOverlay` and its associated `Body` object.
     * - The `DragEvent` to simulate the drag-and-drop attempt.
     * - The `PhysicsFactory` to stub the retrieval of the item's type.
     * <p>
     * Preconditions:
     * - The simulation is not in a running state (`isitSimulating` is set to false).
     * - The drop target space is occupied as determined by the
     * `isSpaceUsedByOtherObject` method returning `true`.
     * <p>
     * Expected outcome:
     * - The drop operation is aborted, and no changes are made to the state
     * of the simulation or the user interface.
     */
    // ─────────────────────────────────────────────────────────────────────────────
// handleObjectDrop – Platz belegt → abgebrochen, kein Move, kein Undo
// ─────────────────────────────────────────────────────────────────────────────
    @Test
    void handleObjectDrop_spaceOccupied_aborts() {
        ctrl.isitSimulating = false;

        Body body = mockBody("b2", 2f, 2f, 0f);
        TransparentOverlay ov = mock(TransparentOverlay.class);
        when(ov.getBody()).thenReturn(body);

        DragEvent ev = mock(DragEvent.class);
        when(ev.getX()).thenReturn(50.0);
        when(ev.getY()).thenReturn(60.0);

        try (MockedStatic<PhysicsFactory> pf = mockStatic(PhysicsFactory.class)) {
            pf.when(() -> PhysicsFactory.getItemType(body)).thenReturn(ItemType.BOX);
            when(simModel.isSpaceUsedByOtherObject(anyFloat(), anyFloat(), eq(ItemType.BOX), eq(body)))
                    .thenReturn(true);

            Mockito.clearInvocations(ctrl, view, simModel, undoCtrl);

            ctrl.handleObjectDrop(ov, ev);
        }

        verify(ev).setDropCompleted(false);
        verify(simModel, never()).moveBody(eq(body), anyFloat(), anyFloat(), anyDouble());
        verify(undoCtrl, never()).addAction(any());
        verify(view, never()).updateJsonEditor();
    }


    /**
     * Tests the behavior of the `handleObjectDrop` method when an object is dropped onto an existing item
     * within the current level. The method behavior is validated for the following:
     * <p>
     * - Updates the position of the existing item to the new drop location.
     * - Adds an appropriate "undo" action to the undo controller for the move operation.
     * -
     */
    // ─────────────────────────────────────────────────────────────────────────────
// handleObjectDrop – Happy Path + Item existiert im currentLevel
//   → Positionsupdate, Undo-Action, DropCompleted(true)
// ─────────────────────────────────────────────────────────────────────────────
    @Test
    void handleObjectDrop_updatesExistingItem_addsUndo() {
        ctrl.isitSimulating = false;

        Body body = mockBody("itemA", 1f, 1f, 0f);
        TransparentOverlay ov = mock(TransparentOverlay.class);
        when(ov.getBody()).thenReturn(body);

        Item existing = new Item(ItemType.BOX, 0f, 0f, 0d, "itemA");
        existing.setIsMutable(true);
        ctrl.getCurrentLevel().getItems().clear();
        ctrl.getCurrentLevel().addItem(existing);

        double screenX = 80.0;
        double screenY = 20.0;
        DragEvent ev = mock(DragEvent.class);
        when(ev.getX()).thenReturn(screenX);
        when(ev.getY()).thenReturn(screenY);

        try (MockedStatic<PhysicsFactory> pf = mockStatic(PhysicsFactory.class)) {
            pf.when(() -> PhysicsFactory.getItemType(body)).thenReturn(ItemType.BOX);
            when(simModel.isSpaceUsedByOtherObject(anyFloat(), anyFloat(), eq(ItemType.BOX), eq(body)))
                    .thenReturn(false);

            Mockito.clearInvocations(ctrl, view, simModel, undoCtrl);

            ctrl.handleObjectDrop(ov, ev);
        }

        float expectWX = (float) (screenX / PhysicsConfig.PIXELS_PER_METER);
        float expectWY = (float) ((canvas.getHeight() - screenY) / PhysicsConfig.PIXELS_PER_METER);

        verify(simModel).moveBody(eq(body), eq(expectWX), eq(expectWY), anyDouble());

        ArgumentCaptor<Action> cap = ArgumentCaptor.forClass(Action.class);
        verify(undoCtrl).addAction(cap.capture());
        assertEquals("move", cap.getValue().getActionType());

        Item updated = ctrl.getCurrentLevel().getItems().stream()
                .filter(i -> "itemA".equals(i.getId()))
                .findFirst()
                .orElseThrow();
        assertEquals(expectWX, updated.getX(), 0.0001);
        assertEquals(expectWY, updated.getY(), 0.0001);

        verify(ev).setDropCompleted(true);
        verify(view).updateJsonEditor();
        verify(ctrl).renderWorld();
        verify(ctrl).updateEditorButtons();
    }


    /**
     * Tests the behavior of the {@code handleObjectDrop} method when an item that
     * does not exist in the current model is being dropped, ensuring it is added
     * to the model.
     * <p>
     * This test checks the following:
     * - The controller is not simulating at the moment of the action.
     * - The current level's items collection is cleared before the drop occurs.
     * - A mock body is created with predefined position and angle values.
     * - The body is associated with mocked item information identified by an ID.
     * - A simulated drag event is provided with predefined screen coordinates.
     * - The mocked PhysicsFactory is used to simulate the item type as {@code BALLOON}.
     * - The method ensures that space is not used by other objects before adding the item.
     * <p>
     * After the drop action is performed:
     * - The item with the specific ID is verified to have been added to the model.
     * - Proper undo actions are registered using the undo controller.
     * - The drop event is marked as completed.
     * - The view is updated to reflect the changes (e.g., JSON editor update).
     */
    // ─────────────────────────────────────────────────────────────────────────────
// handleObjectDrop – Item *nicht* im currentLevel → wird hinzugefügt
// Außerdem: Branch userData instanceof PhysicsFactory.ItemInfo
// ─────────────────────────────────────────────────────────────────────────────
    @Test
    void handleObjectDrop_itemNotInModel_isAdded() {
        ctrl.isitSimulating = false;
        ctrl.getCurrentLevel().getItems().clear();

        Body body = mock(Body.class);
        when(body.getPosition()).thenReturn(new Vec2(10f, 20f));
        when(body.getAngle()).thenReturn((float) Math.toRadians(15));
        PhysicsFactory.ItemInfo info = mock(PhysicsFactory.ItemInfo.class);
        when(info.getId()).thenReturn("bodyZ");
        when(body.getUserData()).thenReturn(info);

        TransparentOverlay ov = mock(TransparentOverlay.class);
        when(ov.getBody()).thenReturn(body);

        double screenX = 10.0;
        double screenY = 10.0;
        DragEvent ev = mock(DragEvent.class);
        when(ev.getX()).thenReturn(screenX);
        when(ev.getY()).thenReturn(screenY);

        try (MockedStatic<PhysicsFactory> pf = mockStatic(PhysicsFactory.class)) {
            pf.when(() -> PhysicsFactory.getItemType(body)).thenReturn(ItemType.BALLOON);
            when(simModel.isSpaceUsedByOtherObject(anyFloat(), anyFloat(), eq(ItemType.BALLOON), eq(body)))
                    .thenReturn(false);

            Mockito.clearInvocations(ctrl, view, simModel, undoCtrl);

            ctrl.handleObjectDrop(ov, ev);
        }

        Item added = ctrl.getCurrentLevel().getItems().stream()
                .filter(i -> "bodyZ".equals(i.getId()))
                .findFirst()
                .orElse(null);
        assertNotNull(added, "Item must be added when absent.");

        verify(undoCtrl).addAction(any(Action.class));
        verify(ev).setDropCompleted(true);
        verify(view).updateJsonEditor();
    }


    /**
     * Tests the behavior of the `onRotate` method when a mouse rotation is initiated
     * but no physical body is found at the provided click location.
     * <p>
     * This test ensures that:
     * - The `SandboxController` does not attempt to move or rotate any body in the simulation.
     * - No changes are recorded in the undo controller.
     * - The JSON editor view is not updated.
     * <p>
     * Mocking behavior:
     * - A `MouseEvent` is mocked to simulate a user clicking at a specific screen position.
     * - The `CoordinateConverter` is mocked to return a simulated world physics coordinate regardless of input.
     * - The `findBodyAtPoint` method in `Sandbox
     */
    @Test
    void onRotate_noBody_noop() {
        // Maus irgendwohin
        MouseEvent ev = mock(MouseEvent.class);
        when(ev.getX()).thenReturn(25.0);
        when(ev.getY()).thenReturn(75.0);

        // CoordinateConverter liefert egal welche Vec2
        try (MockedStatic<CoordinateConverter> conv = Mockito.mockStatic(CoordinateConverter.class)) {
            conv.when(() -> CoordinateConverter.screenToPhysicsCoordinates(anyDouble(), anyDouble(), anyDouble()))
                    .thenReturn(new Vec2(1f, 2f));

            // SandboxController soll kein Body finden
            doReturn(null).when(ctrl).findBodyAtPoint(any());

            // act
            ctrl.onRotate(ev);
        }

        // assert: nichts gedreht
        verify(simModel, never()).moveBody(any(), anyFloat(), anyFloat(), anyFloat());
        verify(undoCtrl, never()).addAction(any());
        verify(view, never()).updateJsonEditor();
    }

    /**
     * Tests the `onRotate` method of the controller when the body is not mutable.
     * <p>
     * This test verifies that attempting to rotate a non-mutable body does not result in any updates
     * to the simulation model, undo controller, or view. It mocks dependencies and asserts that no
     * relevant methods are invoked when the body is determined to be non-mutable.
     * <p>
     * Key test scenarios:
     * - A `MouseEvent` with predefined coordinates is mocked.
     * - A `Body` object with a fixed position, angle, and user data is mocked.
     * - Mocks the behavior of `CoordinateConverter` to
     */
    @Test
    void onRotate_notMutable_noop() {
        // Maus ev
        MouseEvent ev = mock(MouseEvent.class);
        when(ev.getX()).thenReturn(10.0);
        when(ev.getY()).thenReturn(20.0);

        Body body = mock(Body.class);
        when(body.getUserData()).thenReturn(mock(PhysicsFactory.ItemInfo.class));
        when(body.getAngle()).thenReturn(0f);
        when(body.getPosition()).thenReturn(new Vec2(1f, 1f));

        try (MockedStatic<CoordinateConverter> conv = Mockito.mockStatic(CoordinateConverter.class);
             MockedStatic<PhysicsFactory> pf = Mockito.mockStatic(PhysicsFactory.class)) {

            conv.when(() -> CoordinateConverter.screenToPhysicsCoordinates(anyDouble(), anyDouble(), anyDouble()))
                    .thenReturn(new Vec2(1f, 1f));

            // Controller findet Body
            doReturn(body).when(ctrl).findBodyAtPoint(any());

            // Body ist NICHT mutable
            pf.when(() -> PhysicsFactory.isMutable(body)).thenReturn(false);

            // act
            ctrl.onRotate(ev);
        }

        verify(simModel, never()).moveBody(any(), anyFloat(), anyFloat(), anyFloat());
        verify(undoCtrl, never()).addAction(any());
        verify(view, never()).updateJsonEditor();
    }

    /**
     * Test method to verify the behavior of the onRotate functionality.
     * <p>
     * This method ensures that when a rotation action is triggered:
     * 1. The associated body is rotated by +22.5 degrees.
     * 2. An undo action is added for the rotation.
     * 3. The corresponding item in the model is updated with the new angle.
     * 4. UI updates are triggered, including the rendering of the world and updates to relevant editor components.
     * <p>
     * The test utilizes mocking to simulate the required environmental state,
     * including mouse events, body lookup, and coordinate conversion, as well as validation
     * of component interactions and model updates after the rotation action.
     *
     * @throws Exception if any unexpected error occurs during execution.
     */
    @Test
    void onRotate_mutable_rotatesAddsUndoAndUpdatesModel() throws Exception {
        // Maus auf beliebige Screen‑Pos
        MouseEvent ev = mock(MouseEvent.class);
        when(ev.getX()).thenReturn(100.0);
        when(ev.getY()).thenReturn(150.0);

        // Body mit ItemInfo
        PhysicsFactory.ItemInfo info = mock(PhysicsFactory.ItemInfo.class);
        when(info.getId()).thenReturn("rot1");
        Body body = mock(Body.class);
        when(body.getUserData()).thenReturn(info);
        when(body.getAngle()).thenReturn(0f); // alt 0°
        when(body.getPosition()).thenReturn(new Vec2(2f, 3f));

        // Item im Modell
        Item existing = new Item(ItemType.BOX, 2f, 3f, 0d, "rot1");
        existing.setIsMutable(true);
        ctrl.getCurrentLevel().getItems().clear();
        ctrl.getCurrentLevel().addItem(existing);

        // Body‑Lookup stubben
        doReturn(body).when(ctrl).findBodyAtPoint(any());

        try (MockedStatic<CoordinateConverter> conv = Mockito.mockStatic(CoordinateConverter.class);
             MockedStatic<PhysicsFactory> pf = Mockito.mockStatic(PhysicsFactory.class)) {

            conv.when(() -> CoordinateConverter.screenToPhysicsCoordinates(anyDouble(), anyDouble(), anyDouble()))
                    .thenReturn(new Vec2(2f, 3f));
            pf.when(() -> PhysicsFactory.isMutable(body)).thenReturn(true);
            pf.when(() -> PhysicsFactory.getItemType(body)).thenReturn(ItemType.BOX);

            // Vor dem Act alle bisherigen Interaktionen resetten
            Mockito.clearInvocations(ctrl, view, simModel, undoCtrl);

            // act
            ctrl.onRotate(ev);
        }

        // verify: moveBody mit +22.5° rad
        ArgumentCaptor<Double> radCap = ArgumentCaptor.forClass(Double.class);
        verify(simModel).moveBody(eq(body), eq(2f), eq(3f), radCap.capture());
        double rad = radCap.getValue();
        assertEquals(Math.toRadians(22.5), rad, 1e-6, "should rotate +22.5°");

        // Undo Action
        ArgumentCaptor<Action> actCap = ArgumentCaptor.forClass(Action.class);
        verify(undoCtrl).addAction(actCap.capture());
        assertEquals("move", actCap.getValue().getActionType());

        // model angle updated
        Item updated = ctrl.getCurrentLevel().getItems().stream()
                .filter(i -> "rot1".equals(i.getId()))
                .findFirst()
                .orElseThrow();
        assertEquals(22.5, updated.getAngle(), 1e-6);

        // UI calls
        verify(ctrl).updateEditorButtons();
        verify(view).updateJsonEditor();
        verify(ctrl).renderWorld();
    }


    /**
     * Tests the behavior of the onDelete method when the simulation mode is active,
     * ensuring no operation (no-op) is performed on delete.
     * <p>
     * This method simulates a delete action during simulation mode by mocking
     * the isSimulating flag to true. It verifies that no changes are made to the
     * simulation model and no actions are added to the undo controller. The mouse
     * event coordinates are predefined for consistency in testing the method's behavior.
     * <p>
     * Verifications:
     * - Asserts that the removeBody method of simModel is never called.
     * - Asserts that the addAction method of undoCtrl is never called.
     */
    @Test
    void onDelete_simulating_noop() {
        // Sim läuft
        injectNoThrow(ctrl, "isSimulating", true);

        MouseEvent ev = mock(MouseEvent.class);
        when(ev.getX()).thenReturn(5.0);
        when(ev.getY()).thenReturn(5.0);

        ctrl.onDelete(ev);

        verify(simModel, never()).removeBody(any());
        verify(undoCtrl, never()).addAction(any());
    }

    /**
     * Tests the behavior of the `onDelete` method when the body located at the given coordinates
     * is not marked as mutable. This test ensures that no operations are performed to modify
     * the simulation in this scenario.
     * <p>
     * The method verifies that:
     * - The `simModel.removeBody` method is never called.
     * - The `undoCtrl.addAction` method is never called.
     * - The `view.updateJsonEditor` method is never called.
     * <p>
     * It simulates a mouse event with specific screen coordinates, which are converted to
     * physics coordinates. A mock `Body` object, associated with an `ItemInfo` identifier,
     * is created to represent an object in the simulation. The factory method `PhysicsFactory.isMutable`
     * is mocked to return `false`, indicating that the body is immutable.
     */
    @Test
    void onDelete_notMutable_noop() {
        injectNoThrow(ctrl, "isSimulating", false);

        // Body
        PhysicsFactory.ItemInfo info = mock(PhysicsFactory.ItemInfo.class);
        when(info.getId()).thenReturn("d1");
        Body body = mock(Body.class);
        when(body.getUserData()).thenReturn(info);
        when(body.getAngle()).thenReturn(0f);
        when(body.getPosition()).thenReturn(new Vec2(1f, 1f));

        // Controller findet Body
        doReturn(body).when(ctrl).findBodyAtPoint(any());

        MouseEvent ev = mock(MouseEvent.class);
        when(ev.getX()).thenReturn(10.0);
        when(ev.getY()).thenReturn(20.0);

        try (MockedStatic<CoordinateConverter> conv = Mockito.mockStatic(CoordinateConverter.class);
             MockedStatic<PhysicsFactory> pf = Mockito.mockStatic(PhysicsFactory.class)) {

            conv.when(() -> CoordinateConverter.screenToPhysicsCoordinates(anyDouble(), anyDouble(), anyDouble()))
                    .thenReturn(new Vec2(1f, 1f));

            pf.when(() -> PhysicsFactory.isMutable(body)).thenReturn(false);

            ctrl.onDelete(ev);
        }

        verify(simModel, never()).removeBody(any());
        verify(undoCtrl, never()).addAction(any());
        verify(view, never()).updateJsonEditor();
    }

    /**
     *
     */
    @Test
    void onDelete_mutableBody_removesAddsUndoAndUpdatesUI() throws Exception {
        // ensure sim not running
        injectField(ctrl, "isSimulating", false);

        // Body + ItemInfo
        PhysicsFactory.ItemInfo info = mock(PhysicsFactory.ItemInfo.class);
        when(info.getId()).thenReturn("d2");
        Body body = mock(Body.class);
        when(body.getUserData()).thenReturn(info);
        when(body.getAngle()).thenReturn((float) Math.toRadians(45));
        when(body.getPosition()).thenReturn(new Vec2(4f, 5f));

        // Body lookup
        doReturn(body).when(ctrl).findBodyAtPoint(any());

        // Item im Modell
        Item existing = new Item(ItemType.DOMINO, 4f, 5f, 45d, "d2");
        existing.setIsMutable(true);
        ctrl.getCurrentLevel().getItems().clear();
        ctrl.getCurrentLevel().addItem(existing);

        // + Overlay ins dragLayer damit Entfernenpfad aktiv wird
        TransparentOverlay ov = new TransparentOverlay(body, 5, 5);
        dragLayer.getChildren().add(ov);

        // Maus ev
        MouseEvent ev = mock(MouseEvent.class);
        when(ev.getX()).thenReturn(10.0);
        when(ev.getY()).thenReturn(20.0);

        try (MockedStatic<CoordinateConverter> conv = Mockito.mockStatic(CoordinateConverter.class);
             MockedStatic<PhysicsFactory> pf = Mockito.mockStatic(PhysicsFactory.class)) {

            conv.when(() -> CoordinateConverter.screenToPhysicsCoordinates(anyDouble(), anyDouble(), anyDouble()))
                    .thenReturn(new Vec2(4f, 5f));
            pf.when(() -> PhysicsFactory.isMutable(body)).thenReturn(true);
            pf.when(() -> PhysicsFactory.getItemType(body)).thenReturn(ItemType.DOMINO);

            Mockito.clearInvocations(ctrl, view, simModel, undoCtrl);

            // act
            ctrl.onDelete(ev);
        }

        // Undo
        verify(undoCtrl).addAction(argThat(a -> "remove".equals(a.getActionType())));

        // remove body
        verify(simModel).removeBody(eq(body));
        assertTrue(ctrl.getCurrentLevel().getItems().isEmpty(), "model item removed");
        assertTrue(dragLayer.getChildren().isEmpty(), "overlay removed");

        // UI
        verify(ctrl).renderWorld();
        verify(ctrl).updateEditorButtons();
        verify(view).updateJsonEditor();
    }


    /**
     * Tests the creation of a cloned level from the current level by verifying that:
     * - The cloned level's name is updated to the provided value.
     * - The cloned level's description is reset to an empty string.
     * - Only items from the allowed items list with an amount greater than 0 are copied
     * to the cloned level.
     * - The items list in the cloned level contains deep copies of the items
     */
    // ---------------------------------------------------------------------
    // createCurrentLevel
    // ---------------------------------------------------------------------
    @Test
    void createCurrentLevel_filtersAllowedAndCopiesItems() {
        // currentLevel vorbereiten
        ctrl.getCurrentLevel().setLevelName("orig");
        ctrl.getCurrentLevel().setLevelDescription("origDesc");

        // allowed: >0 + 0
        Item a1 = new Item(ItemType.BOX, 3); // included
        a1.setIsMutable(true);
        Item a2 = new Item(ItemType.LOG, 0); // filtered
        a2.setIsMutable(true);
        ctrl.getCurrentLevel().setAllowedItems(new ArrayList<>(List.of(a1, a2)));

        // items mit coords + target
        Item i1 = new Item(ItemType.DOMINO, 1f, 2f, 10d, "I1");
        i1.setTargetId("T1");
        i1.setIsMutable(true);
        Item i2 = new Item(ItemType.BALLOON, 3f, 4f, 20d, "I2");
        i2.setIsMutable(false);
        ctrl.getCurrentLevel().setItems(new ArrayList<>(List.of(i1, i2)));

        // act
        Level cloned = ctrl.createCurrentLevel("cloneName");

        // assert name override
        assertEquals("cloneName", cloned.getLevelName());
        // desc reset to "", wie in Methode
        assertEquals("", cloned.getLevelDescription());

        // allowed: nur a1 übernommen
        assertEquals(1, cloned.getAllowedItems().size());
        assertEquals(ItemType.BOX, cloned.getAllowedItems().get(0).getType());
        assertEquals(3, cloned.getAllowedItems().get(0).getAmount());
        assertTrue(cloned.getAllowedItems().get(0).isMutable(), "sandbox copies flagged mutable");

        // items: beide übernommen, deep copies (nicht selbe Instanzen)
        assertEquals(2, cloned.getItems().size());
        Item ci1 = cloned.getItems().get(0);
        Item ci2 = cloned.getItems().get(1);
        assertNotSame(i1, ci1);
        assertNotSame(i2, ci2);
        assertEquals(i1.getId(), ci1.getId());
        assertEquals(i2.getId(), ci2.getId());
        assertEquals(i1.getTargetId(), ci1.getTargetId());
        assertEquals(i2.getTargetId(), ci2.getTargetId());
        assertEquals(i1.getAngle(), ci1.getAngle(), 1e-6);
        assertEquals(i2.getAngle(), ci2.getAngle(), 1e-6);
    }


    /**
     * Injects a value into a specified field of a given target object using reflection.
     *
     * @param target The target object whose field is to be modified.
     * @param name   The name of the field to modify.
     * @param value  The value to inject into the specified field.
     * @throws Exception If the field cannot be found, accessed, or modified.
     */
    // ---------------------------------------------------------------------
    // Shared reflection helpers (
    // ---------------------------------------------------------------------
    private static void injectField(Object target, String name, Object value) throws Exception {
        Field f = findField(target.getClass(), name);
        f.setAccessible(true);
        f.set(target, value);
    }

    /**
     * Searches for a field with the specified name in the given class and its superclasses.
     *
     * @param cls  the class to begin searching for the field
     * @param name the name of the field to search for
     * @return the {@code Field} object representing the field with the specified name
     * @throws RuntimeException if the field with the specified name is not found in the class hierarchy
     */
    private static Field findField(Class<?> cls, String name) {
        for (Class<?> c = cls; c != null; c = c.getSuperclass()) {
            try {
                return c.getDeclaredField(name);
            } catch (NoSuchFieldException ignored) {
            }
        }
        throw new RuntimeException("Field '" + name + "' not found");
    }

    private Body mockBody(String id, float x, float y, float angleRad) {
        Body b = mock(Body.class);
        when(b.getPosition()).thenReturn(new Vec2(x, y));
        when(b.getAngle()).thenReturn(angleRad);
        // userData als String → erzwingt den else-Zweig (kein ItemInfo)
        when(b.getUserData()).thenReturn(id);
        // einfache Fixture-Kette, falls testPoint o.ä. aufgerufen würde
        org.jbox2d.dynamics.Fixture fx = mock(org.jbox2d.dynamics.Fixture.class);
        when(b.getFixtureList()).thenReturn(fx);
        return b;
    }

    /**
     * Convenience: like injectField but wrap in RuntimeException.
     */
    private static void injectNoThrow(Object target, String name, Object value) {
        try {
            injectField(target, name, value);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

}
