package mm.app;

import javafx.stage.Stage;
import mm.model.LevelProgress;
import mm.view.NavigationService;
import org.junit.jupiter.api.Test;
import org.mockito.MockedConstruction;
import org.mockito.MockedStatic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

/**
 * Unit tests for MadMachinesApp.
 */
class MadMachinesAppTest {

    /**
     * start(stage) must initialize LevelProgress, build NavigationService,
     * call showStartScreen, adjust stage sizing and resizability.
     */
    @Test
    void testStartConfiguresStageAndNavigation() throws Exception {
        // mock Stage
        Stage stage = mock(Stage.class);
        when(stage.getWidth()).thenReturn(800.0);
        when(stage.getHeight()).thenReturn(600.0);

        try (
                // stub LevelProgress.getInstance()
                MockedStatic<LevelProgress> lp = mockStatic(LevelProgress.class);
                // intercept NavigationService construction
                MockedConstruction<NavigationService> navCons = mockConstruction(NavigationService.class)
        ) {
            MadMachinesApp app = new MadMachinesApp();
            app.start(stage);

            // LevelProgress initialisiert?
            lp.verify(LevelProgress::getInstance, times(1));

            // NavigationService einmal gebaut und showStartScreen() aufgerufen
            assertEquals(1, navCons.constructed().size(),
                    "NavigationService muss genau einmal konstruiert werden");
            NavigationService navMock = navCons.constructed().get(0);
            verify(navMock, times(1)).showStartScreen();

            // Stage-Konfiguration
            verify(stage).setResizable(true);
            verify(stage).setTitle("Mad Machines!");
            verify(stage).sizeToScene();
            verify(stage).setMinWidth(800.0);
            verify(stage).setMinHeight(600.0);
            verify(stage).setResizable(false);
        }
    }

}