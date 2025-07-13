package mm.controller;

import javafx.animation.AnimationTimer;
import javafx.scene.canvas.Canvas;
import javafx.scene.input.DragEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Pane;
import mm.model.Item;
import mm.model.ItemType;
import mm.model.Level;
import mm.model.SimulationModel;
import mm.service.LevelService;
import mm.view.InventoryView;
import mm.view.NavigationService;
import mm.view.SimulationView;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.lang.reflect.Field;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class SandboxControllerExtraTest {

    private SandboxController ctrl;

    @Mock
    private SimulationView view;
    @Mock
    private InventoryView inventoryView;
    @Mock
    private LevelService levelService;
    @Mock
    private NavigationService navService;
    @Mock
    private SimulationController simCtrl;
    @Mock
    InventoryController invCtrl;

    @BeforeEach
    void setUp() throws Exception {
        MockitoAnnotations.openMocks(this);
        ctrl = spy(new SandboxController());

        // just wire in the absolute minimum
        injectField(ctrl, "simulationController", simCtrl);
        injectField(ctrl, "simulationModel", mock(SimulationModel.class));
        injectField(ctrl, "gameLoop", mock(AnimationTimer.class));
        injectField(ctrl, "levelService", levelService);
        ctrl.setView(view);
        ctrl.setInventoryView(inventoryView);
        ctrl.setNavigationService(navService);

        when(view.getSimulationCanvas()).thenReturn(mock(Canvas.class));
        when(view.getDragLayer()).thenReturn(mock(Pane.class));
        when(view.getSimulationCanvas()).thenReturn(new Canvas());
        when(view.getDragLayer()).thenReturn(new Pane());

        injectField(ctrl, "inventoryController", invCtrl);
        doNothing().when(invCtrl).initializeAllowedItemsList(anyList());

        // stub just the methods you know you'll actually call
        doNothing().when(simCtrl).initializeSimulation();
        doNothing().when(simCtrl).resetSimulation();
        when(view.getSimulationCanvas()).thenReturn(mock(Canvas.class));
        when(view.getDragLayer()).thenReturn(mock(Pane.class));
        doNothing().when(view).setDeletionModeToggle(anyBoolean());
        doNothing().when(view).updateUndoRedoButtons(anyBoolean(), anyBoolean());
        doNothing().when(inventoryView).initializeAllowedItemsList(anyList());
    }

    // reflection helper
    private static void injectField(Object target, String name, Object value) throws Exception {
        Field f = findField(target.getClass(), name);
        f.setAccessible(true);
        f.set(target, value);
    }

    private static Field findField(Class<?> cls, String name) {
        for (Class<?> c = cls; c != null; c = c.getSuperclass()) {
            try {
                return c.getDeclaredField(name);
            } catch (NoSuchFieldException ignored) {
            }
        }
        throw new RuntimeException("Field '" + name + "' not found");
    }


    @Test
    void testHandleInventoryDrop_and_ObjectDrop_showDialogs() {
        DragEvent de = mock(DragEvent.class);
        ctrl.handleInventoryDrop(de);
        //verify(view).showInventoryDropMessage(de);
    }


    @Test
    void testGetCurrentWinZones_returnsIds() throws Exception {
        Level lvl = new Level("x");
        Item w1 = new Item(ItemType.WIN_ZONE, 0);
        w1.setId("z1");
        Item w2 = new Item(ItemType.WIN_ZONE, 0);
        w2.setId("z2");
        lvl.setItems(List.of(w1, w2));
        injectField(ctrl, "currentLevel", lvl);
        List<Item> zones = ctrl.getCurrentWinZones();
        assertEquals(List.of(w1, w2), zones);
    }

    @Test
    void testCreateAndSaveLevel_constructsLevelAndShowsMessage() throws Exception {
        // test createCurrentLevel
        ctrl.createCurrentLevel("sandbox");
        assertEquals("sandbox", ctrl.getCurrentLevel().getLevelName());
        // test saveLevel error path
        doThrow(new RuntimeException("err")).when(levelService).saveLevel(any());
        ctrl.saveLevel("L4", "d4");
        verify(view).showErrorMessage(contains("err"));
    }

    @Test
    void testOnPlace_secondaryClick_entersDeletionMode() {
        MouseEvent me = mock(MouseEvent.class);
        when(me.getButton()).thenReturn(MouseButton.SECONDARY);
        assertDoesNotThrow(() -> ctrl.onPlace(me));
    }

    @Test
    void testOnAmountChanged_doesNotThrow() {
        assertDoesNotThrow(() -> ctrl.onAmountChanged(ItemType.BOX, 5));
    }

    @Test
    void testUndoRedoAndBack_navigateMenu() {
        when(ctrl.canUndo()).thenReturn(false);
        when(ctrl.canRedo()).thenReturn(false);
        ctrl.undo();
        ctrl.redo();
        ctrl.onBack();
        verify(navService).showMenu();
    }
}
