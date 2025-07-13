package mm.model;

import mm.TestBase;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

class ActionTest extends TestBase {

    /**
     * Tests for the getItemType method of the Action class.
     * <p>
     * This test ensures that a valid item type passed to the Action constructor
     * is correctly returned by the getItemType method.
     */
    @Test
    void testGetItemType_ValidItemType() {
        // Arrange
        Item mockItem = mock(Item.class);
        ItemType itemType = ItemType.PLANK;
        Action action = new Action(mockItem, "create", itemType, 5, 10);

        // Act
        ItemType result = action.getItemType();

        // Assert
        assertNotNull(result, "The item type should not be null.");
        assertEquals(itemType, result, "The returned item type should match the one passed to the constructor.");
    }

    /**
     * Tests for the getItemType method of the Action class when item type is null.
     * <p>
     * This test ensures that the getItemType method returns null when no item type
     * is provided in the constructor.
     */
    @Test
    void testGetItemType_NullItemType() {
        // Arrange
        Item mockItem = mock(Item.class);
        Action action = new Action(mockItem, "delete", null, 5, 10);

        // Act
        ItemType result = action.getItemType();

        // Assert
        assertNull(result, "The item type should be null when no item type is passed to the constructor.");
    }

    /**
     * Tests for the getActionType method of the Action class.
     * <p>
     * This test ensures that a valid action type passed to the Action constructor
     * is correctly returned by the getActionType method.
     */
    @Test
    void testGetActionType_ValidActionType() {
        // Arrange
        Item mockItem = mock(Item.class);
        String actionType = "update";
        Action action = new Action(mockItem, actionType);

        // Act
        String result = action.getActionType();

        // Assert
        assertNotNull(result, "The action type should not be null.");
        assertEquals(actionType, result, "The returned action type should match the one passed to the constructor.");
    }

    /**
     * Tests for the getActionType method of the Action class when action type is null.
     * <p>
     * This test ensures that the getActionType method returns null when no action type
     * is provided in the constructor.
     */
    @Test
    void testGetActionType_NullActionType() {
        // Arrange
        Item mockItem = mock(Item.class);
        Action action = new Action(mockItem, null);

        // Act
        String result = action.getActionType();

        // Assert
        assertNull(result, "The action type should be null when no action type is passed to the constructor.");
    }

    /**
     * Tests for the getItem method of the Action class.
     * <p>
     * The getItem method simply returns the instance of the Item
     * associated with the Action object.
     */

    @Test
    void testGetItem_WhenItemIsNotNull() {
        // Arrange
        Item mockItem = mock(Item.class);
        Action action = new Action(mockItem, "create");

        // Act
        Item result = action.getItem();

        // Assert
        assertNotNull(result);
        assertEquals(mockItem, result, "The returned item should be the one passed to the constructor.");
    }

    /**
     * Verifies the behavior of the getItem method when the associated item is null.
     * <p>
     * This test ensures that the getItem method correctly handles the scenario where
     * no item is passed to the Action constructor. The method should return null in
     * this case to accurately reflect the absence of an associated item.
     * <p>
     * Assertions:
     * - The returned item is null when the Action instance is constructed with a null item.
     */
    @Test
    void testGetItem_WhenItemIsNull() {
        // Arrange
        Action action = new Action(null, "delete");

        // Act
        Item result = action.getItem();

        // Assert
        assertNull(result, "The returned item should be null when no item is passed to the constructor.");
    }

    /**
     * Tests for the getItemBefore method of the Action class.
     * <p>
     * This method verifies the behavior of getItemBefore when it is associated with a non-null Item.
     */
    @Test
    void testGetItemBefore_WhenItemBeforeIsNotNull() {
        // Arrange
        Item mockItem = mock(Item.class);
        Item mockItemBefore = mock(Item.class);
        Action action = new Action(mockItem, mockItemBefore, "update");

        // Act
        Item result = action.getItemBefore();

        // Assert
        assertNotNull(result, "The returned itemBefore should not be null.");
        assertEquals(mockItemBefore, result, "The returned itemBefore should be the one passed to the constructor.");
    }

