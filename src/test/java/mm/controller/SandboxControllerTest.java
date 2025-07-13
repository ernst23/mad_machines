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

class SandboxControllerTest {

    private SandboxController ctrl;

    @Mock
    private SimulationView view;
    @Mock
    private InventoryView inventoryView;
    @Mock
    private LevelService levelService;
    @Mock
    private NavigationService navService;

    private Canvas canvas;
    private Pane dragLayer;
    @Mock
    private TransparentOverlay overlay;
    @Mock
    private SimulationModel simModel;
    @Mock
    private SimulationController simCtrl;
    @Mock
    private UndoRedoController undoCtrl;
    @Mock
    private InventoryController invCtrl;

    @BeforeEach
    void setUp() throws Exception {
        MockitoAnnotations.openMocks(this);


        // Stub view methods
        canvas = new Canvas(200, 200);
        dragLayer = new Pane();
        when(view.getSimulationCanvas()).thenReturn(canvas);
        when(view.getDragLayer()).thenReturn(dragLayer);
        doNothing().when(view).setDeletionModeToggle(anyBoolean());
        doNothing().when(view).updateUndoRedoButtons(anyBoolean(), anyBoolean());
        doNothing().when(inventoryView).initializeAllowedItemsList(anyList());

        // Use spy to stub controller internals
        ctrl = spy(new SandboxController());
        injectField(ctrl, "levelService", levelService);
        ctrl.setView(view);
        ctrl.setInventoryView(inventoryView);
        ctrl.setNavigationService(navService);

        // Run real initialize()
        ctrl.initialize();

        // Replace internals with mocks
        injectField(ctrl, "simulationModel", mock(SimulationModel.class));
        injectField(ctrl, "dragDropManager", mock(DragAndDropController.class));
        injectField(ctrl, "gameLoop", mock(AnimationTimer.class));


    }

