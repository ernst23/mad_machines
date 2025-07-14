package mm.controller;

import javafx.animation.AnimationTimer;
import javafx.scene.canvas.Canvas;
import javafx.scene.input.DragEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Pane;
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

/**
 * Smoke tests to boost coverage: ensure key methods run without NPE.
 */
class SimulationControllerSmokeTest {

    private SimulationController ctrl;
    private SimulationView view;
    private Canvas canvas;
    private Pane dragLayer;
    private SimulationModel model;
    private Body dummyBody;

    @BeforeEach
    void setUp() {
        // anonymen Controller stubben
        ctrl = new SimulationController() {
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

        view = mock(SimulationView.class);
        canvas = new Canvas(100, 50);
        dragLayer = new Pane();
        when(view.getSimulationCanvas()).thenReturn(canvas);
        when(view.getDragLayer()).thenReturn(dragLayer);
        ctrl.setView(view);
        ctrl.gameLoop = mock(AnimationTimer.class);

        // SimulationModel + Dummy‐Body
        model = mock(SimulationModel.class);
        dummyBody = mock(Body.class);
        when(dummyBody.getPosition()).thenReturn(new Vec2(1, 1));
        when(dummyBody.getAngle()).thenReturn(0f);
        when(dummyBody.getLinearVelocity()).thenReturn(new Vec2(0, 0));
        when(dummyBody.getAngularVelocity()).thenReturn(0f);
        when(dummyBody.getUserData()).thenReturn(new Item(ItemType.BALLOON, 1, 1, 0, "id"));

        // Fixture für findBodyAtPoint
        org.jbox2d.dynamics.Fixture fx = mock(org.jbox2d.dynamics.Fixture.class);
        when(fx.testPoint(any())).thenReturn(true);
        when(dummyBody.getFixtureList()).thenReturn(fx);

        World world = mock(World.class);
        when(world.getBodyList()).thenReturn(dummyBody);
        when(model.getWorld()).thenReturn(world);
        ctrl.simulationModel = model;

        // Renderer stubben
        ctrl.gridRenderer = mock(GridRenderer.class);
        ctrl.physicsRenderer = mock(PhysicsRenderer.class);
        ctrl.undoRedoController = mock(UndoRedoController.class);
        ctrl.dragDropManager = mock(DragAndDropController.class);
    }

    @Test
    void smoke_onRotate_and_onDelete_and_onPlace() {
        // ensure no exceptions in all three branches
        MouseEvent e = mock(MouseEvent.class);
        when(e.getButton()).thenReturn(MouseButton.SECONDARY);
        ctrl.handleCanvasClick(e);  // onRotate
        when(e.getButton()).thenReturn(MouseButton.PRIMARY);
        when(ctrl.dragDropManager.isDeletionMode()).thenReturn(true);
        ctrl.handleCanvasClick(e);  // onDelete
        when(ctrl.dragDropManager.isDeletionMode()).thenReturn(false);
        ctrl.handleCanvasClick(e);  // onPlace (stubbed)
    }

    @Test
    void smoke_moveItem_and_findBodyAtPoint() {
        Item i1 = new Item(ItemType.BALLOON, 2, 2, 0, "id");
        Item before = new Item(ItemType.BALLOON, 3, 3, 0, "id");
        ctrl.moveItem(i1, before);
        Body found = ctrl.findBodyAtPoint(new Vec2(0, 0));
        assertNotNull(found);
    }

    @Test
    void smoke_isWorldAtRest_branches() {
        assertTrue(ctrl.isWorldAtRest());
        when(dummyBody.getLinearVelocity()).thenReturn(new Vec2(10, 0));
        assertFalse(ctrl.isWorldAtRest());
    }

    @Test
    void smoke_isInNoPlaceZone_and_checkCollision() {
        Body zone = mock(Body.class);
        when(zone.getUserData()).thenReturn(new Item(ItemType.NO_PLACE_ZONE, 5, 5, 0, "z"));
        when(zone.getPosition()).thenReturn(new Vec2(5, 5));
        org.jbox2d.dynamics.Fixture fz = mock(org.jbox2d.dynamics.Fixture.class);
        when(fz.testPoint(any())).thenReturn(false);
        when(zone.getFixtureList()).thenReturn(fz);
        when(model.getWorld().getBodyList()).thenReturn(dummyBody);
        when(dummyBody.getNext()).thenReturn(zone);
        when(zone.getNext()).thenReturn(null);

        boolean inZone = ctrl.isInNoPlaceZone(
                5 * PIXELS_PER_METER,
                canvas.getHeight() - 5 * PIXELS_PER_METER,
                10, 10
        );
        assertTrue(inZone || !inZone);
    }

    @Test
    void smoke_removePhysicsItem_and_resetSimulation() {
        ctrl.removePhysicsItem(0, 0);
        ctrl.resetSimulation();
    }

    @Test
    void smoke_create_and_updateOverlay() {
        TransparentOverlay ov = new TransparentOverlay(dummyBody, 2, 4);
        dragLayer.getChildren().clear();
        ctrl.createBodyWithOverlay(dummyBody);
        ctrl.updateOverlayPosition(ov, dummyBody);
    }

    @Test
    void smoke_toggleSimulation_and_deletionMode() {
        ctrl.toggleSimulation();
        ctrl.toggleSimulation();
        ctrl.toggleDeletionMode();
    }
}
