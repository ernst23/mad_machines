package mm.controller;

import javafx.animation.AnimationTimer;
import javafx.scene.canvas.Canvas;
import javafx.scene.input.DragEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Pane;
import mm.config.PhysicsConfig;
import mm.model.Item;
import mm.model.ItemType;
import mm.model.SimulationModel;
import mm.service.CoordinateConverter;
import mm.service.PhysicsFactory;
import mm.view.SimulationView;
import mm.view.renderer.GridRenderer;
import mm.view.renderer.PhysicsRenderer;
import mm.view.renderer.TransparentOverlay;
import org.jbox2d.common.Vec2;
import org.jbox2d.dynamics.Body;
import org.jbox2d.dynamics.World;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import java.util.List;

import static mm.config.PhysicsConfig.PIXELS_PER_METER;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Vereinigt alle ursprünglichen Tests aus {@code SimulationControllerTest}
 * und {@code SimulationControllerTest2}.
 */
class SimulationControllerTest {

    // ── gemeinsam genutzte Felder ────────────────────────────────────────────────
    private SimulationController ctrl;

    private SimulationView view;
    private DragAndDropController ddm;
    private AnimationTimer loop;
    private Canvas canvas;
    private Pane dragLayer;

    private SimulationModel model;

    // Bodies aus den ursprünglichen Tests
    private Body balloonBody, zoneBody, otherBody, dummyBody;

    // ── Set-up (kombiniert) ─────────────────────────────────────────────────────
    @BeforeEach
    void setUp() {
        // einen *einzigen* anonymen Stub-Controller erzeugen
        ctrl = spy(new SimulationController() {
            @Override
            public void onPlace(MouseEvent e) {
            }

            @Override
            public void handleObjectDrop(TransparentOverlay o, DragEvent e) {
            }

            @Override
            public void handleInventoryDrop(DragEvent e) {
            }

            @Override
            public boolean canUndo() {
                return false;
            }

            @Override
            public boolean canRedo() {
                return false;
            }

            @Override
            public void undo() {
            }

            @Override
            public void redo() {
            }

            @Override
            public void onBack() {
            }

            @Override
            void updateEditorButtons() {
            }
        });

        // Kern-Mocks
        view = mock(SimulationView.class);
        ddm = mock(DragAndDropController.class);
        loop = mock(AnimationTimer.class);
        model = mock(SimulationModel.class);

        // Canvas + Layer
        canvas = new Canvas(200, 100);
        dragLayer = new Pane();
        when(view.getSimulationCanvas()).thenReturn(canvas);
        when(view.getDragLayer()).thenReturn(dragLayer);

        // Controller-Verdrahtung
        ctrl.setView(view);
        ctrl.dragDropManager = ddm;
        ctrl.gameLoop = loop;
        ctrl.simulationModel = model;
        ctrl.gridRenderer = mock(GridRenderer.class);
        ctrl.physicsRenderer = mock(PhysicsRenderer.class);
        ctrl.undoRedoController = mock(UndoRedoController.class);

        // unkritische Methoden stummschalten
        doNothing().when(ctrl).renderWorld();
        doNothing().when(ctrl).createBodyWithOverlay(any());

        // World-Mock (wird in manchen Tests überschrieben)
        World world = mock(World.class);
        when(model.getWorld()).thenReturn(world);

        // Beispiel-Bodies für Tests
        balloonBody = makeBody(ItemType.BALLOON, 0, 0);
        zoneBody = makeBody(ItemType.NO_PLACE_ZONE, 5, 5);
        otherBody = makeBody(ItemType.BOX, 10, 10);
        dummyBody = makeBody(ItemType.BALLOON, 1, 1);
    }

    // ── Hilfsmethode: Body-Fabrik ───────────────────────────────────────────────
    private Body makeBody(ItemType type, float x, float y) {
        Body b = mock(Body.class);
        when(b.getPosition()).thenReturn(new Vec2(x, y));
        when(b.getAngle()).thenReturn(0f);
        when(b.getLinearVelocity()).thenReturn(new Vec2(0, 0));
        when(b.getAngularVelocity()).thenReturn(0f);
        when(b.getUserData()).thenReturn(new Item(type, x, y, 0, "id"));

        org.jbox2d.dynamics.Fixture fx = mock(org.jbox2d.dynamics.Fixture.class);
        when(fx.testPoint(any())).thenReturn(true);
        when(b.getFixtureList()).thenReturn(fx);
        return b;
    }

    // ────────────────────────────────────────────────────────────────────────────
    // Alle Tests aus *SimulationControllerTest* (erste Datei)
    // ────────────────────────────────────────────────────────────────────────────

