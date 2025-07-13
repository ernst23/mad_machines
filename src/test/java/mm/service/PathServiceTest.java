package mm.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

class PathServiceTest {

    private PathService svc;

    @BeforeEach
    void setUp() throws Exception {
        // Singleton-Instanz zurücksetzen
        Field instance = PathService.class.getDeclaredField("instance");
        instance.setAccessible(true);
        instance.set(null, null);

        svc = PathService.getInstance();
    }

    @Test
    void testSingletonInstance() {
        PathService first = PathService.getInstance();
        PathService second = PathService.getInstance();
        assertSame(first, second, "getInstance muss immer dieselbe Instanz zurückliefern");
    }

    @Test
    void testDefaultPackNumberIsOne() {
        assertEquals(1, svc.getCurrentPackNumber(), "Standard-TexturePack muss 1 sein");
    }

    @Test
    void testSwitchToNextPackTogglesBetweenOneAndTwo() {
        // 1 → 2
        svc.switchToNextPack();
        assertEquals(2, svc.getCurrentPackNumber(), "Nach erstem Wechsel muss Pack 2 sein");

        // 2 → 1
        svc.switchToNextPack();
        assertEquals(1, svc.getCurrentPackNumber(), "Nach zweitem Wechsel muss wieder Pack 1 sein");
    }

    @Test
    void testGetAssetPathFormatsCorrectly() {
        String asset = "foo.png";

        // bei Pack 1
        assertEquals("/assets/TexturePack1/foo.png", svc.getAssetPath(asset));

        // nach Wechsel zu Pack 2
        svc.switchToNextPack();
        assertEquals("/assets/TexturePack2/foo.png", svc.getAssetPath(asset));
    }
}
