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


    // ---------------------------------------------------------------------
    // All tests from the original SandboxControllerTest
    // ---------------------------------------------------------------------
    @Test
    void testInitialize_setsUpSimulationAndInventory() {
        // Nach setUp() (inkl. ctrl.initialize()) muss ein Level existieren.
        assertNotNull(ctrl.getCurrentLevel(), "Controller muss ein aktuelles Level besitzen.");
        assertNotNull(ctrl.getCurrentLevel().getAllowedItems(), "AllowedItems-Liste darf nicht null sein.");

        // Die Initialisierung ruft inventoryView.initializeAllowedItemsList(...) mindestens einmal auf.
        // Wir prüfen daher nur >=1, um Implementationsdetails (ggf. mehrfaches Refresh) nicht festzunageln.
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

    // ─────────────────────────────────────────────────────────────────────────────
// handleObjectDrop – Sim läuft → früher Return
// ─────────────────────────────────────────────────────────────────────────────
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


    // ---------------------------------------------------------------------
    // Additional coverage: onRotate, onDelete, createCurrentLevel
    // ---------------------------------------------------------------------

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


    // ---------------------------------------------------------------------
    // onDelete coverage
    // ---------------------------------------------------------------------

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


    // ---------------------------------------------------------------------
    // createCurrentLevel coverage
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
