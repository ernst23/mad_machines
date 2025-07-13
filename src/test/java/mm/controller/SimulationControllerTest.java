package mm.controller;

import javafx.animation.AnimationTimer;
import javafx.scene.canvas.Canvas;
import javafx.scene.input.DragEvent;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Pane;
import mm.view.SimulationView;
import mm.view.renderer.TransparentOverlay;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SimulationControllerTest {

    private SimulationController ctrl;
    private SimulationView view;
    private DragAndDropController dragDropMgr;
    private AnimationTimer gameLoop;

    @BeforeEach
    void setUp() {
        // anonymen Test‐Controller, der die abstrakten Methoden stubt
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
        dragDropMgr = mock(DragAndDropController.class);
        gameLoop = mock(AnimationTimer.class);

        // View und Drag‐&‐Drop einhängen, GameLoop setzen
        ctrl.setView(view);
        ctrl.dragDropManager = dragDropMgr;
        ctrl.gameLoop = gameLoop;
    }

    @Test
    void handleDragOver_delegatesToDragDropManager() {
        DragEvent evt = mock(DragEvent.class);
        ctrl.handleDragOver(evt);
        verify(dragDropMgr).handleDragOver(evt);
    }

    @Test
    void handleDragDropped_delegatesToDragDropManager() {
        DragEvent evt = mock(DragEvent.class);
        ctrl.handleDragDropped(evt);
        verify(dragDropMgr).handleDragDropped(evt);
    }

    @Test
    void toggleDeletionMode_togglesFlagAndNotifiesView() {
        // erst false → nach Aufruf true
        when(dragDropMgr.isDeletionMode()).thenReturn(false);
        ctrl.toggleDeletionMode();
        verify(dragDropMgr).setDeletionMode(true);
        verify(view).setDeletionModeToggle(true);

        // wenn wir nochmal aufrufen (jetzt isDeletionMode() noch false stubt), setzen wir wieder true
        clearInvocations(dragDropMgr, view);
        ctrl.toggleDeletionMode();
        verify(dragDropMgr).setDeletionMode(true);
        verify(view).setDeletionModeToggle(true);
    }

    @Test
    void toggleSimulation_startsAndStopsLoopAndUpdatesView() {
        // erstmal starten
        assertFalse(ctrl.isSimulating());
        ctrl.toggleSimulation();
        assertTrue(ctrl.isSimulating());
        verify(gameLoop).start();
        verify(view).updateSimulationButtonText("Stop Simulation");
        verify(view).setControlsEnabled(false);

        clearInvocations(gameLoop, view);

        // dann stoppen
        ctrl.toggleSimulation();
        assertFalse(ctrl.isSimulating());
        verify(gameLoop).stop();
        verify(view).updateSimulationButtonText("Stop Simulation");
        verify(view).setControlsEnabled(true);
    }

    @Test
    void initializeEditorControls_resetsButtons() {
        ctrl.initializeEditorControls();
        verify(view).updateUndoRedoButtons(false, false);
        verify(view).setDeletionModeToggle(false);
    }

    @Test
    void setView_initializesCanvasAndDragLayerReferences() {
        // neues View‐Mock mit eigenen Canvas/Pane
        SimulationView v2 = mock(SimulationView.class);
        Canvas fakeCanvas = mock(Canvas.class);
        Pane fakeLayer = mock(Pane.class);
        when(v2.getSimulationCanvas()).thenReturn(fakeCanvas);
        when(v2.getDragLayer()).thenReturn(fakeLayer);

        ctrl.setView(v2);

        // wir sind in mm.controller, dürfen also protected Felder lesen
        assertSame(fakeCanvas, ctrl.simulationCanvas);
        assertSame(fakeLayer, ctrl.dragLayer);
    }
}
