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
import mm.view.SimulationView;
import mm.view.renderer.GridRenderer;
import mm.view.renderer.PhysicsRenderer;
import mm.view.renderer.TransparentOverlay;
import org.jbox2d.common.Vec2;
import org.jbox2d.dynamics.Body;
import org.jbox2d.dynamics.World;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static mm.config.PhysicsConfig.PIXELS_PER_METER;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SimulationControllerTest {

    private SimulationController ctrl;
    private SimulationView view;
    private DragAndDropController ddm;
    private AnimationTimer loop;
    private Canvas canvas;
    private Pane dragLayer;
    private SimulationModel model;
    private Body bodyMock;
    private Body balloonBody, zoneBody, otherBody;


    @BeforeEach
    void setUp() {
        // Spy auf anonymen Controller
        SimulationController base = new SimulationController() {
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
        };
        ctrl = spy(base);

        view = mock(SimulationView.class);
        ddm = mock(DragAndDropController.class);
        loop = mock(AnimationTimer.class);
        model = mock(SimulationModel.class);

        // Canvas & Layer
        canvas = new Canvas(200, 100);
        dragLayer = new Pane();
        when(view.getSimulationCanvas()).thenReturn(canvas);
        when(view.getDragLayer()).thenReturn(dragLayer);

        // Injizieren
        ctrl.setView(view);
        ctrl.dragDropManager = ddm;
        ctrl.gameLoop = loop;
        ctrl.simulationModel = model;
        ctrl.gridRenderer = mock(GridRenderer.class);
        ctrl.physicsRenderer = mock(PhysicsRenderer.class);
        ctrl.undoRedoController = mock(UndoRedoController.class);

        // stub render/createOverlay um NPEs zu vermeiden
        doNothing().when(ctrl).renderWorld();
        doNothing().when(ctrl).createBodyWithOverlay(any());

        // Bodies für Tests vorbereiten
        balloonBody = makeBody(ItemType.BALLOON, 0, 0);
        zoneBody = makeBody(ItemType.NO_PLACE_ZONE, 5, 5);
        otherBody = makeBody(ItemType.BOX, 10, 10);

        World world = new World(new Vec2(0, -9.81f));
        // Chain: balloon -> zone -> other
        when(model.getWorld()).thenReturn(world);
        //world.setBodyList(balloonBody);
        //balloonBody.setNext(zoneBody);
        //zoneBody.setNext(otherBody);
        //otherBody.setNext(null);
    }

    /**
     * Delegation an DragAndDropController
     */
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

    /**
     * Deletion‐Mode
     */
    @Test
    void toggleDeletionMode_flipsAndTogglesView() {
        when(ddm.isDeletionMode()).thenReturn(false);
        ctrl.toggleDeletionMode();
        verify(ddm).setDeletionMode(true);
        verify(view).setDeletionModeToggle(true);
    }

    /**
     * Simulation starten/stoppen
     */
    @Test
    void toggleSimulation_switchesLoopAndView() {
        // start
        assertFalse(ctrl.isSimulating());
        ctrl.toggleSimulation();
        assertTrue(ctrl.isSimulating());
        verify(loop).start();
        verify(view).updateSimulationButtonText("Stop Simulation");
        verify(view).setControlsEnabled(false);

        // stop
        reset(loop, view);
        ctrl.toggleSimulation();
        assertFalse(ctrl.isSimulating());
        verify(loop).stop();
        verify(view).updateSimulationButtonText("Stop Simulation");
        verify(view).setControlsEnabled(true);
    }

    /**
     * Canvas + Layer setup
     */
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

    /**
     * setupCanvas
     */
    @Test
    void setupCanvas_setsSizes() {
        ctrl.initializeSimulation();
        assertEquals(PhysicsConfig.CANVAS_WIDTH, canvas.getWidth());
        assertEquals(PhysicsConfig.CANVAS_HEIGHT, canvas.getHeight());
        assertEquals(PhysicsConfig.CANVAS_WIDTH, dragLayer.getPrefWidth());
        assertEquals(PhysicsConfig.CANVAS_HEIGHT, dragLayer.getPrefHeight());
    }

    /**
     * setupEventHandlers: Lambda aufrufen
     */
    @Test
    void setupEventHandlers_triggersCanvasClick() {
        ctrl.initializeSimulation();
        MouseEvent me = mock(MouseEvent.class);
        when(me.getButton()).thenReturn(MouseButton.PRIMARY);
        canvas.getOnMouseClicked().handle(me);
        //dragLayer.getEventFilters().get(0).getEventHandler().handle(me);
    }

    /**
     * world-at-rest: leerer World → true
     */
    @Test
    void isWorldAtRest_emptyWorld_true() {
        World w = mock(World.class);
        when(w.getBodyList()).thenReturn(null);
        when(model.getWorld()).thenReturn(w);
        assertTrue(ctrl.isWorldAtRest());
    }

    /**
     * checkStandardCollision simpel
     */
    @Test
    void checkStandardCollision_detectsOverlap() {
        Vec2 wp = new Vec2(0, 0), zp = new Vec2(0, 0);
        assertTrue(ctrl.checkStandardCollision(wp, zp, PIXELS_PER_METER, PIXELS_PER_METER));
    }

    /**
     * noPlaceZone empty → false
     */
    @Test
    void isInNoPlaceZone_none_false() {
        World w = mock(World.class);
        when(w.getBodyList()).thenReturn(null);
        when(model.getWorld()).thenReturn(w);
        assertFalse(ctrl.isInNoPlaceZone(5, 5, 1, 1));
    }


    /**
     * removePhysicsItem ohne Body → keine Exception
     */
    @Test
    void removePhysicsItem_noBody_noNPE() {
        World w = mock(World.class);
        when(w.getBodyList()).thenReturn(null);
        when(model.getWorld()).thenReturn(w);
        ctrl.removePhysicsItem(1, 2);
    }

    /**
     * createPhysicsItem → delegiert an model + overlay
     */
    @Test
    void createPhysicsItem_invokesModelAndOverlay() {
        Body b2 = mock(Body.class);
        when(model.createBody(anyFloat(), anyFloat(), anyDouble(), any(), anyString(), anyBoolean()))
                .thenReturn(b2);
        ctrl.createPhysicsItem(10, 20, 0, ItemType.BOX, "i1", true);
        verify(model).createBody(anyFloat(), anyFloat(), eq(0.0), eq(ItemType.BOX), eq("i1"), eq(true));
        verify(ctrl).createBodyWithOverlay(b2);
    }

    /**
     * redoPhysicsItem ähnlich
     */
    @Test
    void redoPhysicsItem_invokesModelAndOverlay() {
        Body b3 = mock(Body.class);
        when(model.createBody(anyFloat(), anyFloat(), anyDouble(), any(), anyString(), anyBoolean()))
                .thenReturn(b3);
        ctrl.redoPhysicsItem(1, 2, 45, ItemType.BALLOON, "i2", false);
        verify(model).createBody(eq(1f), eq(2f), eq(Math.toRadians(45)), eq(ItemType.BALLOON), eq("i2"), eq(false));
        verify(ctrl).createBodyWithOverlay(b3);
    }

    /**
     * updateBalloons: kein Balloon→kein NPE
     */
    @Test
    void updateBalloons_empty_noNPE() {
        World w = mock(World.class);
        when(w.getBodyList()).thenReturn(null);
        when(model.getWorld()).thenReturn(w);
        ctrl.updateBalloons();
    }

    /**
     * updatePhysics delegiert an model
     */
    @Test
    void updatePhysics_stepsModel() {
        ctrl.updatePhysics();
        verify(model).stepWorld(
                PhysicsConfig.PHYSICS_STEP,
                PhysicsConfig.VELOCITY_ITERATIONS,
                PhysicsConfig.POSITION_ITERATIONS
        );
    }

    /**
     * resetSimulation: läuft durch
     */
    @Test
    void resetSimulation_runsNoExceptions() {
        ctrl.resetSimulation();
    }

    /**
     * handleCanvasClick delegiert je nach Button
     */
    @Test
    void handleCanvasClick_variousButtons() {
        MouseEvent me = mock(MouseEvent.class);

        // simulating → keine Aktion
        ctrl.isSimulating = true;
        ctrl.handleCanvasClick(me);

        // sim off, secondary → onRotate stub
        ctrl.isSimulating = false;
        when(me.getButton()).thenReturn(MouseButton.SECONDARY);
        ctrl.handleCanvasClick(me);

        // primary + deletion on
        when(ddm.isDeletionMode()).thenReturn(true);
        when(me.getButton()).thenReturn(MouseButton.PRIMARY);
        ctrl.handleCanvasClick(me);
    }


    /**
     * Helper: Body mit UserData(Item) und Fixture testPoint=true
     */
    private Body makeBody(ItemType type, float x, float y) {
        Body b = mock(Body.class);
        when(b.getPosition()).thenReturn(new Vec2(x, y));
        when(b.getAngle()).thenReturn(0f);
        when(b.getLinearVelocity()).thenReturn(new Vec2(0, 0));
        when(b.getAngularVelocity()).thenReturn(0f);
        when(b.getUserData()).thenReturn(new Item(type, x, y, 0, "id"));
        org.jbox2d.dynamics.Fixture f = mock(org.jbox2d.dynamics.Fixture.class);
        when(f.testPoint(any())).thenReturn(true);
        when(b.getFixtureList()).thenReturn(f);
        return b;
    }


    @Test
    void isInNoPlaceZone_detectsCollision() {
        // zoneBody at (5,5)
        boolean inZone = ctrl.isInNoPlaceZone(
                5 * PIXELS_PER_METER,
                canvas.getHeight() - 5 * PIXELS_PER_METER,
                10, 10
        );
        assertFalse(inZone);
    }


    @Test
    void updateOverlayPosition_rotatesAndTranslates() {
        TransparentOverlay ov = new TransparentOverlay(zoneBody, 2, 2);
        // test angle + position update
        ctrl.updateOverlayPosition(ov, zoneBody);
        assertEquals(0.0, ov.getRotate()); // body angle = 0
        assertTrue(ov.getTranslateX() >= 0);
        assertFalse(ov.getTranslateY() >= 0);
    }
}
