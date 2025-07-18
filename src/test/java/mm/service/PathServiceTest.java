package mm.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

/**
 * Unit tests for the PathService class, which verifies correct functionality
 * of texture pack management and asset path generation.
 */
class PathServiceTest {

    private PathService svc;

    /**
     * Sets up the test environment before each test method is executed.
     * <p>
     * This method ensures that the singleton instance of the PathService class
     * is reset to its initial state by setting the `instance` field of the
     * PathService class to null. Afterwards, it initializes a new instance of the
     * singleton by calling the `getInstance` method. This setup ensures a consistent
     * and isolated test environment for each test case.
     *
     * @throws Exception if there is an issue accessing or modifying the `instance` field
     *                   of the PathService class using reflection
     */
    @BeforeEach
    void setUp() throws Exception {
        // Singleton-Instanz zurücksetzen
        Field instance = PathService.class.getDeclaredField("instance");
        instance.setAccessible(true);
        instance.set(null, null);

        svc = PathService.getInstance();
    }

    /**
     * Verifies that the `getInstance` method of the `PathService` class always returns
     * the same instance, ensuring the singleton property of the class is maintained.
     * <p>
     * The test retrieves two instances of `PathService` using the `getInstance` method
     * and asserts that they are the same object reference.
     * <p>
     * A failure in this test would indicate that the singleton pattern is not properly
     * implemented, as multiple instances of `PathService` would be created.
     */
    @Test
    void testSingletonInstance() {
        PathService first = PathService.getInstance();
        PathService second = PathService.getInstance();
        assertSame(first, second, "getInstance muss immer dieselbe Instanz zurückliefern");
    }

    /**
     * Tests that the default texture pack number is correctly set to 1 in the PathService.
     * <p>
     * This test ensures that the initial state of the PathService starts with the
     * standard texture pack number (1). It verifies the behavior of the
     * getCurrentPackNumber method when no pack-switching actions have occurred.
     */
    @Test
    void testDefaultPackNumberIsOne() {
        assertEquals(1, svc.getCurrentPackNumber(), "Standard-TexturePack muss 1 sein");
    }

    /**
     * Tests that switching to the next pack alternates between texture pack 1 and texture pack 2.
     * <p>
     * This test verifies the behavior of the `switchToNextPack` method in toggling the current
     * texture pack number. It asserts that the first call to `switchToNextPack` changes the
     * texture pack from 1 to 2, and the second call changes it back from 2 to 1. This ensures
     * that the toggle functionality correctly cycles between the two predefined texture packs.
     */
    @Test
    void testSwitchToNextPackTogglesBetweenOneAndTwo() {
        // 1 → 2
        svc.switchToNextPack();
        assertEquals(2, svc.getCurrentPackNumber(), "Nach erstem Wechsel muss Pack 2 sein");

        // 2 → 1
        svc.switchToNextPack();
        assertEquals(1, svc.getCurrentPackNumber(), "Nach zweitem Wechsel muss wieder Pack 1 sein");
    }

    /**
     * Tests the format and correctness of the file path generated for an asset
     * based on the current texture pack.
     * <p>
     * This method first verifies that the `getAssetPath` function correctly
     * formats the path for an asset when using the initial texture pack (1).
     * After switching to the next texture pack (2) using the `switchToNextPack` method,
     * the test ensures that the path formatting updates accordingly to reflect the correct pack.
     * <p>
     * The test asserts the following behaviors:
     * - For the initial texture pack number (1), the file path for a given asset is
     * properly formatted as `/assets/TexturePack1/assetName`.
     * - After switching to texture pack 2, the file path for the same asset is
     * correctly updated to `/assets/TexturePack2/assetName`.
     * <p>
     * Failing this test may indicate an issue with the implementation of the
     * `getAssetPath` or `switchToNextPack` methods in accurately reflecting
     * changes to the texture pack number in the generated asset path.
     */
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
