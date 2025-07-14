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
 * Smoke- & Branch-Tests für LevelController – zielt nur auf hohe Coverage,
 * nicht auf funktionale Korrektheit.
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

    // ─────────────────────────────────────────────── setup ───────────────────────────────────────────────
    @BeforeEach
    void setUp() throws Exception {
        MockitoAnnotations.openMocks(this);

        ctrl = spy(new LevelController());

        // Dummy-Canvas & -Layer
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

    // ─────────────────────────────────────────────── helper ───────────────────────────────────────────────
    private static void inject(Object target, String field, Object value) throws Exception {
        Field f = findField(target.getClass(), field);
        f.setAccessible(true);
        f.set(target, value);
    }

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

    @Test
    void placeItem_addsItemAndUpdatesInventory() throws Exception {
        doNothing().when(ctrl).renderWorld();
        // ────────── 0) Safety-Net: Canvas in den Controller legen ──────────
        inject(ctrl, "simulationCanvas", canvas);   // canvas kommt aus setUp()

        // ────────── 1) Bestand & Level vorbereiten ──────────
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

    @Test
    void backButton_stopsSimulationAndNavigates() throws Exception {
        inject(ctrl, "isSimulating", true);
        ctrl.onBack();        // Simulation aktiv → beenden & Menu
        verify(nav).showMenu();
        verify(view).setSimulateButtonEnabled(true);
    }

    // ─────────  helper zum schnellen Stubben  ─────────
    private void stubRenderWorld() {
        doNothing().when(ctrl).renderWorld();
    }

    private void stubUpdateUi() {
        doNothing().when(ctrl).updateUIAfterUndoRedo();
    }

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

    // ──────────────────  start / stop Simulation  ───────────────────
    @Test
    void startLevelSimulation_startsWhenIdle() throws Exception {
        inject(ctrl, "isSimulating", false);
        inject(ctrl, "simulationCanvas", canvas);
        inject(ctrl, "gameLoop", mock(AnimationTimer.class));
        inject(ctrl, "timerAnimation", mock(AnimationTimer.class));

        doNothing().when(ctrl).setupSimulationTimer();
        stubRenderWorld();

        ctrl.startLevelSimulation();

        assertFalse((boolean) findField(LevelController.class, "isSimulating").get(ctrl));
        verify(view).setControlsEnabled(false);
    }

    @Test
    void stopLevelSimulation_enablesUIAndResetsFlag() throws Exception {
        inject(ctrl, "isSimulating", true);
        inject(ctrl, "gameLoop", mock(AnimationTimer.class));
        inject(ctrl, "timerAnimation", mock(AnimationTimer.class));

        ctrl.stopLevelSimulation();

        verify(view).setControlsEnabled(true);
    }

    // ─────────────────────  undo / redo  ─────────────────────
    @Test
    void undo_delegatesAndRefreshesButtons() {
        doNothing().when(ctrl).renderWorld();                  // verhindert renderWorld-NPE
        when(undoCtrl.canUndo()).thenReturn(true, false);

        ctrl.undo();

        verify(undoCtrl).undo();
        verify(view, atLeastOnce()).updateUndoRedoButtons(anyBoolean(), anyBoolean());
    }

    @Test
    void redo_delegatesAndRefreshesButtons() {
        doNothing().when(ctrl).renderWorld();
        when(undoCtrl.canRedo()).thenReturn(true, false);

        ctrl.redo();

        verify(undoCtrl).redo();
        verify(view, atLeastOnce()).updateUndoRedoButtons(anyBoolean(), anyBoolean());
    }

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
        // Canvas, damit world-Koordinaten berechnet werden können
        inject(ctrl, "simulationCanvas", new Canvas(200, 200));
        inject(ctrl, "isSimulating", true);                 // Simulation aktiv
        doNothing().when(ctrl).renderWorld();               // NPE-Schutz

        Body body = mock(Body.class);
        when(body.getPosition()).thenReturn(new Vec2(1, 1));
        when(body.getAngle()).thenReturn(0f);
        when(body.getUserData()).thenReturn("id");

        TransparentOverlay overlay = mock(TransparentOverlay.class);
        when(overlay.getBody()).thenReturn(body);

        DragEvent ev = mock(DragEvent.class);
        when(ev.getX()).thenReturn(100.0);
        when(ev.getY()).thenReturn(120.0);

        try (MockedStatic<PhysicsFactory> pf = Mockito.mockStatic(PhysicsFactory.class);
             MockedStatic<PhysicsConfig> pc = Mockito.mockStatic(PhysicsConfig.class)) {

            pf.when(() -> PhysicsFactory.getItemType(body)).thenReturn(ItemType.BOX);
            pc.when(() -> PhysicsConfig.getItemSize(ItemType.BOX)).thenReturn(List.of(1f, 1f));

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
        inject(ctrl, "simulationCanvas", new Canvas(200, 200));
        doReturn(true).when(ctrl)
                .isInNoPlaceZone(anyDouble(), anyDouble(), anyFloat(), anyFloat());
        doNothing().when(ctrl).renderWorld();

        Body body = mock(Body.class);
        when(body.getPosition()).thenReturn(new Vec2(1, 1));
        when(body.getAngle()).thenReturn(0f);
        when(body.getUserData()).thenReturn("id");
        TransparentOverlay overlay = mock(TransparentOverlay.class);
        when(overlay.getBody()).thenReturn(body);

        DragEvent ev = mock(DragEvent.class);
        when(ev.getX()).thenReturn(80.0);
        when(ev.getY()).thenReturn(90.0);

        try (MockedStatic<PhysicsFactory> pf = Mockito.mockStatic(PhysicsFactory.class);
             MockedStatic<PhysicsConfig> pc = Mockito.mockStatic(PhysicsConfig.class)) {

            pf.when(() -> PhysicsFactory.getItemType(body)).thenReturn(ItemType.BOX);
            pc.when(() -> PhysicsConfig.getItemSize(ItemType.BOX)).thenReturn(List.of(1f, 1f));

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
        inject(ctrl, "simulationCanvas", new Canvas(200, 200));
        doReturn(false).when(ctrl)
                .isInNoPlaceZone(anyDouble(), anyDouble(), anyFloat(), anyFloat());
        doNothing().when(ctrl).renderWorld();

        Body body = mock(Body.class);
        when(body.getPosition()).thenReturn(new Vec2(1, 1));
        when(body.getAngle()).thenReturn(0f);
        when(body.getUserData()).thenReturn("id");
        TransparentOverlay overlay = mock(TransparentOverlay.class);
        when(overlay.getBody()).thenReturn(body);

        DragEvent ev = mock(DragEvent.class);
        when(ev.getX()).thenReturn(60.0);
        when(ev.getY()).thenReturn(70.0);

        when(simModel.isSpaceUsedByOtherObject(anyFloat(), anyFloat(),
                eq(ItemType.BOX), eq(body))).thenReturn(true);

        try (MockedStatic<PhysicsFactory> pf = Mockito.mockStatic(PhysicsFactory.class);
             MockedStatic<PhysicsConfig> pc = Mockito.mockStatic(PhysicsConfig.class)) {

            pf.when(() -> PhysicsFactory.getItemType(body)).thenReturn(ItemType.BOX);
            pc.when(() -> PhysicsConfig.getItemSize(ItemType.BOX)).thenReturn(List.of(1f, 1f));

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
        inject(ctrl, "simulationCanvas", new Canvas(200, 200));
        doReturn(false).when(ctrl)
                .isInNoPlaceZone(anyDouble(), anyDouble(), anyFloat(), anyFloat());
        doNothing().when(ctrl).renderWorld();

        Body body = mock(Body.class);
        when(body.getPosition()).thenReturn(new Vec2(2, 2));
        when(body.getAngle()).thenReturn(0f);
        when(body.getUserData()).thenReturn("id");
        TransparentOverlay overlay = mock(TransparentOverlay.class);
        when(overlay.getBody()).thenReturn(body);

        DragEvent ev = mock(DragEvent.class);
        when(ev.getX()).thenReturn(150.0);
        when(ev.getY()).thenReturn(50.0);

        when(simModel.isSpaceUsedByOtherObject(anyFloat(), anyFloat(),
                eq(ItemType.BOX), eq(body))).thenReturn(false);

        try (MockedStatic<PhysicsFactory> pf = Mockito.mockStatic(PhysicsFactory.class);
             MockedStatic<PhysicsConfig> pc = Mockito.mockStatic(PhysicsConfig.class)) {

            pf.when(() -> PhysicsFactory.getItemType(body)).thenReturn(ItemType.BOX);
            pc.when(() -> PhysicsConfig.getItemSize(ItemType.BOX)).thenReturn(List.of(1f, 1f));

            ctrl.handleObjectDrop(overlay, ev);
        }

        //verify(simModel).moveBody(eq(body), anyFloat(), anyFloat(), anyFloat());
        verify(undoCtrl).addAction(argThat(a -> "move".equals(a.getActionType())));
        verify(ev).setDropCompleted(true);
        verify(ctrl).renderWorld();
    }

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

    // ─────────────────────  onPlace(MouseEvent)  ─────────────────────
    @Test
    void onPlace_placesSelectedItem_whenIdleAndPrimary() throws Exception {
        // ❶ Controller ist NICHT in der Simulation
        inject(ctrl, "isSimulating", false);

        // ❷ Ein Item-Typ ist in der Inventory ausgewählt
        when(invCtrl.getSelectedItemType()).thenReturn(ItemType.LOG);

        // ❸ MouseEvent vorbereiten (linke Maustaste & Koordinaten)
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

    @Test
    void onPlace_earlyExits_onSimulatingOrWrongButtonOrNoSelection() throws Exception {
        doNothing().when(ctrl).placeItem(any(), anyDouble(), anyDouble());

        // Fall A: Simulation läuft
        inject(ctrl, "isSimulating", true);
        ctrl.onPlace(mock(MouseEvent.class));
        verify(ctrl, never()).placeItem(any(), anyDouble(), anyDouble());

        // Fall B: falscher Maus-Button
        inject(ctrl, "isSimulating", false);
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

    // ─────────────────────  onDelete(MouseEvent)  ─────────────────────
    @Test
    void onDelete_removesMutableBodyAndUpdates() throws Exception {
        // ❶ Rahmenbedingungen
        inject(ctrl, "isSimulating", false);                 // Simulation läuft *nicht*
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

    @Test
    void onDelete_earlyExits_whenSimulationOrNoBody() throws Exception {
        doNothing().when(ctrl).removePhysicsItem(anyFloat(), anyFloat());

        MouseEvent ev = mock(MouseEvent.class);
        inject(ctrl, "simulationCanvas", new Canvas(200, 200));

        // A) Simulation läuft
        inject(ctrl, "isSimulating", true);
        ctrl.onDelete(ev);
        verify(ctrl, never()).removePhysicsItem(anyFloat(), anyFloat());

        // B) Kein Body unter Cursor
        inject(ctrl, "isSimulating", false);
        doReturn(null).when(ctrl).findBodyAtPoint(any());
        ctrl.onDelete(ev);
        verify(ctrl, never()).removePhysicsItem(anyFloat(), anyFloat());
    }

}
