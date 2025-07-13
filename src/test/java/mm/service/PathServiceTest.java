package mm.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PathServiceTest {

    /**
     * Sets up the test environment by resetting the state of the PathService singleton instance.
     * This method is executed before each test in the PathServiceTest class. It ensures that the
     * PathService instance is returned to its default state by invoking the `reset` method, which
     * reinitialized the current texture pack number to its default value. This setup ensures that
     * each test starts with a consistent and clean state.
     */
    @BeforeEach
    void setup() {
        PathService.getInstance().reset();
    }


    /**
     * Tests whether the `getInstance` method of the `PathService` class consistently returns the same singleton instance.
     * This test ensures the singleton nature of the `PathService` class by asserting that:
     * - The `getInstance` method does not return a null value.
     * - Multiple calls to the `getInstance` method return the same instance.
     */
    @Test
    void testGetInstanceReturnsSameInstance() {
        PathService instance1 = PathService.getInstance();
        PathService instance2 = PathService.getInstance();

        assertNotNull(instance1, "The getInstance method should not return null.");
        assertSame(instance1, instance2, "The getInstance method should return the same instance.");
    }

    /**
     * Verifies that the initial texture pack number returned by the PathService is set to its default value of 1.
     * This test ensures that the state of the `PathService` instance is properly initialized.
     * The test:
     * - Retrieves the singleton instance of `PathService`.
     * - Asserts that the initial texture pack number is 1 using the `getCurrentPackNumber` method.
     * - Logs the initial pack number for reference.
     * Expected behavior:
     * - The `getCurrentPackNumber` method must return 1 immediately upon initialization.
     */
    @Test
    void testInitialPackNumber() {
        PathService pathService = PathService.getInstance();
        System.out.println("Initial pack number: " + pathService.getCurrentPackNumber());

        assertEquals(1, pathService.getCurrentPackNumber(), "The initial pack number should be 1.");
    }

    /**
     * Tests the functionality of switching to the next texture pack in the `PathService` class.
     * This test validates the behavior of the `switchToNextPack` method by ensuring the following:
     * - The initial texture pack number is retrieved and logged.
     * - After calling `switchToNextPack`, the texture pack number increments to 2.
     * - After calling `switchToNextPack` again, the texture pack number wraps back to 1.
     * Assertions are made to confirm the correct updates to the current texture pack
     * number after each invocation of `switchToNextPack`.
     */
    @Test
    void testSwitchToNextPack() {
        PathService pathService = PathService.getInstance();
        System.out.println("Initial pack number: " + pathService.getCurrentPackNumber());

        pathService.switchToNextPack();
        assertEquals(2, pathService.getCurrentPackNumber(), "Switching to the next pack should update the pack number to 2.");

        pathService.switchToNextPack();
        assertEquals(1, pathService.getCurrentPackNumber(), "Switching to the next pack again should update the pack number back to 1.");
    }

    /**
     * Tests the behavior of switching texture packs multiple times in the `PathService` class.
     * This method validates that the texture pack number follows a predictable sequence
     * (1 -> 2 -> 1 -> 2 -> ...), regardless of how many times the `switchToNextPack` method is invoked.
     */
    @Test
    void testSwitchToNextPackMultipleTimes() {
        PathService pathService = PathService.getInstance();

        pathService.switchToNextPack();
        assertEquals(2, pathService.getCurrentPackNumber(), "First switch should update the pack number to 2.");

        pathService.switchToNextPack();
        assertEquals(1, pathService.getCurrentPackNumber(), "Second switch should update the pack number back to 1.");

        pathService.switchToNextPack();
        assertEquals(2, pathService.getCurrentPackNumber(), "Third switch should update the pack number to 2 again.");
    }

    /**
     * Tests the behavior of switching texture packs starting from a custom texture pack number.
     * Verifies that if the pack number is manually set to 2, switching resets it to the expected sequence.
     */
    @Test
    void testSwitchToNextPackFromCustomPack() {
        PathService pathService = PathService.getInstance();

        pathService.switchToNextPack(); // Switch to pack 2.
        assertEquals(2, pathService.getCurrentPackNumber(), "Pack number should be 2 after the first switch.");

        pathService.reset(); // Reset to the initial pack (1).
        assertEquals(1, pathService.getCurrentPackNumber(), "After reset, pack number should be back to 1.");

        pathService.switchToNextPack();
        assertEquals(2, pathService.getCurrentPackNumber(), "After reset and one switch, pack number should be 2.");
    }

    /**
     * Tests the behavior of the `getAssetPath` method in the `PathService` class.
     * This test ensures that the asset path generated by the `getAssetPath` method
     * correctly reflects the current texture pack number. It also verifies that
     * switching the texture pack updates the asset path accordingly.
     * Test cases:
     * - Retrieves the asset path for a given asset name (`example.png`) using the
     *   initial texture pack configuration and asserts that the path corresponds to
     *   the expected default texture pack.
     * - Switches to the next texture pack using the `switchToNextPack` method and
     *   asserts that the updated asset path reflects the change in texture pack.
     * The test validates:
     * - The format of the returned asset path including the pack number and asset
     *   name.
     * - Correct updates to the asset path when the texture pack number is switched.
     */
    @Test
    void testGetAssetPath() {
        PathService pathService = PathService.getInstance();

        String assetPath = pathService.getAssetPath("example.png");
        assertEquals("/assets/TexturePack1/example.png", assetPath, "The asset path should reflect the current pack number.");

        pathService.switchToNextPack();

        assetPath = pathService.getAssetPath("example.png");
        assertEquals("/assets/TexturePack2/example.png", assetPath, "The asset path should update when the pack number is switched.");
    }

    /**
     * Tests the `getAssetPath` method to verify it generates correct paths when switching pack numbers.
     */
    @Test
    void testGetAssetPathWithDifferentPackNumbers() {
        PathService pathService = PathService.getInstance();

        String assetPath1 = pathService.getAssetPath("image1.png");
        assertEquals("/assets/TexturePack1/image1.png", assetPath1, "The asset path should match the default pack number 1.");

        pathService.switchToNextPack();

        String assetPath2 = pathService.getAssetPath("image1.png");
        assertEquals("/assets/TexturePack2/image1.png", assetPath2, "The asset path should match the updated pack number 2.");
    }

    /**
     * Tests the `getAssetPath` method with asset names containing special characters or spaces.
     */
    @Test
    void testGetAssetPathWithSpecialCharacters() {
        PathService pathService = PathService.getInstance();

        String assetPath = pathService.getAssetPath("special@name.png");
        assertEquals("/assets/TexturePack1/special@name.png", assetPath, "The asset path should handle special characters correctly.");

        assetPath = pathService.getAssetPath("folder/asset with spaces.png");
        assertEquals("/assets/TexturePack1/folder/asset with spaces.png", assetPath, "The asset path should handle spaces correctly.");
    }

    /**
     * Tests the consistency of the `getAssetPath` method for the same asset name and pack number.
     */
    @Test
    void testGetAssetPathReturnsConsistentPaths() {
        PathService pathService = PathService.getInstance();

        String assetPath1 = pathService.getAssetPath("consistent.png");
        String assetPath2 = pathService.getAssetPath("consistent.png");

        assertEquals(assetPath1, assetPath2, "The asset path should consistently return the same result for the same asset name and pack.");
    }


    /**
     * Tests the `getCurrentPackNumber` method in the `PathService` class to verify that
     * it returns the correct texture pack number throughout various states of the service.
     * The test cases include:
     * - Checking the default pack number immediately after initialization.
     * - Switching to the next texture pack and verifying the returned value.
     * - Ensuring the method returns to the default pack after wrapping around.
     */
    @Test
    void testGetCurrentPackNumber() {
        PathService pathService = PathService.getInstance();

        // Check the default pack number
        assertEquals(1, pathService.getCurrentPackNumber(), "The initial pack number should be 1.");

        // Switch to the next pack and check
        pathService.switchToNextPack();
        assertEquals(2, pathService.getCurrentPackNumber(), "After switching, the pack number should be 2.");

        // Wrap around to the first pack and check
        pathService.switchToNextPack();
        assertEquals(1, pathService.getCurrentPackNumber(), "After wrapping around, the pack number should return to 1.");
    }


    /**
     * Tests the `reset` method to verify that it resets the state to the default values.
     * This test ensures that when called without any prior changes, the current texture pack
     * number is set to its default value.
     */
    @Test
    void testResetToDefaultState() {
        PathService pathService = PathService.getInstance();
        pathService.reset(); // Ensure reset is called without any prior changes.

        assertEquals(1, pathService.getCurrentPackNumber(), "After reset, the pack number should be set to the default value of 1.");
    }

    /**
     * Tests the `reset` method to verify it restores the initial state after modifications.
     * This test ensures that resetting the state after switching the current pack number
     * brings it back to the default value of 1.
     */
    @Test
    void testResetAfterStateModification() {
        PathService pathService = PathService.getInstance();

        pathService.switchToNextPack(); // Switch to pack 2.
        assertEquals(2, pathService.getCurrentPackNumber(), "Pack number should be 2 after switching.");

        pathService.reset(); // Reset the state.
        assertEquals(1, pathService.getCurrentPackNumber(), "After reset, the pack number should be restored to 1.");
    }

    /**
     * Tests the `reset` method when called multiple times sequentially.
     * Verifies that the method consistently resets the texture pack number to its default state,
     * regardless of how many times it is called in succession.
     */
    @Test
    void testResetCalledMultipleTimes() {
        PathService pathService = PathService.getInstance();

        pathService.switchToNextPack(); // Switch to pack 2.
        assertEquals(2, pathService.getCurrentPackNumber(), "Pack number should be 2 after switching.");

        pathService.reset(); // First reset.
        assertEquals(1, pathService.getCurrentPackNumber(), "After first reset, the pack number should be restored to 1.");

        pathService.reset(); // Second reset (should have no additional effect).
        assertEquals(1, pathService.getCurrentPackNumber(), "After second reset, the pack number should still be 1.");
    }
}