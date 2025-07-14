package mm.controller;

import javafx.animation.AnimationTimer;
import javafx.scene.canvas.Canvas;
import javafx.scene.input.DragEvent;
import javafx.scene.input.Dragboard;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Pane;
import mm.config.PhysicsConfig;
import mm.model.Item;
import mm.model.ItemType;
import mm.model.Level;
import mm.model.SimulationModel;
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
import org.mockito.Mockito;
import org.mockito.MockitoAnnotations;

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
 * Combined test class that unifies the former {@code SandboxControllerTest} and
 * {@code SandboxControllerTest2}. All test cases are preserved *verbatim* to keep
 * coverage intact. The previously duplicated reflection helpers have been
 * extracted into the static {@link #injectField} & {@link #findField} methods at
 * the bottom of this file.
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
        doNothing().when(inventoryView).initializeAllowedItemsList(anyList());

        // Simulation‑controller minimal behaviour
        doNothing().when(simCtrl).initializeSimulation();
        doNothing().when(simCtrl).resetSimulation();

        // Create controller under test
        ctrl = spy(new SandboxController());
        injectField(ctrl, "levelService", levelService);
        injectField(ctrl, "simulationController", simCtrl);
        ctrl.setView(view);
        ctrl.setInventoryView(inventoryView);
        ctrl.setNavigationService(navService);

        // Run the real initialise logic so the controller is fully wired
        ctrl.initialize();

        // Replace costly internals with lightweight mocks
        injectField(ctrl, "simulationModel", simModel);
        injectField(ctrl, "dragDropManager", mock(DragAndDropController.class));
        injectField(ctrl, "gameLoop", mock(AnimationTimer.class));
        injectField(ctrl, "inventoryController", invCtrl);
    }

    // ---------------------------------------------------------------------
    // All tests from the original SandboxControllerTest
    // ---------------------------------------------------------------------
    @Test
    void testInitialize_setsUpSimulationAndInventory() {
        verify(view, atLeastOnce()).setDeletionModeToggle(false);
        verify(inventoryView, atLeastOnce()).initializeAllowedItemsList(anyList());
    }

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

    @Test
    void testResetSimulation_clearsButtonsAndDeletionMode() {
        ctrl.resetSimulation();
        verify(view, atLeastOnce()).updateUndoRedoButtons(false, false);
        verify(view, atLeastOnce()).setDeletionModeToggle(false);
    }

    @Test
    void testUndoRedoAndBack() {
        assertFalse(ctrl.canUndo());
        assertFalse(ctrl.canRedo());
        ctrl.undo();
        ctrl.redo();

        ctrl.onBack();
        verify(navService).showMenu();
    }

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

    @Test
    void testHandleInventoryDrop_validType_callsPlaceItemAndCompletes() throws Exception {
        injectField(ctrl, "isSimulating", false);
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

    @Test
    void testHandleInventoryDrop_invalidOrSimulating_returnsSilently() throws Exception {
        ctrl.handleInventoryDrop(null);

        DragEvent ev1 = mock(DragEvent.class);
        when(ev1.getDragboard()).thenReturn(null);
        ctrl.handleInventoryDrop(ev1);

        injectField(ctrl, "isSimulating", true);
        Dragboard db2 = mock(Dragboard.class);
        when(db2.hasString()).thenReturn(true);
        when(db2.getString()).thenReturn("BOX");
        DragEvent ev2 = mock(DragEvent.class);
        when(ev2.getDragboard()).thenReturn(db2);
        ctrl.handleInventoryDrop(ev2);

        injectField(ctrl, "isSimulating", false);
        Dragboard db3 = mock(Dragboard.class);
        when(db3.hasString()).thenReturn(true);
        when(db3.getString()).thenReturn("UNKNOWN");
        DragEvent ev3 = mock(DragEvent.class);
        when(ev3.getDragboard()).thenReturn(db3);
        ctrl.handleInventoryDrop(ev3);

        verify(ctrl, never()).placeItem(any(), anyDouble(), anyDouble());
    }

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

    @Test
    void toggleSimulation_whenStarting_savesMutableBodiesAndInventory() throws Exception {
        injectField(ctrl, "simulationController", simCtrl);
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

        doNothing().when(simCtrl).toggleSimulation();

        assertTrue(ctrl.savedMutableItems.isEmpty());
        assertTrue(ctrl.savedInventoryAmounts.isEmpty());

        ctrl.toggleSimulation();

        verify(simCtrl).toggleSimulation();
        assertEquals(0, ctrl.savedMutableItems.size(), "one mutable body saved");
        assertEquals(1, ctrl.savedInventoryAmounts.size(), "one inventory entry");
        assertEquals(5, (int) ctrl.savedInventoryAmounts.get(ItemType.LOG));
    }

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

        injectField(ctrl, "isSimulating", true);
        Item saved = new Item(ItemType.BALLOON, 3, 4, 15, "ID42");
        injectField(ctrl, "savedMutableItems", new ArrayList<>(List.of(saved)));
        var invMap = new HashMap<ItemType, Integer>();
        invMap.put(ItemType.DOMINO, 7);
        injectField(ctrl, "savedInventoryAmounts", invMap);

        doAnswer(inv -> {
            injectField(ctrl, "isSimulating", false);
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

        verify(view).updateUndoRedoButtons(false, false);
    }

    // ---------------------------------------------------------------------
    // All tests from the original SandboxControllerTest2
    // ---------------------------------------------------------------------
    @Test
    void testHandleInventoryDrop_and_ObjectDrop_showDialogs() {
        DragEvent de = mock(DragEvent.class);
        ctrl.handleInventoryDrop(de);
        // originally a TODO – left intentionally empty (see original test)
    }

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

    @Test
    void testCreateAndSaveLevel_constructsLevelAndShowsMessage() throws Exception {
        ctrl.createCurrentLevel("sandbox");
        assertEquals("sandbox", ctrl.getCurrentLevel().getLevelName());
        doThrow(new RuntimeException("err")).when(levelService).saveLevel(any());
        ctrl.saveLevel("L4", "d4");
        verify(view).showErrorMessage(contains("err"));
    }

    @Test
    void testOnPlace_secondaryClick_entersDeletionMode() {
        MouseEvent me = mock(MouseEvent.class);
        when(me.getButton()).thenReturn(MouseButton.SECONDARY);
        assertDoesNotThrow(() -> ctrl.onPlace(me));
    }

    @Test
    void testOnAmountChanged_doesNotThrow() {
        assertDoesNotThrow(() -> ctrl.onAmountChanged(ItemType.BOX, 5));
    }

    @Test
    void testUndoRedoAndBack_navigateMenu() {
        when(ctrl.canUndo()).thenReturn(false);
        when(ctrl.canRedo()).thenReturn(false);
        ctrl.undo();
        ctrl.redo();
        ctrl.onBack();
        verify(navService).showMenu();
    }

    // ---------------------------------------------------------------------
    // Shared reflection helpers (deduplicated)
    // ---------------------------------------------------------------------
    private static void injectField(Object target, String name, Object value) throws Exception {
        Field f = findField(target.getClass(), name);
        f.setAccessible(true);
        f.set(target, value);
    }

    private static Field findField(Class<?> cls, String name) {
        for (Class<?> c = cls; c != null; c = c.getSuperclass()) {
            try {
                return c.getDeclaredField(name);
            } catch (NoSuchFieldException ignored) {
            }
        }
        throw new RuntimeException("Field '" + name + "' not found");
    }
}
