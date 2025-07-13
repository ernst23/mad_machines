package mm.controller;

import javafx.animation.AnimationTimer;
import javafx.scene.input.DragEvent;
import javafx.scene.input.Dragboard;
import mm.model.Item;
import mm.model.ItemType;
import mm.model.Level;
import mm.service.LevelService;
import mm.view.InventoryView;
import mm.view.NavigationService;
import mm.view.SimulationView;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.lang.reflect.Field;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.Mockito.*;

class LevelControllerTest {

    @InjectMocks
    private LevelController controller;
    @Mock
    private LevelService levelService;
    @Mock
    private InventoryController inventoryController;
    @Mock
    private NavigationService navigationService;
    @Mock
    private SimulationView view;
    @Mock
    private InventoryView inventoryView;
    @Mock
    private UndoRedoController undoRedoController;
    @Mock
    private AnimationTimer gameLoop;

    @BeforeEach
    void setUp() throws Exception {
        MockitoAnnotations.openMocks(this);
        controller = spy(new LevelController());
        setField("levelService", levelService);
        setField("navigationService", navigationService);
        setField("undoRedoController", undoRedoController, LevelController.class.getSuperclass());
        setField("gameLoop", gameLoop, LevelController.class.getSuperclass());
        controller.setView(view);
        controller.setInventoryView(inventoryView);
        setField("inventoryController", inventoryController);
        doNothing().when(controller).startLevelSimulation();
        doNothing().when(controller).stopLevelSimulation();
        // Prevent UI actions in updateUIAfterUndoRedo causing NPE
        doNothing().when(controller).updateUIAfterUndoRedo();
    }

    private void setField(String name, Object value) throws Exception {
        setField(name, value, LevelController.class);
    }

    private void setField(String name, Object value, Class<?> clazz) throws Exception {
        Field f = clazz.getDeclaredField(name);
        f.setAccessible(true);
        f.set(controller, value);
    }

    /**
     * Tests that NavigationService is set on both controller and winConditionChecker.
     */
    @Test
    void testSetNavigationService() throws Exception {
        Object wcc = mock(WinConditionChecker.class);
        setField("winConditionChecker", wcc);
        controller.setNavigationService(navigationService);
        verify((WinConditionChecker) wcc).setNavigationService(navigationService);
    }

    /**
     * Tests loading a level updates state and initializes inventory.
     */
    @Test
    void testLoadLevel() throws Exception {
        Level lvl = new Level("lvl1");
        Item allowed = new Item(ItemType.BOX, 0, 0, 0, null);
        allowed.setAmount(3);
        lvl.setAllowedItems(Collections.singletonList(allowed));
        when(levelService.loadLevel("lvl1")).thenReturn(lvl);

        controller.loadLevel("lvl1");

        assertEquals("lvl1", controller.getCurrentLevelName());
        verify(inventoryController).initializeAllowedItemsList(lvl.getAllowedItems());
        verify(view).setDeletionModeToggle(false);
    }

    /**
     * Tests handleInventoryDrop when dragboard has no string.
     */
    @Test
    void testHandleInventoryDropInvalid() {
        DragEvent evt = mock(DragEvent.class);
        Dragboard db = mock(Dragboard.class);
        when(evt.getDragboard()).thenReturn(db);
        when(db.hasString()).thenReturn(false);

        controller.handleInventoryDrop(evt);
        verify(evt, never()).setDropCompleted(true);
    }

    /**
     * Tests handleInventoryDrop with valid item type BOX.
     */
    @Test
    void testHandleInventoryDropValid() {
        DragEvent evt = mock(DragEvent.class);
        Dragboard db = mock(Dragboard.class);
        when(evt.getDragboard()).thenReturn(db);
        when(db.hasString()).thenReturn(true);
        when(db.getString()).thenReturn("BOX");
        doNothing().when(controller).placeItem(any(ItemType.class), anyDouble(), anyDouble());

        controller.handleInventoryDrop(evt);
        verify(controller).placeItem(ItemType.BOX, evt.getX(), evt.getY());
        verify(evt).setDropCompleted(true);
    }

    /**
     * Tests undo and redo delegation with UI update stubbed.
     */
    @Test
    void testUndoRedo() {
        when(undoRedoController.canUndo()).thenReturn(true);
        controller.undo();
        verify(undoRedoController).undo();
        verify(controller).updateUIAfterUndoRedo();

        when(undoRedoController.canRedo()).thenReturn(true);
        controller.redo();
        verify(undoRedoController).redo();
        verify(controller, times(2)).updateUIAfterUndoRedo();
    }

    /**
     * Tests toggleSimulation starts and stops simulation correctly.
     */
    @Test
    void testToggleSimulation() {
        // start
        controller.toggleSimulation();
        verify(gameLoop).start();
        verify(view).updateSimulationButtonText("Simulation läuft...");
        verify(view).setSimulateButtonEnabled(false);
        verify(view).setControlsEnabled(false);
        verify(controller).startLevelSimulation();

        // stop
        controller.toggleSimulation();
        verify(gameLoop).stop();
        verify(view).updateSimulationButtonText("Simulate");
        verify(view).setSimulateButtonEnabled(true);
        verify(view).setControlsEnabled(true);
        verify(controller).stopLevelSimulation();
    }
}