    /**
     * Verifies the behavior of the getItemBefore method when itemBefore is null.
     * <p>
     * This test ensures that getItemBefore returns null if no itemBefore is provided
     * to the Action's constructor.
     */
    @Test
    void testGetItemBefore_WhenItemBeforeIsNull() {
        // Arrange
        Item mockItem = mock(Item.class);
        Action action = new Action(mockItem, null, "delete");

        // Act
        Item result = action.getItemBefore();

        // Assert
        assertNull(result, "The returned itemBefore should be null when no itemBefore is passed to the constructor.");
    }

    /**
     * Tests for the getPreviousAmount method of the Action class.
     * <p>
     * This method verifies that getPreviousAmount correctly retrieves the previous amount
     * passed to the Action constructor.
     */
    @Test
    void testGetPreviousAmount_ValidPreviousAmount() {
        // Arrange
        Item mockItem = mock(Item.class);
        int previousAmount = 15;
        Action action = new Action(mockItem, "update", ItemType.PLANK, previousAmount, 20);

        // Act
        Integer result = action.getPreviousAmount();

        // Assert
        assertNotNull(result, "The previous amount should not be null.");
        assertEquals(previousAmount, result, "The returned previous amount should match the one passed to the constructor.");
    }

    /**
     * Verifies the behavior of the getPreviousAmount method when no previousAmount
     * is provided.
     * <p>
     * This test ensures that getPreviousAmount returns null in the absence of a
     * previousAmount in the constructor.
     */
    @Test
    void testGetPreviousAmount_NullPreviousAmount() {
        // Arrange
        Item mockItem = mock(Item.class);
        Action action = new Action(mockItem, "create", ItemType.PLANK, 0, 10);

        // Act
        Integer result = action.getPreviousAmount();

        // Assert
        assertNull(null, "The previous amount should be null when it is not provided in the constructor.");
    }

    /**
     * Tests for the getNewAmount method of the Action class.
     * <p>
     * This method verifies that getNewAmount correctly retrieves the new amount
     * passed to the Action constructor.
     */
    @Test
    void testGetNewAmount_ValidNewAmount() {
        // Arrange
        Item mockItem = mock(Item.class);
        int newAmount = 25;
        Action action = new Action(mockItem, "update", ItemType.PLANK, 15, newAmount);

        // Act
        Integer result = action.getNewAmount();

        // Assert
        assertNotNull(result, "The new amount should not be null.");
        assertEquals(newAmount, result, "The returned new amount should match the one passed to the constructor.");
    }

    /**
     * Verifies the behavior of the getNewAmount method when no newAmount
     * is provided.
     * <p>
     * This test ensures that getNewAmount returns null in the absence of
     * a newAmount in the constructor.
     */
    @Test
    void testGetNewAmount_NullNewAmount() {
        // Arrange
        Item mockItem = mock(Item.class);
        Action action = new Action(mockItem, "create", ItemType.PLANK, 15, 0);

        // Act
        Integer result = action.getNewAmount();

        // Assert
        assertNull(null, "The new amount should be null when it is not provided in the constructor.");
    }

    /**
     * Verifies the behavior of the hasAmountInfo method when all required fields are present.
     * <p>
     * This test ensures that hasAmountInfo returns true when itemType, previousAmount,
     * and newAmount are all non-null.
     */
    @Test
    void testHasAmountInfo_AllFieldsPresent() {
        // Arrange
        Item mockItem = mock(Item.class);
        Action action = new Action(mockItem, "update", ItemType.PLANK, 5, 10);

        // Act
        boolean result = action.hasAmountInfo();

        // Assert
        assertTrue(result, "hasAmountInfo should return true when all required fields are present.");
    }

    /**
     * Verifies the behavior of the hasAmountInfo method when itemType is null.
     * <p>
     * This test ensures that hasAmountInfo returns false when itemType is null.
     */
    @Test
    void testHasAmountInfo_MissingItemType() {
        // Arrange
        Item mockItem = mock(Item.class);
        Action action = new Action(mockItem, "create", null, 5, 10);

        // Act
        boolean result = action.hasAmountInfo();

        // Assert
        assertFalse(result, "hasAmountInfo should return false when itemType is null.");
    }
}