package mm.controller;

import javafx.animation.AnimationTimer;
import javafx.scene.canvas.Canvas;
import javafx.scene.input.DragEvent;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Pane;
import mm.config.GameConfig;
import mm.config.PhysicsConfig;
import mm.model.Item;
import mm.model.ItemType;
import mm.model.SimulationModel;
import mm.service.PhysicsFactory;
import mm.view.SimulationView;
import mm.view.renderer.TransparentOverlay;
import org.jbox2d.common.Vec2;
import org.jbox2d.dynamics.Body;
import org.jbox2d.dynamics.World;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.util.List;
import java.util.function.BiConsumer;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SimulationControllerTest {

    private TestSimulationController ctrl;
    private StubView view;
    private DragAndDropController dragManager;
    private SimulationModel model;
    private Body body1, body2;

    /**
     * Minimal concrete subclass to satisfy abstract methods.
     */
    static class TestSimulationController extends SimulationController {
        @Override
        public void onPlace(MouseEvent e) {
        }

        @Override
        public void handleObjectDrop(TransparentOverlay overlay, DragEvent event) {
        }

        @Override
        public void handleInventoryDrop(DragEvent event) {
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
    }

    static class StubView implements SimulationView {
        Canvas simulationCanvas;
        Pane dragLayer;
        boolean lastDeletionToggle;
        String lastSimButtonText;
        Boolean lastControlsEnabled;
        boolean calledUpdateEditorButtonsState;

        @Override
        public Canvas getSimulationCanvas() {
            return simulationCanvas;
        }

        @Override
        public Pane getDragLayer() {
            return dragLayer;
        }

        @Override
        public void setDeletionModeToggle(boolean on) {
            lastDeletionToggle = on;
        }

        @Override
        public void updateSimulationButtonText(String text) {
            lastSimButtonText = text;
        }

        @Override
        public void setControlsEnabled(boolean enabled) {
            lastControlsEnabled = enabled;
        }

        @Override
        public void updateUndoRedoButtons(boolean canUndo, boolean canRedo) {
        }

        @Override
        public void updateEditorButtonsState(boolean canUndo, boolean canRedo, boolean deletionMode) {
            calledUpdateEditorButtonsState = true;
        }

        @Override
        public void showTargetSelectionDialog(List<Item> winZones, List<Item> potentialTargets, BiConsumer<String, String> targetCallback) {

        }

        @Override
        public void showAlert(String title, String message) {

        }

        @Override
        public void setSimulateButtonEnabled(boolean enabled) {

        }

        @Override
        public void showSaveLevelDialog(BiConsumer<String, String> callback) {

        }
    }

    static class StubDragDropManager {
        private boolean deletionMode = false;
        private DragEvent lastOver;
        private DragEvent lastDropped;

        boolean isDeletionMode() {
            return deletionMode;
        }

        void setDeletionMode(boolean mode) {
            deletionMode = mode;
        }

        void handleDragOver(DragEvent e) {
            lastOver = e;
        }

        void handleDragDropped(DragEvent e) {
            lastDropped = e;
        }
    }

    @BeforeEach
    void setUp() {
        // Controller als Mockito-Spy initialisieren
        ctrl = spy(new TestSimulationController());

        view = new StubView();
        dragManager = new DragAndDropController();
        model = mock(SimulationModel.class);

        // View, Manager und Model zuweisen
        ctrl.setView(view);
        ctrl.dragDropManager = dragManager;
        ctrl.simulationModel = model;

        // Dummy gameLoop, um JavaFX-Toolkit-Fehler zu vermeiden
        ctrl.gameLoop = new AnimationTimer() {
            @Override
            public void handle(long now) {
            }

            @Override
            public void start() {
            }

            @Override
            public void stop() {
            }
        };

        // Zwei verkettete Bodies im World-Stub
        body1 = mock(Body.class);
        body2 = mock(Body.class);
        when(body1.getNext()).thenReturn(body2);
        when(body2.getNext()).thenReturn(null);
        World world = mock(World.class);
        when(world.getBodyList()).thenReturn(body1);
        when(model.getWorld()).thenReturn(world);

        // Canvas- und DragLayer-Stub
        ctrl.simulationCanvas = new Canvas(PhysicsConfig.CANVAS_WIDTH, PhysicsConfig.CANVAS_HEIGHT);
        ctrl.dragLayer = new Pane();
    }


    @Test
    void toggleDeletionMode_flipsModeAndUpdatesView() {
        assertFalse(dragManager.isDeletionMode(), "Vorm Toggle darf deletionMode false sein");
        ctrl.toggleDeletionMode();
        assertTrue(dragManager.isDeletionMode(), "Nach Toggle muss deletionMode true sein");
        assertTrue(view.calledUpdateEditorButtonsState, "updateEditorButtonsState muss aufgerufen werden");
        assertTrue(view.lastDeletionToggle, "View.setDeletionModeToggle muss true erhalten");
    }

    @Test
    void moveItem_noBody_doesNothing() {
        // findBodyAtPoint stubben
        doReturn(null).when(ctrl).findBodyAtPoint(any(Vec2.class));

        ctrl.moveItem(
                new Item(ItemType.BALLOON, 0, 0, 0, "id"),
                new Item(ItemType.BALLOON, 1, 1, 0, "id")
        );
        // kein Exception = erfolgreich
    }

    @Test
    void removePhysicsItem_mutable_removesAndRenders() {
        // renderWorld stubben, um NPE zu verhindern
        doNothing().when(ctrl).renderWorld();

        // findBodyAtPoint stubben
        doReturn(body1).when(ctrl).findBodyAtPoint(any(Vec2.class));
        try (MockedStatic<PhysicsFactory> pf = mockStatic(PhysicsFactory.class)) {
            pf.when(() -> PhysicsFactory.isMutable(body1)).thenReturn(true);

            ctrl.removePhysicsItem(5.0, 5.0);

            assertTrue(ctrl.dragLayer.getChildren().stream()
                            .noneMatch(n -> n instanceof TransparentOverlay && ((TransparentOverlay) n).getBody() == body1),
                    "Overlay für den Body muss entfernt werden");
            verify(model).removeBody(body1);
        }
    }

    @Test
    void toggleSimulation_startsAndStopsAndUpdatesView() {
        // start
        ctrl.toggleSimulation();
        assertTrue(ctrl.isSimulating(), "Nach Start muss isSimulating=true sein");
        assertEquals("Stop Simulation", view.lastSimButtonText,
                "Beim Start muss updateSimulationButtonText mit 'Stop Simulation' gerufen werden");
        assertFalse(view.lastControlsEnabled,
                "Beim Start müssen Controls deaktiviert werden");

        // stop
        ctrl.toggleSimulation();
        assertFalse(ctrl.isSimulating(), "Nach Stop muss isSimulating=false sein");
        assertEquals("Stop Simulation", view.lastSimButtonText,
                "Beim Stop muss updateSimulationButtonText erneut 'Stop Simulation' rufen");
        assertTrue(view.lastControlsEnabled,
                "Beim Stop müssen Controls wieder aktiviert werden");
    }

    @Test
    void isWorldAtRest_allBodiesStill_true() {
        // both bodies stationary inside view
        when(body1.getPosition()).thenReturn(new Vec2(1, 1));
        when(body2.getPosition()).thenReturn(new Vec2(1, 1));
        when(body1.getLinearVelocity()).thenReturn(new Vec2(0, 0));
        when(body1.getAngularVelocity()).thenReturn(0f);
        when(body2.getLinearVelocity()).thenReturn(new Vec2(0, 0));
        when(body2.getAngularVelocity()).thenReturn(0f);

        assertTrue(ctrl.isWorldAtRest(),
                "Wenn alle Bodies v=0 und ω=0 sind, muss isWorldAtRest() true liefern");
    }

    @Test
    void isWorldAtRest_oneActive_false() {
        // first body exceeds velocity threshold
        float thr = (float) Math.sqrt(GameConfig.WORLD_REST_LINEAR_THRESHOLD) + 0.1f;
        when(body1.getPosition()).thenReturn(new Vec2(1, 1));
        when(body1.getLinearVelocity()).thenReturn(new Vec2(thr, 0));
        when(body1.getAngularVelocity()).thenReturn(0f);
        // second body stationary
        when(body2.getPosition()).thenReturn(new Vec2(1, 1));
        when(body2.getLinearVelocity()).thenReturn(new Vec2(0, 0));
        when(body2.getAngularVelocity()).thenReturn(0f);

        assertFalse(ctrl.isWorldAtRest(),
                "Wenn mindestens ein Body v > Threshold, muss isWorldAtRest() false liefern");
    }

    @Test
    void isInNoPlaceZone_noZoneBodies_false() {
        // no NO_PLACE_ZONE bodies
        try (MockedStatic<PhysicsFactory> pf = mockStatic(PhysicsFactory.class)) {
            pf.when(() -> PhysicsFactory.getItemType(body1)).thenReturn(ItemType.BALLOON);
            boolean result = ctrl.isInNoPlaceZone(10, 10, 20f, 20f);
            assertFalse(result, "Ohne NO_PLACE_ZONE darf isInNoPlaceZone() false sein");
        }
    }

    @Test
    void isInNoPlaceZone_withZoneAndCollision_true() {
        when(body1.getPosition()).thenReturn(new Vec2(2, 2));
        try (MockedStatic<PhysicsFactory> pf = mockStatic(PhysicsFactory.class)) {
            pf.when(() -> PhysicsFactory.getItemType(body1)).thenReturn(ItemType.NO_PLACE_ZONE);

            // coordinate converter maps (x,y) onto same physics pos
            boolean collision = ctrl.isInNoPlaceZone(
                    2 * PhysicsConfig.PIXELS_PER_METER,
                    (ctrl.simulationCanvas.getHeight() - 2 * PhysicsConfig.PIXELS_PER_METER),
                    PhysicsConfig.ZONE_SIZE * PhysicsConfig.PIXELS_PER_METER,
                    PhysicsConfig.ZONE_SIZE * PhysicsConfig.PIXELS_PER_METER
            );
            assertTrue(collision, "Mit NO_PLACE_ZONE und Überlappung muss true zurückkommen");
        }
    }


    @Test
    void findBodyAtPoint_returnsCorrectBodyOrNull() {
        Vec2 point = new Vec2(0, 0);
        // stub fixture testPoint only for body2
        when(body1.getFixtureList()).thenReturn(mock(org.jbox2d.dynamics.Fixture.class));
        when(body2.getFixtureList()).thenReturn(mock(org.jbox2d.dynamics.Fixture.class));
        // first returns false
        when(body1.getFixtureList().testPoint(point)).thenReturn(false);
        when(body2.getFixtureList().testPoint(point)).thenReturn(true);

        Body found = ctrl.findBodyAtPoint(point);
        assertSame(body2, found, "findBodyAtPoint muss body2 zurückgeben, wenn testPoint dort true ist");

        // none match
        when(body1.getFixtureList().testPoint(point)).thenReturn(false);
        when(body2.getFixtureList().testPoint(point)).thenReturn(false);
        assertNull(ctrl.findBodyAtPoint(point), "Wenn kein Body passt, muss findBodyAtPoint null liefern");
    }


}
