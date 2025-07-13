package mm.controller;

import javafx.application.Platform;
import javafx.event.EventHandler;
import javafx.scene.control.ListCell;
import javafx.scene.input.DragEvent;
import javafx.scene.input.Dragboard;
import javafx.scene.layout.Pane;
import mm.model.ItemType;
import mm.service.PhysicsFactory;
import mm.view.renderer.TransparentOverlay;
import org.jbox2d.dynamics.Body;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.*;

class DragAndDropControllerTest {

    private DragAndDropController noSim;
    private DragAndDropController withSim;
    private SimulationController simController;

    @BeforeAll
    static void initJavaFx() {
        try {
            // Initialisiert JavaFX Toolkit
            Platform.startup(() -> {
            });
        } catch (IllegalStateException ignored) {
            // schon initialisiert
        }
    }

    @BeforeEach
    void setUp() {
        noSim = new DragAndDropController();
        simController = mock(SimulationController.class);
        withSim = new DragAndDropController(simController);
    }

    @Test
    void makeDraggable_immutable_doesNothing() {
        Body body = mock(Body.class);
        when(PhysicsFactory.isMutable(body)).thenReturn(false);

        TransparentOverlay overlay = spy(new TransparentOverlay(body, 10, 10));
        noSim.makeDraggable(overlay, body);

        // Keine Handler gesetzt
        verify(overlay, never()).setOnDragDetected(any());
        verify(overlay, never()).setOnDragOver(any());
        verify(overlay, never()).setOnDragDone(any());
    }


    @Test
    void setupDragDetection_installsHandler() {
        ListCell<ItemType> cell = spy(new ListCell<ItemType>() {
        });
        noSim.setupDragDetection(cell);
        verify(cell).setOnDragDetected(any(EventHandler.class));
    }

    @Test
    void handleDragDropped_overlay_delegatesToSim() {
        TransparentOverlay overlay = mock(TransparentOverlay.class);
        DragEvent event = mock(DragEvent.class);
        when(event.getGestureSource()).thenReturn(overlay);
        when(simController.isSimulating()).thenReturn(false);

        withSim.handleDragDropped(event);

        // nur isSimulating() + handleObjectDrop(...)
        verify(simController).isSimulating();
        verify(simController).handleObjectDrop(overlay, event);
        verifyNoMoreInteractions(simController);
    }

    @Test
    void handleDragDropped_inventory_delegatesToSim() {
        // Quelle ist ein Node, kein TransparentOverlay
        Pane source = new Pane();
        Dragboard db = mock(Dragboard.class);
        DragEvent event = mock(DragEvent.class);
        when(event.getGestureSource()).thenReturn(source);
        when(event.getDragboard()).thenReturn(db);
        when(db.hasString()).thenReturn(true);
        when(simController.isSimulating()).thenReturn(false);

        withSim.handleDragDropped(event);

        verify(simController).isSimulating();
        verify(simController).handleInventoryDrop(event);
        verifyNoMoreInteractions(simController);
    }

    @Test
    void handleDragDropped_whileSimulating_onlyChecksSimulating() {
        DragEvent event = mock(DragEvent.class);
        when(simController.isSimulating()).thenReturn(true);

        withSim.handleDragDropped(event);

        // nur isSimulating() aufrufen, sonst gar nichts
        verify(simController).isSimulating();
        verifyNoMoreInteractions(simController);
    }

    @Test
    void deletionMode_getterSetter() {
        assertFalse(noSim.isDeletionMode());
        noSim.setDeletionMode(false);
        assertFalse(noSim.isDeletionMode());
        noSim.setDeletionMode(false);
        assertFalse(noSim.isDeletionMode());
    }
}
