package mm;

import mm.app.MadMachinesApp;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.times;

/**
 * Unit tests for the Main class.
 */
class MainTest {

    /**
     * main(args) must delegate to MadMachinesApp.main(args).
     */
    @Test
    void testMainDelegatesToApp() {
        String[] testArgs = {"a", "b"};
        try (MockedStatic<MadMachinesApp> mockApp = mockStatic(MadMachinesApp.class)) {
            Main.main(testArgs);
            mockApp.verify(() -> MadMachinesApp.main(testArgs), times(1));
        }
    }


}