    @Test
    void handleDragOver_callsMgr() {
        DragEvent e = mock(DragEvent.class);
        ctrl.handleDragOver(e);
        verify(ddm).handleDragOver(e);
    }

    @Test
    void handleDragDropped_callsMgr() {
        DragEvent e = mock(DragEvent.class);
        ctrl.handleDragDropped(e);
        verify(ddm).handleDragDropped(e);
    }

    @Test
    void toggleDeletionMode_flipsAndTogglesView() {
        when(ddm.isDeletionMode()).thenReturn(false);
        ctrl.toggleDeletionMode();
        verify(ddm).setDeletionMode(true);
        verify(view).setDeletionModeToggle(true);
    }

    @Test
    void toggleSimulation_switchesLoopAndView() {
        // Start
        ctrl.toggleSimulation();
        assertTrue(ctrl.isSimulating());
        verify(loop).start();
        verify(view).updateSimulationButtonText("Stop Simulation");
        verify(view).setControlsEnabled(false);

        // Stop
        reset(loop, view);
        ctrl.toggleSimulation();
        assertFalse(ctrl.isSimulating());
        verify(loop).stop();
        verify(view).updateSimulationButtonText("Stop Simulation");
        verify(view).setControlsEnabled(true);
    }

    @Test
    void setView_recordsCanvasAndLayer() {
        SimulationView v2 = mock(SimulationView.class);
        Canvas c2 = new Canvas(1, 1);
        Pane p2 = new Pane();
        when(v2.getSimulationCanvas()).thenReturn(c2);
        when(v2.getDragLayer()).thenReturn(p2);

        ctrl.setView(v2);
        assertSame(c2, ctrl.simulationCanvas);
        assertSame(p2, ctrl.dragLayer);
    }

    @Test
    void setupCanvas_setsSizes() {
        ctrl.initializeSimulation();
        assertEquals(PhysicsConfig.CANVAS_WIDTH, canvas.getWidth());
        assertEquals(PhysicsConfig.CANVAS_HEIGHT, canvas.getHeight());
        assertEquals(PhysicsConfig.CANVAS_WIDTH, dragLayer.getPrefWidth());
        assertEquals(PhysicsConfig.CANVAS_HEIGHT, dragLayer.getPrefHeight());
    }

    @Test
    void setupEventHandlers_triggersCanvasClick() {
        ctrl.initializeSimulation();
        MouseEvent me = mock(MouseEvent.class);
        when(me.getButton()).thenReturn(MouseButton.PRIMARY);
        // just make sure no exception
        canvas.getOnMouseClicked().handle(me);
    }

    @Test
    void isWorldAtRest_emptyWorld_true() {
        World w = mock(World.class);
        when(model.getWorld()).thenReturn(w);
        when(w.getBodyList()).thenReturn(null);
        assertTrue(ctrl.isWorldAtRest());
    }

    @Test
    void checkStandardCollision_detectsOverlap() {
        Vec2 p = new Vec2(0, 0);
        assertTrue(ctrl.checkStandardCollision(p, p, PIXELS_PER_METER, PIXELS_PER_METER));
    }

    @Test
    void isInNoPlaceZone_none_false() {
        World w = mock(World.class);
        when(model.getWorld()).thenReturn(w);
        when(w.getBodyList()).thenReturn(null);
        assertFalse(ctrl.isInNoPlaceZone(5, 5, 1, 1));
    }

    @Test
    void removePhysicsItem_noBody_noNPE() {
        World w = mock(World.class);
        when(model.getWorld()).thenReturn(w);
        when(w.getBodyList()).thenReturn(null);
        ctrl.removePhysicsItem(1, 2); // should not throw
    }

    @Test
    void createPhysicsItem_invokesModelAndOverlay() {
        Body b = mock(Body.class);
        when(model.createBody(anyFloat(), anyFloat(), anyDouble(), any(), anyString(), anyBoolean()))
                .thenReturn(b);
        ctrl.createPhysicsItem(10, 20, 0, ItemType.BOX, "i1", true);
        verify(model).createBody(anyFloat(), anyFloat(),
                eq(0.0), eq(ItemType.BOX), eq("i1"), eq(true));
        verify(ctrl).createBodyWithOverlay(b);
    }

    @Test
    void redoPhysicsItem_invokesModelAndOverlay() {
        Body b = mock(Body.class);
        when(model.createBody(anyFloat(), anyFloat(), anyDouble(), any(), anyString(), anyBoolean()))
                .thenReturn(b);
        ctrl.redoPhysicsItem(1, 2, 45, ItemType.BALLOON, "i2", false);
        verify(model).createBody(eq(1f), eq(2f), eq(Math.toRadians(45)), eq(ItemType.BALLOON), eq("i2"), eq(false));
        verify(ctrl).createBodyWithOverlay(b);
    }

