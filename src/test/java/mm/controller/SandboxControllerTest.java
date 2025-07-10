package mm.controller;
package mm.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Testet den SandboxController mit einer Mock-View.
 * Demonstriert, wie Controller ohne JavaFX-Abhängigkeiten getestet werden können.
 */
public class SandboxControllerTest {
    private SandboxController controller;
    private MockSimulationView mockView;

    @BeforeEach
    void setUp() {
        controller = new SandboxController();
        mockView = new MockSimulationView();
        controller.setView(mockView);

        // Die Controller-Initialisierung erfolgt normalerweise in der View
        // Hier müssen wir sie manuell aufrufen, aber ohne UI-Elemente
    }

    @Test
    void testToggleSimulationStartsSimulation() {
        // Anfangszustand prüfen
        assertFalse(controller.isSimulating());

        // Simulation starten
        controller.toggleSimulation();

        // Zustand nach dem Starten prüfen
        assertTrue(controller.isSimulating(), "isSimulating sollte nach dem Start true sein");
        assertEquals("Pause", mockView.getSimulationButtonText(), "Button-Text sollte 'Pause' sein");
        assertFalse(mockView.isControlsEnabled(), "Controls sollten deaktiviert sein");
    }

    @Test
    void testToggleSimulationStopsSimulation() {
        // Simulation starten
        controller.toggleSimulation();
        assertTrue(controller.isSimulating());

        // Simulation stoppen
        controller.toggleSimulation();

        // Zustand nach dem Stoppen prüfen
        assertFalse(controller.isSimulating(), "isSimulating sollte nach dem Stopp false sein");
        assertEquals("Simulate", mockView.getSimulationButtonText(), "Button-Text sollte 'Simulate' sein");
        assertTrue(mockView.isControlsEnabled(), "Controls sollten aktiviert sein");
    }
}
import javafx.scene.control.Button;
import mm.TestBase;
import mm.service.NavigationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

public class SandboxControllerTest extends TestBase {

    private SandboxController controller;

    @BeforeEach
    void setUp() {
        controller = new SandboxController();
        // Simulate-Button als echte Instanz
        Button btn = new Button();
        controller.setSimulateButton(btn);
    }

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
        // initially false
        assertFalse(controller.isSimulating());

        controller.toggleSimulation();

        assertTrue(controller.isSimulating(), "isSimulating should be true after start");
        assertEquals("Pause", controller.simulateButton.getText());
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
        // erstes Toggle auf „start“
        controller.toggleSimulation();
        // jetzt ist isSimulating == true
        controller.toggleSimulation();

        assertFalse(controller.isSimulating(), "isSimulating should be false after pause");
        assertEquals("Simulate", controller.simulateButton.getText());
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
        UndoRedoController ur = mock(UndoRedoController.class);
        when(ur.canUndo()).thenReturn(true);
        controller.setUndoRedoController(ur);

        assertTrue(controller.canUndo());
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
        UndoRedoController ur = mock(UndoRedoController.class);
        when(ur.canUndo()).thenReturn(false);
        controller.setUndoRedoController(ur);

        assertFalse(controller.canUndo());
    }


    /**
     * Tests the behavior of the `canRedo` method in the `SandboxController` class
     * when the `UndoRedoController` indicates that a redo operation is possible.
     * <p>
     * This test verifies that:
     * 1. The `UndoRedoController` mock is correctly set up to simulate that a redo
     * operation is possible by returning `true`.
     * 2. The `canRedo` method in `SandboxController` returns `true` when this condition is met.
     * <p>
     * The expected behavior is that the method returns `true`, signaling that a redo
     * operation can be performed when the `UndoRedoController` allows it.
     */
    @Test
    void testCanRedoWhenRedoPossible() {
        UndoRedoController ur = mock(UndoRedoController.class);
        when(ur.canRedo()).thenReturn(true);
        controller.setUndoRedoController(ur);

        assertTrue(controller.canRedo());
    }

    /**
     * Tests the behavior of the `canRedo` method in the `SandboxController` class
     * when the `UndoRedoController` indicates that a redo operation is not possible.
     * <p>
     * This test verifies that:
     * 1. The `UndoRedoController` mock is correctly set up to simulate that a redo
     * operation is not possible by returning `false`.
     * 2. The `canRedo` method in `SandboxController` returns `false` when this condition is met.
     * <p>
     * The expected behavior is that the method returns `false`, signaling that a redo
     * operation cannot be performed when the `UndoRedoController` does not allow it.
     */
    @Test
    void testCanRedoWhenRedoNotPossible() {
        UndoRedoController ur = mock(UndoRedoController.class);
        when(ur.canRedo()).thenReturn(false);
        controller.setUndoRedoController(ur);

        assertFalse(controller.canRedo());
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
        UndoRedoController ur = mock(UndoRedoController.class);
        when(ur.canUndo()).thenReturn(true);
        controller.setUndoRedoController(ur);

        controller.undo();
        verify(ur, times(1)).undo();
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
        UndoRedoController ur = mock(UndoRedoController.class);
        when(ur.canRedo()).thenReturn(true);
        controller.setUndoRedoController(ur);

        controller.redo();
        verify(ur, times(1)).redo();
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
        NavigationService nav = mock(NavigationService.class);
        controller.setNavigationService(nav);

        controller.onBack();
        verify(nav, times(1)).showMenu();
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
        NavigationService nav = mock(NavigationService.class);
        controller.setNavigationService(nav);

        controller.onBack();
        verify(nav, times(1)).showMenu();
    }
}