package mm.controller;

import javafx.scene.control.Button;
import mm.service.NavigationService;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.*;

public class SandboxControllerTest {


    /**
     * Tests the behavior of `toggleSimulation` in the `SandboxController` class
     * when the simulation starts.
     * <p>
     * This test verifies that:
     * 1. Calling `toggleSimulation` sets the `isSimulating` flag to `true`.
     * 2. The button text is updated to "Pause".
     */
    @Test
    void testToggleSimulationStartsSimulation() {
        // Arrange
        SandboxController sandboxController = new SandboxController();
        sandboxController.simulateButton = mock(Button.class);
        sandboxController.isSimulating = false;

        // Act
        sandboxController.toggleSimulation();

        // Assert
        assertTrue(sandboxController.isSimulating, "isSimulating should be true after toggleSimulation starts.");
        verify(sandboxController.simulateButton).setText("Pause");
    }

    /**
     * Tests the behavior of `toggleSimulation` in the `SandboxController` class
     * when the simulation is paused.
     * <p>
     * This test verifies that:
     * 1. Calling `toggleSimulation` sets the `isSimulating` flag to `false`.
     * 2. The button text is updated to "Simulate".
     */
    @Test
    void testToggleSimulationPausesSimulation() {
        // Arrange
        SandboxController sandboxController = new SandboxController();
        sandboxController.simulateButton = mock(Button.class);
        sandboxController.isSimulating = true;

        // Act
        sandboxController.toggleSimulation();

        // Assert
        assertFalse(sandboxController.isSimulating, "isSimulating should be false after toggleSimulation pauses.");
        verify(sandboxController.simulateButton).setText("Simulate");
    }

    /**
     * Tests the behavior of the `canUndo` method in the `SandboxController` class
     * when the `UndoRedoController` indicates that an undo operation is possible.
     * <p>
     * This test verifies that:
     * 1. The `UndoRedoController` mock is correctly set up to simulate that an undo
     * operation is possible by returning `true`.
     * 2. The `canUndo` method in `SandboxController` returns `true` when this condition is met.
     * <p>
     * The expected behavior is that the method returns `true`, signaling that an undo
     * operation can be performed when the `UndoRedoController` allows it.
     */
    @Test
    void testCanUndoWhenUndoPossible() {
        // Arrange
        SandboxController sandboxController = new SandboxController();
        UndoRedoController undoRedoControllerMock = mock(UndoRedoController.class);
        when(undoRedoControllerMock.canUndo()).thenReturn(true);
        sandboxController.undoRedoController = undoRedoControllerMock;

        // Act
        boolean result = sandboxController.canUndo();

        // Assert
        assertTrue(result, "canUndo should return true when UndoRedoController can undo.");
    }

    /**
     * Tests the behavior of the `canUndo` method in the `SandboxController` class
     * when the `UndoRedoController` indicates that an undo operation is not possible.
     * <p>
     * This test verifies that:
     * 1. The `UndoRedoController` mock is correctly set up to simulate that an undo
     * operation is not possible by returning `false`.
     * 2. The `canUndo` method in `SandboxController` returns `false` when this condition is met.
     * <p>
     * The expected behavior is that the method returns `false`, signaling that an undo
     * operation cannot be performed when the `UndoRedoController` does not allow it.
     */
    @Test
    void testCanUndoWhenUndoNotPossible() {
        // Arrange
        SandboxController sandboxController = new SandboxController();
        UndoRedoController undoRedoControllerMock = mock(UndoRedoController.class);
        when(undoRedoControllerMock.canUndo()).thenReturn(false);
        sandboxController.undoRedoController = undoRedoControllerMock;

        // Act
        boolean result = sandboxController.canUndo();

        // Assert
        assertFalse(result, "canUndo should return false when UndoRedoController cannot undo.");
    }

    /**
     * Tests the behavior of the `canRedo` method in the `SandboxController` class
     * when the `UndoRedoController` indicates that a redo operation is possible.
     *
     * This test verifies that:
     * 1. The `UndoRedoController` mock is correctly set up to simulate that a redo
     *    operation is possible by returning `true`.
     * 2. The `canRedo` method in `SandboxController` returns `true` when this condition is met.
     *
     * The expected behavior is that the method returns `true`, signaling that a redo
     * operation can be performed when the `UndoRedoController` allows it.
     */
    @Test
    void testCanRedoWhenRedoPossible() {
        // Arrange
        SandboxController sandboxController = new SandboxController();
        UndoRedoController undoRedoControllerMock = mock(UndoRedoController.class);
        when(undoRedoControllerMock.canRedo()).thenReturn(true);
        sandboxController.undoRedoController = undoRedoControllerMock;

        // Act
        boolean result = sandboxController.canRedo();

        // Assert
        assertTrue(result, "canRedo should return true when UndoRedoController can redo.");
    }