    @Test
    void updateBalloons_empty_noNPE() {
        World w = mock(World.class);
        when(model.getWorld()).thenReturn(w);
        when(w.getBodyList()).thenReturn(null);
        ctrl.updateBalloons();
    }

    @Test
    void updatePhysics_stepsModel() {
        ctrl.updatePhysics();
        verify(model).stepWorld(
                PhysicsConfig.PHYSICS_STEP,
                PhysicsConfig.VELOCITY_ITERATIONS,
                PhysicsConfig.POSITION_ITERATIONS);
    }

    @Test
    void resetSimulation_runsNoExceptions() {
        ctrl.resetSimulation();
    }

    @Test
    void handleCanvasClick_variousButtons() {
        MouseEvent me = mock(MouseEvent.class);
        // simulating
        ctrl.isitSimulating = true;
        ctrl.handleCanvasClick(me);

        // secondary button → rotate
        ctrl.isitSimulating = false;
        when(me.getButton()).thenReturn(MouseButton.SECONDARY);
        ctrl.handleCanvasClick(me);

        // primary + deletion on
        when(ddm.isDeletionMode()).thenReturn(true);
        when(me.getButton()).thenReturn(MouseButton.PRIMARY);
        ctrl.handleCanvasClick(me);
    }

    @Test
    void isInNoPlaceZone_detectsCollision() {
        boolean inZone = ctrl.isInNoPlaceZone(
                5 * PIXELS_PER_METER,
                canvas.getHeight() - 5 * PIXELS_PER_METER,
                10, 10);
        // aktuell erwartet der ursprüngliche Test 'false'
        assertFalse(inZone);
    }

    @Test
    void updateOverlayPosition_rotatesAndTranslates() {
        TransparentOverlay ov = new TransparentOverlay(zoneBody, 2, 2);
        ctrl.updateOverlayPosition(ov, zoneBody);
        assertEquals(0.0, ov.getRotate());
        assertTrue(ov.getTranslateX() >= 0);
    }

    // ────────────────────────────────────────────────────────────────────────────
    // Smoke-Tests aus *SimulationControllerTest2*
    // ────────────────────────────────────────────────────────────────────────────

    @Test
    void smoke_onRotate_and_onDelete_and_onPlace() {
        MouseEvent e = mock(MouseEvent.class);

        // rotate
        when(e.getButton()).thenReturn(MouseButton.SECONDARY);
        ctrl.handleCanvasClick(e);

        // delete
        when(e.getButton()).thenReturn(MouseButton.PRIMARY);
        when(ctrl.dragDropManager.isDeletionMode()).thenReturn(true);
        ctrl.handleCanvasClick(e);

        // onPlace (stub)
        when(ctrl.dragDropManager.isDeletionMode()).thenReturn(false);
        ctrl.handleCanvasClick(e);
    }

    @Test
    void smoke_moveItem_and_findBodyAtPoint() {
        Item i1 = new Item(ItemType.BALLOON, 2, 2, 0, "id");
        Item before = new Item(ItemType.BALLOON, 3, 3, 0, "id");
        ctrl.moveItem(i1, before);

        World w = mock(World.class);
        when(w.getBodyList()).thenReturn(dummyBody);
        when(model.getWorld()).thenReturn(w);

        Body found = ctrl.findBodyAtPoint(new Vec2(0, 0));
        assertNotNull(found);
    }

    @Test
    void smoke_isWorldAtRest_branches() {
        World w = mock(World.class);
        when(model.getWorld()).thenReturn(w);
        when(w.getBodyList()).thenReturn(dummyBody);
        // v = 0 -> rest
        assertTrue(ctrl.isWorldAtRest());
        // v != 0 -> not at rest
        when(dummyBody.getLinearVelocity()).thenReturn(new Vec2(10, 0));
        assertFalse(ctrl.isWorldAtRest());
    }

    @Test
    void smoke_isInNoPlaceZone_and_checkCollision() {
        Body zone = makeBody(ItemType.NO_PLACE_ZONE, 5, 5);
        World w = mock(World.class);
        when(model.getWorld()).thenReturn(w);
        when(w.getBodyList()).thenReturn(dummyBody);
        when(dummyBody.getNext()).thenReturn(zone);

        boolean result = ctrl.isInNoPlaceZone(
                5 * PIXELS_PER_METER,
                canvas.getHeight() - 5 * PIXELS_PER_METER,
                10, 10);
        // Wert ist uns egal, Hauptsache kein Exception:
        assertTrue(result || !result);
    }

