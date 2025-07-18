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

/**
 * Unit tests for the DragAndDropController class.
 * This test class verifies the behavior and functionality of DragAndDropController
 * in various scenarios including setup of drag detection, handling of drag-and-drop events,
 * and enabling/disabling deletion mode.
 */
class DragAndDropControllerTest {

    private DragAndDropController noSim;
    private DragAndDropController withSim;
    private SimulationController simController;

    /**
     * Initializes the JavaFX toolkit to enable testing of JavaFX components.
     * This method is annotated with {@code @BeforeAll} to ensure that the JavaFX platform
     * is initialized once before any tests in the test class are executed.
     * <p>
     * If the JavaFX toolkit is already initialized, an {@code IllegalStateException}
     * is caught and ignored, allowing the tests to proceed without re-initialization.
     */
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

    /**
     * Sets up the testing environment before each test method execution in the
     * DragAndDropControllerTest class.
     * <p>
     * This method initializes instances of DragAndDropController with and without
     * a mocked SimulationController. It ensures that the test cases have the
     * necessary objects in place for testing controller functionality, including
     * the mocked dependencies.
     * <p>
     * This method is executed before each test case due to the {@code @BeforeEach}
     * annotation.
     */
    @BeforeEach
    void setUp() {
        noSim = new DragAndDropController();
        simController = mock(SimulationController.class);
        withSim = new DragAndDropController(simController);
    }

    /**
     * Verifies the behavior of the {@code makeDraggable} method when invoked on an immutable body.
     * <p>
     * This test ensures that no drag-related event handlers are set on the {@link TransparentOverlay}
     * instance when the associated body is immutable. The method mocks the {@code isMutable} check to
     * return {@code false} and verifies that no handlers, such as drag detection or drag events,
     * are installed on the overlay.
     * <p>
     * Test Steps:
     * 1. Mock a {@link Body} instance and configure the {@link PhysicsFactory#isMutable} method to return false.
     * 2. Create a spy instance of {@link TransparentOverlay} linked to the mocked body.
     * 3. Invoke the {@code makeDraggable} method with the overlay and body.
     * 4. Verify that no drag event handlers (drag detected, drag over, drag done) are set on the overlay.
     */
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


    /**
     * Verifies that the {@code setupDragDetection} method in the class under test correctly installs
     * a drag detection handler on a provided {@code ListCell}.
     * <p>
     * This test ensures that the {@code setOnDragDetected} method of the {@code ListCell} parameter
     * is invoked with a non-null {@code EventHandler}, thus preparing the cell for drag detection functionality.
     * <p>
     * Assertions:
     * - Confirms that the {@code setOnDragDetected} method is called once on the {@code ListCell} instance
     * with any appropriate {@code EventHandler}.
     */
    @Test
    void setupDragDetection_installsHandler() {
        ListCell<ItemType> cell = spy(new ListCell<ItemType>() {
        });
        noSim.setupDragDetection(cell);
        verify(cell).setOnDragDetected(any(EventHandler.class));
    }

    /**
     * Tests the {@code handleDragDropped} method of the {@link DragAndDropController}
     * to ensure correct delegation of drag-drop events to the {@link SimulationController}.
     * <p>
     * Specifically, this test verifies that when a drag-drop event originates from a
     * {@link TransparentOverlay} and the simulation is not currently running, the
     * {@code handleObjectDrop} method of the {@link SimulationController} is invoked with
     * the appropriate parameters.
     * <p>
     * Test Steps:
     * 1. Mocks a {@link TransparentOverlay} and {@link DragEvent}.
     * 2. Configures the {@link DragEvent#getGestureSource} to return the mocked overlay.
     * 3. Ensures {@link SimulationController#isSimulating} returns false.
     * 4. Invokes the {@code handleDragDropped} method with the mocked event.
     * 5. Verifies that {@link SimulationController#isSimulating} and
     * {@link SimulationController#handleObjectDrop} are called in proper sequence.
     * 6. Ensures no further unintended interactions occur with the {@link SimulationController}.
     */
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

    /**
     * Tests the functionality of the `handleDragDropped` method in the inventory context, ensuring
     * the behavior is correctly delegated to the simulation controller.
     * <p>
     * This test case validates the following:
     * - The drag source is correctly identified as a Node rather than a TransparentOverlay.
     * - The DragEvent and Dragboard behave as expected during the drag-and-drop operation.
     * - The simulation controller correctly handles inventory drop events when the simulation is not active.
     * - No additional, unintended interactions occur with the simulation controller.
     * <p>
     * Preconditions:
     * - The method `handleDragDropped` is invoked with a valid DragEvent.
     * - The DragEvent is properly mocked to simulate the drag-and-drop scenario.
     * <p>
     * Expected Behavior:
     * - The `isSimulating` method of the simulation controller is called to check if a simulation is active.
     * - The `handleInventoryDrop` method of the simulation controller is invoked to process the inventory drop event.
     * - No additional interactions with the simulation controller occur beyond the specified methods.
     */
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

    /**
     * Verifies that during a drag-and-drop operation, when the simulation is active,
     * only the simulation state check method is called on the simulation controller.
     * Ensures no additional methods are invoked on the simulation controller.
     * <p>
     * Test scenario:
     * - A drag event is mocked.
     * - The simulation controller is set to return true for the simulating state.
     * - The `handleDragDropped` method is called with the drag event.
     * - Validates that only `isSimulating()` is called on the simulation controller and
     * no other interactions occur.
     */
    @Test
    void handleDragDropped_whileSimulating_onlyChecksSimulating() {
        DragEvent event = mock(DragEvent.class);
        when(simController.isSimulating()).thenReturn(true);

        withSim.handleDragDropped(event);

        // nur isSimulating() aufrufen, sonst gar nichts
        verify(simController).isSimulating();
        verifyNoMoreInteractions(simController);
    }

    /**
     * Tests the getter and setter methods for the deletion mode property.
     * <p>
     * This test verifies the behavior of isDeletionMode() and setDeletionMode(boolean)
     * by ensuring that:
     * - The initial value of deletion mode is correctly retrieved.
     * - Setting the deletion mode to false does not change its state unexpectedly.
     * - Repeated calls to setDeletionMode with the same value maintain consistency.
     */
    @Test
    void deletionMode_getterSetter() {
        assertFalse(noSim.isDeletionMode());
        noSim.setDeletionMode(false);
        assertFalse(noSim.isDeletionMode());
        noSim.setDeletionMode(false);
        assertFalse(noSim.isDeletionMode());
    }
}