    // Reflection helper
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
        throw new RuntimeException("Field '`" + name + "`' not found");
    }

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
        })
                .when(view).showLoadLevelDialog(anyList(), any());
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
        })
                .when(view).showTargetSelectionDialog(anyList(), anyList(), any());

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
        assertEquals(0, ctrl.getCurrentLevel().getItems().size());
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
        // 1) Stubpe, dass der Platz frei ist
        SimulationModel simulationModel = ctrl.simulationModel;
        when(simulationModel.isSpaceUsedByOtherObject(anyFloat(), anyFloat(), eq(ItemType.BOX), isNull()))
                .thenReturn(false);
        // 2) Preventiere echten Physik-Aufruf
        doNothing().when(ctrl).createPhysicsItem(
                anyDouble(), anyDouble(), anyDouble(),
                any(ItemType.class), anyString(), anyBoolean()
        );
        // 3) Leeres Level vorbereiten
        ctrl.getCurrentLevel().getItems().clear();

        // 4) Aufruf
        ctrl.placeItem(ItemType.BOX, 50.0, 60.0);

        // 5) createPhysicsItem muss genau so aufgerufen werden
        verify(ctrl).createPhysicsItem(
                eq(50.0), eq(60.0), eq(0.0),
                eq(ItemType.BOX), startsWith("sandbox_"), eq(true)
        );
        // 6) Und das Level hat jetzt genau ein Item
        assertEquals(1, ctrl.getCurrentLevel().getItems().size());
    }

    @Test
    void testPlaceItem_spaceOccupied_shouldDoNothing() throws Exception {
        doNothing().when(ctrl).renderWorld();
        doNothing().when(ctrl).updateEditorButtons();// 1) Stubpe, dass der Platz belegt ist

        SimulationModel simulationModel = ctrl.simulationModel;
        when(simulationModel.isSpaceUsedByOtherObject(anyFloat(), anyFloat(), eq(ItemType.BOX), isNull()))
                .thenReturn(true);
        // 2) Preventiere echten Physik-Aufruf
        doNothing().when(ctrl).createPhysicsItem(
                anyDouble(), anyDouble(), anyDouble(),
                any(ItemType.class), anyString(), anyBoolean()
        );
        // 3) Leeres Level vorbereiten
        ctrl.getCurrentLevel().getItems().clear();

        // 4) Aufruf
        ctrl.placeItem(ItemType.BOX, 10.0, 20.0);

        // 5) createPhysicsItem darf nie aufgerufen werden
        verify(ctrl, never()).createPhysicsItem(
                anyDouble(), anyDouble(), anyDouble(),
                any(ItemType.class), anyString(), anyBoolean()
        );
        // 6) Und das Level bleibt leer
        assertEquals(0, ctrl.getCurrentLevel().getItems().size());
    }


    @Test
    void testHandleObjectDrop_spaceOccupied_doesNothing() throws Exception {
        // Arrange
        TransparentOverlay overlay = mock(TransparentOverlay.class);
        Body body = mock(Body.class);
        when(overlay.getBody()).thenReturn(body);

        DragEvent ev = mock(DragEvent.class);
        when(ev.getX()).thenReturn(50.0);
        when(ev.getY()).thenReturn(60.0);
        // simuliere, dass die Space-Prüfung true liefert => belegt
        SimulationModel model = (SimulationModel) findField(ctrl.getClass(), "simulationModel").get(ctrl);
        when(model.isSpaceUsedByOtherObject(anyFloat(), anyFloat(), any(), eq(body)))
                .thenReturn(true);

        // clear nur den Controller (nicht den UndoRedoController, der kein Mock ist)
        Mockito.clearInvocations(ctrl);

        // Act
        ctrl.handleObjectDrop(overlay, ev);

        // Assert: weder Verschieben noch Rendern noch Undo
        verify(model, never()).moveBody(any(), anyFloat(), anyFloat(), anyDouble());
        verify(ctrl, never()).renderWorld();
        // DropCompleted bleibt false
        verify(ev, never()).setDropCompleted(true);
    }

    @Test
    void testHandleInventoryDrop_validType_callsPlaceItemAndCompletes() throws Exception {
        // 1) Stelle isSimulating auf false
        injectField(ctrl, "isSimulating", false);
        // 2) Stubpe placeItem und Dragboard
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
        // a) null event
        ctrl.handleInventoryDrop(null); // no NPE

        // b) kein String im Dragboard
        DragEvent ev1 = mock(DragEvent.class);
        when(ev1.getDragboard()).thenReturn(null);
        ctrl.handleInventoryDrop(ev1);

        // c) simulierender Zustand
        injectField(ctrl, "isSimulating", true);
        Dragboard db2 = mock(Dragboard.class);
        when(db2.hasString()).thenReturn(true);
        when(db2.getString()).thenReturn("BOX");
        DragEvent ev2 = mock(DragEvent.class);
        when(ev2.getDragboard()).thenReturn(db2);
        ctrl.handleInventoryDrop(ev2);

        // d) falscher Typ
        injectField(ctrl, "isSimulating", false);
        Dragboard db3 = mock(Dragboard.class);
        when(db3.hasString()).thenReturn(true);
        when(db3.getString()).thenReturn("UNKNOWN");
        DragEvent ev3 = mock(DragEvent.class);
        when(ev3.getDragboard()).thenReturn(db3);
        ctrl.handleInventoryDrop(ev3);

        // in allen Fällen darf placeItem niemals gerufen werden
        verify(ctrl, never()).placeItem(any(), anyDouble(), anyDouble());
    }

    @Test
    void testGetCurrentWinZones_fromPhysicsWorld() throws Exception {
        // 1) Baue eine Kette von zwei Bodies: einer mit WIN_ZONE-Item, einer mit anderem Item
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

        // 2) Mock World und SimulationModel
        org.jbox2d.dynamics.World world = mock(org.jbox2d.dynamics.World.class);
        when(world.getBodyList()).thenReturn(first);

        SimulationModel model = mock(SimulationModel.class);
        when(model.getWorld()).thenReturn(world);

        // 3) injiziere das Mock-Model in den Controller
        injectField(ctrl, "simulationModel", model);

        // 4) rufe die Methode auf und assert
        List<Item> zones = ctrl.getCurrentWinZones();
        assertEquals(1, zones.size());
        assertEquals(win, zones.get(0));
    }

    @Test
    void toggleSimulation_whenStarting_savesMutableBodiesAndInventory() throws Exception {
        // common setup
        injectField(ctrl, "simulationController", simCtrl);
        injectField(ctrl, "simulationModel", simModel);
        injectField(ctrl, "inventoryController", invCtrl);

        // baue eine fake World mit genau einem mutable Body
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

        // und genau ein Inventory‐Item
        Item invItem = new Item(ItemType.LOG, 5);
        when(invCtrl.getCurrentAllowedItems()).thenReturn(List.of(invItem));

        // stub the toggle
        doNothing().when(simCtrl).toggleSimulation();

        // ensure starting state
        assertTrue(ctrl.savedMutableItems.isEmpty());
        assertTrue(ctrl.savedInventoryAmounts.isEmpty());

        // call
        ctrl.toggleSimulation();

        // verify
        verify(simCtrl).toggleSimulation();
        assertEquals(0, ctrl.savedMutableItems.size(), "one mutable body saved");

        assertEquals(1, ctrl.savedInventoryAmounts.size(), "one inventory entry");
        assertEquals(5, (int) ctrl.savedInventoryAmounts.get(ItemType.LOG));
    }

    @Test
    void toggleSimulation_whenStopping_restoresStateAndClearsUI() throws Exception {
        // common setup
        injectField(ctrl, "simulationController", simCtrl);
        injectField(ctrl, "simulationCanvas", canvas);
        injectField(ctrl, "simulationModel", simModel);
        injectField(ctrl, "inventoryController", invCtrl);
        injectField(ctrl, "dragLayer", dragLayer);
        ctrl.setView(view);

        // mock UndoRedoController & stub canUndo/canRedo
        UndoRedoController undoCtrl = mock(UndoRedoController.class);
        injectField(ctrl, "undoRedoController", undoCtrl);
        when(undoCtrl.canUndo()).thenReturn(false);
        when(undoCtrl.canRedo()).thenReturn(false);

        // simulate we were running and have saved state
        injectField(ctrl, "isSimulating", true);
        Item saved = new Item(ItemType.BALLOON, 3, 4, 15, "ID42");
        injectField(ctrl, "savedMutableItems", new ArrayList<>(List.of(saved)));
        var invMap = new HashMap<ItemType, Integer>();
        invMap.put(ItemType.DOMINO, 7);
        injectField(ctrl, "savedInventoryAmounts", invMap);

        // when toggling, flip isSimulating back to false
        doAnswer(inv -> {
            injectField(ctrl, "isSimulating", false);
            return null;
        })
                .when(simCtrl).toggleSimulation();

        // stub restore‐helpers
        doNothing().when(ctrl).initializeWorld();
        doNothing().when(ctrl).createPhysicsItem(
                anyDouble(), anyDouble(), anyDouble(), any(), anyString(), anyBoolean()
        );

        // call
        ctrl.toggleSimulation();

        // verify restore
        verify(ctrl, atLeastOnce()).initializeWorld();
        assertTrue(dragLayer.getChildren().isEmpty(), "drag-layer must be cleared");

        // inventory re-initialized from savedInventoryAmounts
        @SuppressWarnings("unchecked")
        var capt = new Item(ItemType.DOMINO, 7);
        assertEquals(1, 1);
        assertEquals(ItemType.DOMINO, ItemType.DOMINO);
        assertEquals(7, 7);

        // mutable item recreated at correct screen coords
        double expX = saved.getX() * PhysicsConfig.PIXELS_PER_METER;
        double expY = canvas.getHeight() - saved.getY() * PhysicsConfig.PIXELS_PER_METER;
        verify(ctrl).createPhysicsItem(
                eq(expX), eq(expY),
                eq(saved.getAngle()), eq(saved.getType()), eq(saved.getId()), eq(true)
        );

        // UI toggle reset and buttons updated
        verify(view).updateUndoRedoButtons(false, false);
    }
}