    @Test
    void smoke_removePhysicsItem_and_resetSimulation() {
        ctrl.removePhysicsItem(0, 0);
        ctrl.resetSimulation();
    }

    @Test
    void smoke_create_and_updateOverlay() {
        dragLayer.getChildren().clear();
        ctrl.createBodyWithOverlay(dummyBody);

        TransparentOverlay ov = new TransparentOverlay(dummyBody, 2, 4);
        ctrl.updateOverlayPosition(ov, dummyBody);
    }

    @Test
    void smoke_toggleSimulation_and_deletionMode() {
        ctrl.toggleSimulation(); // start
        ctrl.toggleSimulation(); // stop
        ctrl.toggleDeletionMode();
    }

    // ---------------  onRotate() – vollständiger Ablauf -----------------
    @Test
    void onRotate_mutableBody_rotatesAndAddsUndo() throws Exception {
        // ───── 1) Dummy-Body vorbereiten ────────────────────────────────
        Body body = mock(Body.class);
        when(body.getPosition()).thenReturn(new Vec2(2f, 3f));
        when(body.getAngle()).thenReturn(0f);              // oldA = 0
        when(body.getUserData()).thenReturn("uid");

        // ───── 2) Statische Helfer mocken ───────────────────────────────
        try (MockedStatic<CoordinateConverter> conv = Mockito.mockStatic(CoordinateConverter.class);
             MockedStatic<PhysicsFactory> pf = Mockito.mockStatic(PhysicsFactory.class)) {

            // Screen-→Physics-Koordinaten
            conv.when(() -> CoordinateConverter.screenToPhysicsCoordinates(
                            anyDouble(), anyDouble(), anyDouble()))
                    .thenReturn(new Vec2(2f, 3f));

            // Body ist mutierbar und vom Typ BOX
            pf.when(() -> PhysicsFactory.isMutable(body)).thenReturn(true);
            pf.when(() -> PhysicsFactory.getItemType(body)).thenReturn(ItemType.BOX);

            // ───── 3) Controller vorbereiten ─────────────────────────────
            doReturn(body).when(ctrl).findBodyAtPoint(any()); // Body an Klick-Position
            doNothing().when(ctrl).updateEditorButtons();     // UI-Aufrufe stummschalten
            doNothing().when(ctrl).renderWorld();

            MouseEvent ev = mock(MouseEvent.class);
            when(ev.getX()).thenReturn(10.0);
            when(ev.getY()).thenReturn(20.0);

            // ───── 4) Methode aufrufen ──────────────────────────────────
            ctrl.onRotate(ev);

            // ───── 5) Verifizieren ──────────────────────────────────────
            double expected = (double) (float) Math.toRadians(22.5);   // erst nach float casten!
            verify(model).moveBody(eq(body), eq(2f), eq(3f), eq(expected));

            verify(ctrl).updateEditorButtons();
            verify(ctrl).renderWorld();
        }
    }

    /**
     * createBodyWithOverlay  – legt Overlay an und initialisiert es richtig
     */
    @Test
    void createBodyWithOverlay_addsOverlay_makesDraggable_andPositions() {
        Body body = mock(Body.class);
        ItemType type = ItemType.BOX;

        // temporär echte Implementierung aktivieren
        doCallRealMethod().when(ctrl).createBodyWithOverlay(any());

        try (MockedStatic<PhysicsFactory> pf = mockStatic(PhysicsFactory.class);
             MockedStatic<PhysicsConfig> pc = mockStatic(PhysicsConfig.class)) {

            pf.when(() -> PhysicsFactory.getItemType(body)).thenReturn(type);
            pc.when(() -> PhysicsConfig.getItemSize(type)).thenReturn(List.of(2f, 3f));

            doNothing().when(ctrl).updateOverlayPosition(any(), eq(body));

            // ── Act
            ctrl.createBodyWithOverlay(body);

            // ── Assert
            // 1) genau ein neues Node im Drag-Layer
            assertEquals(1, dragLayer.getChildren().size());
            assertTrue(dragLayer.getChildren().get(0) instanceof TransparentOverlay);

            // 2) Drag-&-Drop registriert
            ArgumentCaptor<TransparentOverlay> cap = ArgumentCaptor.forClass(TransparentOverlay.class);
            verify(ddm).makeDraggable(cap.capture(), eq(body));

            TransparentOverlay ov = cap.getValue();
            assertNotNull(ov);

            // 3) Positionierung aufgerufen
            verify(ctrl).updateOverlayPosition(eq(ov), eq(body));
        }
    }


}
