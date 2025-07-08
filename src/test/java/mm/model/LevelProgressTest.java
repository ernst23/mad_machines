package mm.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class LevelProgressTest {


    /**
     * Verifies that the highest unlocked level in the {@code LevelProgress} singleton
     * is correctly updated when a new level is unlocked.
     *
     * <p>This test ensures that:
     * 1. All levels are unlocked initially using {@code unlockAllLevels}.
     * 2. The current highest unlocked level is retrieved.
     * 3. A new level is unlocked using {@code unlockNextLevel}.
     * 4. The highest unlocked level reflects the newly unlocked level.
     * <p>
     * Asserts that:
     * The highest unlocked level has incremented by 1 after unlocking the next level.
     */
    @Test
    void getHighestUnlockedLevel_ShouldUpdate_WhenNewLevelIsUnlocked() {
        LevelProgress levelProgress = LevelProgress.getInstance();
        levelProgress.unlockAllLevels();
        int startingLevel = levelProgress.getHighestUnlockedLevel();
        levelProgress.unlockNextLevel(startingLevel);

        assertEquals(startingLevel + 1, levelProgress.getHighestUnlockedLevel(),
                "The highest unlocked level should reflect the most recently unlocked level.");
    }

    /**
     * Tests that the highest unlocked level is correctly updated to the maximum level
     * after all levels are unlocked using the {@code unlockAllLevels()} method from
     * the {@code LevelProgress} singleton instance.
     * <p>
     * This test does the following:
     * 1. Retrieves the singleton instance of {@code LevelProgress}.
     * 2. Calls {@code unlockAllLevels()} to unlock all levels.
     * 3. Verifies that the highest unlocked level is set to the predefined maximum
     * level (100).
     * <p>
     * Asserts that:
     * - The {@code getHighestUnlockedLevel()} method returns 100 after executing
     * {@code unlockAllLevels()}.
     */
    @Test
    void getHighestUnlockedLevel_ShouldReturnMaxLevel_WhenUnlockAllLevelsIsCalled() {
        LevelProgress levelProgress = LevelProgress.getInstance();
        levelProgress.unlockAllLevels();

        assertEquals(100, levelProgress.getHighestUnlockedLevel(),
                "The highest unlocked level should be the maximum level (100) after unlockAllLevels is called.");
    }

    /**
     * Tests that the {@code unlockNextLevel} method successfully unlocks the next level when
     * the provided current level matches the highest unlocked level.
     * <p>
     * The test ensures the following:
     * 1. All levels are initially unlocked using {@code unlockAllLevels}.
     * 2. The current highest unlocked level is retrieved.
     * 3. The {@code unlockNextLevel} method is called with the current highest unlocked level as the argument.
     * 4. The next level is successfully unlocked, and the highest unlocked level is incremented by 1.
     * <p>
     * Assertions:
     * - The {@code unlockNextLevel} method should return {@code true}.
     * - The highest unlocked level should be incremented by 1 after unlocking the next level.
     */
    @Test
    void unlockNextLevel_ShouldUnlockLevel_WhenCurrentLevelIsHighestUnlocked() {
        LevelProgress levelProgress = LevelProgress.getInstance();
        levelProgress.unlockAllLevels();
        int startingLevel = levelProgress.getHighestUnlockedLevel();

        boolean result = levelProgress.unlockNextLevel(startingLevel);

        assertTrue(result, "The method should unlock the next level.");
        assertEquals(startingLevel + 1, levelProgress.getHighestUnlockedLevel(),
                "Highest unlocked level should increase by 1.");
    }

    /**
     * Tests that the {@code getInstance} method of the {@code LevelProgress} singleton
     * consistently returns the same instance when called multiple times.
     * <p>
     * This test ensures the following:
     * 1. The singleton instance is retrieved twice using {@code getInstance}.
     * 2. Both retrieved instances are the same object.
     * <p>
     * Assertions:
     * - The two {@code LevelProgress} instances returned are the exact same object
     * in memory, verifying the singleton behavior.
     */
    @Test
    void getInstance_ShouldReturnSameInstance_WhenCalledMultipleTimes() {
        LevelProgress firstInstance = LevelProgress.getInstance();
        LevelProgress secondInstance = LevelProgress.getInstance();

        assertSame(firstInstance, secondInstance,
                "getInstance should return the same instance every time it is called.");
    }

    /**
     * Tests that the {@code getInstance()} method of the {@code LevelProgress} class
     * returns a non-null singleton instance when called.
     * <p>
     * This test ensures the following:
     * 1. The {@code LevelProgress} instance is retrieved using the {@code getInstance()} method.
     * 2. The returned instance is not null.
     * <p>
     * Assertions:
     * - The method {@code getInstance()} should not return a {@code null} reference,
     * verifying that the singleton instance is properly created and returned.
     */
    @Test
    void getInstance_ShouldNotBeNull_WhenCalled() {
        LevelProgress levelProgressInstance = LevelProgress.getInstance();

        assertNotNull(levelProgressInstance,
                "The getInstance method should return a non-null LevelProgress instance.");
    }

    /**
     * Tests that the {@code unlockNextLevel} method does not unlock the next level
     * when the provided current level is not the highest unlocked level.
     * <p>
     * This test verifies the following behavior:
     * 1. All levels are initially unlocked using {@code unlockAllLevels}.
     * 2. The highest unlocked level is retrieved.
     * 3. An invalid level (less than the highest unlocked level) is used as the argument
     * to {@code unlockNextLevel}.
     * 4. The {@code unlockNextLevel} method should return {@code false} in this case.
     * 5. The highest unlocked level remains unchanged after attempting to unlock with
     * an invalid level.
     * <p>
     * Assertions:
     * - The {@code unlockNextLevel} method should return {@code false} when the current
     * level is not the highest unlocked level.
     * - The highest unlocked level should not be incremented or affected.
     */
    @Test
    void unlockNextLevel_ShouldNotUnlockNextLevel_WhenCurrentLevelIsNotHighestUnlocked() {
        LevelProgress levelProgress = LevelProgress.getInstance();
        levelProgress.unlockAllLevels();
        int highestUnlocked = levelProgress.getHighestUnlockedLevel();
        int invalidLevel = highestUnlocked - 1;

        boolean result = levelProgress.unlockNextLevel(invalidLevel);

        assertFalse(result, "The method should not unlock the next level for a non-highest unlocked level.");
        assertEquals(highestUnlocked, levelProgress.getHighestUnlockedLevel(),
                "Highest unlocked level should remain unchanged.");
    }


    /**
     * Tests that the {@code unlockNextLevel} method does not unlock levels beyond the predefined maximum level.
     * <p>
     * This test verifies the following behavior:
     * 1. All levels are initially unlocked using {@code unlockAllLevels}.
     * 2. The maximum allowable level is determined.
     * 3. The {@code unlockNextLevel} method is called with an argument greater than the maximum level.
     * 4. The method should return {@code false}, indicating that no level is unlocked.
     * 5. The highest unlocked level should remain unchanged despite the attempt to exceed the maximum level.
     * <p>
     * Assertions:
     * - The {@code unlockNextLevel} method should return {@code false} when attempting to unlock a level beyond the maximum.
     * - The highest unlocked level should remain equal to the predefined maximum level after the method call.
     */
    @Test
    void unlockNextLevel_ShouldNotUnlockLevel_WhenExceedingPredefinedMaxLevel() {
        LevelProgress levelProgress = LevelProgress.getInstance();
        levelProgress.unlockAllLevels();
        int maxLevel = 100;

        boolean result = levelProgress.unlockNextLevel(maxLevel + 1);

        assertFalse(result, "Unlocking beyond the max level should not be allowed.");
        assertEquals(maxLevel, levelProgress.getHighestUnlockedLevel(),
                "Highest unlocked level should remain unchanged when trying to unlock beyond the maximum.");
    }

    /**
     * Ensures that the {@code unlockAllLevels()} method in the {@code LevelProgress} singleton
     * correctly sets the highest unlocked level to the predefined maximum level (100).
     * <p>
     * This test performs the following:
     * 1. Retrieves the singleton instance of {@code LevelProgress}.
     * 2. Invokes the {@code unlockAllLevels()} method to unlock all levels.
     * 3. Asserts that the highest unlocked level is set to the maximum level.
     * <p>
     * Assertions:
     * - {@code getHighestUnlockedLevel()} returns the expected maximum value of 100
     * after calling {@code unlockAllLevels()}.
     */
    @Test
    void unlockAllLevels_ShouldSetHighestUnlockedLevelToMax() {
        LevelProgress levelProgress = LevelProgress.getInstance();
        levelProgress.unlockAllLevels();

        assertEquals(100, levelProgress.getHighestUnlockedLevel(),
                "The highest unlocked level should be set to the predefined maximum level (100).");
    }

    /**
     * Tests that the {@code isLevelUnlocked} method correctly identifies unlocked levels
     * when all levels are unlocked using the {@code unlockAllLevels} method.
     * <p>
     * This test ensures the following behavior:
     * 1. The {@code unlockAllLevels} method is called to unlock all levels in the game.
     * 2. The {@code isLevelUnlocked} method is used to check the unlock status of specific levels.
     * 3. The specified levels (e.g., 1, 50, 100) are confirmed as unlocked.
     * <p>
     * Assertions:
     * - The {@code isLevelUnlocked} method should return {@code true} for levels that
     * have been explicitly unlocked.
     */
    @Test
    void isLevelUnlocked_ShouldReturnTrue_ForUnlockedLevels() {
        LevelProgress levelProgress = LevelProgress.getInstance();
        levelProgress.unlockAllLevels();

        assertTrue(levelProgress.isLevelUnlocked(1), "Level 1 should be unlocked.");
        assertTrue(levelProgress.isLevelUnlocked(50), "Level 50 should be unlocked.");
        assertTrue(levelProgress.isLevelUnlocked(100), "Level 100 should be unlocked.");
    }


    /**
     * Tests that the {@code isLevelUnlocked} method correctly returns {@code false}
     * for levels that exceed the predefined maximum allowable level.
     * <p>
     * This test ensures the following behavior:
     * 1. The singleton instance of {@code LevelProgress} is used to unlock all levels,
     * ensuring that all levels up to the maximum are marked as unlocked.
     * 2. The {@code isLevelUnlocked} method is called with level numbers greater
     * than the maximum level.
     * 3. The method should return {@code false} for each level beyond the maximum.
     * <p>
     * Assertions:
     * - {@code isLevelUnlocked} returns {@code false} for levels greater than the maximum.
     * - Verifies that only levels within the valid range are considered unlocked.
     */
    @Test
    void isLevelUnlocked_ShouldReturnFalse_ForLevelsBeyondMaxLevel() {
        LevelProgress levelProgress = LevelProgress.getInstance();
        levelProgress.unlockAllLevels();

        assertFalse(levelProgress.isLevelUnlocked(101),
                "Levels beyond the predefined maximum level should not be unlocked.");
        assertFalse(levelProgress.isLevelUnlocked(150),
                "Levels beyond the predefined maximum level should not be unlocked.");
    }

    /**
     * Tests that the {@code unlockAllLevels} method of the {@code LevelProgress} singleton
     * successfully unlocks all levels within the predefined range (1 to 100).
     * <p>
     * This test ensures the following behavior:
     * 1. The {@code unlockAllLevels} method is called to unlock all levels in the game.
     * 2. The {@code isLevelUnlocked} method is used to verify that all levels are unlocked.
     * 3. Each level within the valid range is confirmed to be marked as unlocked.
     * <p>
     * Assertions:
     * - The {@code isLevelUnlocked} method returns {@code true} for each level from 1 to 100,
     * ensuring that all levels were unlocked successfully.
     */
    @Test
    void unlockAllLevels_ShouldUnlockAllLevels() {
        LevelProgress levelProgress = LevelProgress.getInstance();
        levelProgress.unlockAllLevels();

        for (int i = 1; i <= 100; i++) {
            assertTrue(levelProgress.isLevelUnlocked(i), "Level " + i + " should be unlocked.");
        }
    }

    /**
     * Tests that the unlockAllLevels method remains idempotent when called multiple times.
     * <p>
     * The method unlockAllLevels_ShouldBeIdempotent ensures that invoking the unlockAllLevels
     * method more than once does not produce any adverse side effects, and the highest unlocked level
     * is consistently set to the maximum level, which is 100.
     * <p>
     * This test validates that:
     * 1. Multiple invocations of unlockAllLevels do not result in inconsistent behavior.
     * 2. The game's state remains stable and the highest unlocked level is always accurate.
     */
    @Test
    void unlockAllLevels_ShouldBeIdempotent() {
        LevelProgress levelProgress = LevelProgress.getInstance();
        levelProgress.unlockAllLevels();
        levelProgress.unlockAllLevels();

        assertEquals(100, levelProgress.getHighestUnlockedLevel(),
                "Calling unlockAllLevels multiple times should consistently set the highest unlocked level to 100.");
    }
}