    /**
     * Tests the behavior of the `canRedo` method in the `SandboxController` class
     * when the `UndoRedoController` indicates that a redo operation is not possible.
     *
     * This test verifies that:
     * 1. The `UndoRedoController` mock is correctly set up to simulate that a redo
     *    operation is not possible by returning `false`.
     * 2. The `canRedo` method in `SandboxController` returns `false` when this condition is met.
     *
     * The expected behavior is that the method returns `false`, signaling that a redo
     * operation cannot be performed when the `UndoRedoController` does not allow it.
     */
    @Test
    void testCanRedoWhenRedoNotPossible() {
        // Arrange
        SandboxController sandboxController = new SandboxController();
        UndoRedoController undoRedoControllerMock = mock(UndoRedoController.class);
        when(undoRedoControllerMock.canRedo()).thenReturn(false);
        sandboxController.undoRedoController = undoRedoControllerMock;

        // Act
        boolean result = sandboxController.canRedo();

        // Assert
        assertFalse(result, "canRedo should return false when UndoRedoController cannot redo.");
    }

    /**
     * Tests the behavior of the `undo` method in the `SandboxController` class
     * when the `UndoRedoController` allows an undo operation.
     * <p>
     * This test verifies that:
     * 1. The `canUndo` method returns `true`.
     * 2. The `undo` method on `UndoRedoController` is invoked.
     */
    @Test
    void testUndoWhenUndoAvailable() {
        // Arrange
        SandboxController sandboxController = new SandboxController();
        UndoRedoController undoRedoControllerMock = mock(UndoRedoController.class);
        when(undoRedoControllerMock.canUndo()).thenReturn(true);
        sandboxController.undoRedoController = undoRedoControllerMock;

        // Act
        sandboxController.undo();

        // Assert
        verify(undoRedoControllerMock, times(1)).undo();
    }

    /**
     * Tests the behavior of the `redo` method in the `SandboxController` class
     * when the `UndoRedoController` allows a redo operation.
     * <p>
     * This test verifies that:
     * 1. The `canRedo` method returns `true`.
     * 2. The `redo` method on `UndoRedoController` is invoked.
     */
    @Test
    void testRedoWhenRedoAvailable() {
        // Arrange
        SandboxController sandboxController = new SandboxController();
        UndoRedoController undoRedoControllerMock = mock(UndoRedoController.class);
        when(undoRedoControllerMock.canRedo()).thenReturn(true);
        sandboxController.undoRedoController = undoRedoControllerMock;

        // Act
        sandboxController.redo();

        // Assert
        verify(undoRedoControllerMock, times(1)).redo();
    }

    /**
     * Tests the behavior of the `onBack` method in the `SandboxController` class.
     * <p>
     * This test verifies that:
     * 1. The `onBack` method calls the `showMenu` method on the `NavigationService`.
     * <p>
     * The expected behavior is that invoking `onBack` will navigate back to the menu by
     * interacting with the `NavigationService`.
     */
    @Test
    void testOnBackNavigatesToMenu() {
        // Arrange
        SandboxController sandboxController = new SandboxController();
        NavigationService navigationServiceMock = mock(NavigationService.class);
        sandboxController.setNavigationService(navigationServiceMock);

        // Act
        sandboxController.onBack();

        // Assert
        verify(navigationServiceMock, times(1)).showMenu();
    }

    /**
     * Tests the behavior of the `setNavigationService` method in the `SandboxController` class.
     * <p>
     * This test verifies that:
     * 1. The provided `NavigationService` instance is correctly assigned.
     * 2. The assigned instance can be used by other methods in `SandboxController`.
     */
    @Test
    void testSetNavigationService() {
        // Arrange
        SandboxController sandboxController = new SandboxController();
        NavigationService navigationServiceMock = mock(NavigationService.class);

        // Act
        sandboxController.setNavigationService(navigationServiceMock);

        // Assert
        // Verify that the `navigationService` field is correctly assigned by testing the `onBack` method.
        sandboxController.onBack();
        verify(navigationServiceMock, times(1)).showMenu();
    }
}