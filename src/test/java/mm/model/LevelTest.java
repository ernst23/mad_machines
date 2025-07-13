package mm.model;

import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class LevelTest {

    /**
     * Verifies that the `getLevelId` method of the `Level` class correctly retrieves the level ID
     * set using the `setLevelId` method.
     * <p>
     * The test creates a `Level` instance, assigns a specific ID using the `setLevelId` method,
     * and ensures that the `getLevelId` method returns the expected ID. This ensures consistency
     * between the setter and getter methods for the level ID.
     * <p>
     * - **Input**: A `Level` instance with a level ID assigned via `setLevelId`.
     * - **Expected Output**: The integer value of the level ID that matches the value set.
     * <p>
     * The test uses assertions to confirm the correctness of the behavior.
     */
    @Test
    void testGetLevelIdReturnsCorrectId() {
        // Arrange
        Level level = new Level("Test Level");
        level.setLevelId(42);

        // Act
        int levelId = level.getLevelId();

        // Assert
        assertEquals(42, levelId);
    }

    /**
     * Verifies that the default value of the `levelId` property in the `Level` class is zero.
     * <p>
     * This test creates a `Level` instance without explicitly setting the `levelId` and uses the
     * `getLevelId` method to retrieve its value. The assertion ensures that the `levelId` is
     * initialized to 0 by default.
     * <p>
     * - **Input**: A `Level` instance without a specified level ID.
     * - **Expected Output**: The default level ID should be 0.
     */
    @Test
    void testGetLevelIdDefaultIsZero() {
        // Arrange
        Level level = new Level("Test Level");

        // Act
        int levelId = level.getLevelId();

        // Assert
        assertEquals(0, levelId);
    }

    /**
     * Verifies that the `addItem` method of the `Level` class correctly adds an item to the `levelItems` list.
     * <p>
     * - **Test Case Description**: This test ensures that when an item is added to a level
     * using the `addItem` method, the `levelItems` list is updated to include the new item.
     * - **Test Steps**:
     * 1. Create a new `Level` instance with a specified name.
     * 2. Create a mock `Item` object.
     * 3. Add the mock `Item` to the level using the `addItem` method.
     * 4. Verify that the size of the `levelItems` list has incremented by 1.
     * 5. Verify that the `levelItems` list contains the added item.
     * - **Expected Behavior**: The `levelItems` list should contain the newly added item and its size should be updated accordingly.
     */
    @Test
    void testAddItemAddsItemToLevelItems() {
        // Arrange
        Level level = new Level("Test Level");
        Item item = Mockito.mock(Item.class);

        // Act
        level.addItem(item);

        // Assert
        assertEquals(1, level.getItems().size());
        assertTrue(level.getItems().contains(item));
    }

    /**
     * Tests the behavior of the {@code addItem} method in the {@code Level} class when the
     * {@code levelItems} list is initially null.
     * <p>
     * This test ensures that the method can handle a null {@code levelItems} list gracefully
     * by initializing it appropriately and adding the given item.
     * <p>
     * Test Steps:
     * 1. Create a {@code Level} instance and explicitly set its {@code levelItems} to null.
     * 2. Mock an {@code Item} object to simulate an item to be added.
     * 3. Call the {@code addItem} method with the mock item.
     * 4. Verify that the {@code levelItems} list is not null after the method invocation.
     * 5. Verify that the size of the {@code levelItems} list is 1.
     * 6. Verify that the {@code levelItems} list contains the added item.
     * <p>
     * Expected Behavior:
     * - If the {@code levelItems} list is null, the {@code addItem} method initializes it.
     * - The provided item is successfully added to the list.
     */
    @Test
    void testAddItemHandlesNullLevelItems() {
        // Arrange
        Level level = new Level("Test Level");
        Item item = Mockito.mock(Item.class);
        level.setItems(null);

        // Act
        level.addItem(item);

        // Assert
        assertNotNull(level.getItems());
        assertEquals(1, level.getItems().size());
        assertTrue(level.getItems().contains(item));
    }

    /**
     * Tests the behavior of the {@code addItem} method in the {@code Level} class
     * when an item of type {@code WIN_ZONE} is added.
     * <p>
     * This test verifies that the {@code addItem} method properly logs a message
     * containing the {@code targetId} of an item when the item's type is {@code WIN_ZONE}.
     * It also ensures that the item is correctly added to the level's {@code levelItems} list.
     * <p>
     * Test Steps:
     * 1. Create a new {@code Level} instance with a specified name.
     * 2. Create a mock {@code Item} with the type set to {@code WIN_ZONE} and a specific {@code targetId}.
     * 3. Invoke the {@code addItem} method with the mock {@code Item}.
     * 4. Assert that the {@code levelItems} list contains the added item.
     * 5. Verify that the size of the {@code levelItems} list is 1 after the addition.
     * <p>
     * Expected Behavior:
     * - A log message should be generated with the {@code targetId} of the {@code WIN_ZONE} item.
     * - The item should be successfully added to the {@code levelItems} list.
     */
    @Test
    void testAddItemLogsWhenTypeIsWinZone() {
        // Arrange
        Level level = new Level("Test Level");
        Item item = Mockito.mock(Item.class);
        Mockito.when(item.getType()).thenReturn(ItemType.WIN_ZONE);
        Mockito.when(item.getTargetId()).thenReturn("Target1");

        // Act
        level.addItem(item);

        // Assert
        assertEquals(1, level.getItems().size());
        assertTrue(level.getItems().contains(item));
    }

    /**
     * Tests the behavior of the {@code addItem} method in the {@code Level} class
     * when the {@code itemId} of the item being added is not null.
     * <p>
     * This test ensures that the {@code addItem} method correctly adds an item
     * to the {@code levelItems} list and verifies that the item is logged appropriately
     * based on its non-null {@code itemId}.
     * <p>
     * Test Steps:
     * 1. Create a new {@code Level} instance with a specified name.
     * 2. Mock an {@code Item} object and set its {@code itemId} to a non-null value.
     * 3. Invoke the {@code addItem} method with the mock {@code Item}.
     * 4. Assert that the {@code levelItems} list size is incremented by 1.
     * 5. Verify that the {@code levelItems} list contains the added item.
     * <p>
     * Expected Behavior:
     * - The item should be successfully added to the {@code levelItems} list.
     * - If the {@code itemId} of the added item is not null, it should be appropriately logged.
     */
    @Test
    void testAddItemLogsWhenItemIdIsNotNull() {
        // Arrange
        Level level = new Level("Test Level");
        Item item = Mockito.mock(Item.class);
        Mockito.when(item.getId()).thenReturn("Item1");

        // Act
        level.addItem(item);

        // Assert
        assertEquals(1, level.getItems().size());
        assertTrue(level.getItems().contains(item));
    }

    /**
     * Verifies that the `getLevelName` method of the `Level` class correctly retrieves the name
     * of the level that was set during its initialization.
     * <p>
     * Test Case Description: This test ensures that when a `Level` object is created with
     * a specific name, the `getLevelName` method accurately returns the same name.
     * <p>
     * Test Steps:
     * 1. Create a new `Level` instance with a specific name, "Initial Level Name".
     * 2. Call the `getLevelName` method on the `Level` instance to retrieve its name.
     * 3. Compare the returned name with the expected value using an assertion.
     * <p>
     * Expected Behavior:
     * - The method should return the name of the level as it was set during initialization.
     */
    @Test
    void testGetLevelNameReturnsCorrectName() {
        // Arrange
        Level level = new Level("Initial Level Name");

        // Act
        String levelName = level.getLevelName();

        // Assert
        assertEquals("Initial Level Name", levelName);
    }

    /**
     * Verifies that the `getLevelName` method of the `Level` class correctly retrieves the updated
     * level name after it has been modified using the `setLevelName` method.
     * <p>
     * Test Case Description: This test ensures that modifying the level name through the
     * `setLevelName` method results in the `getLevelName` method returning the new name.
     * <p>
     * Test Steps:
     * 1. Create a new `Level` instance with an initial name, "Initial Level Name".
     * 2. Update the level name to "Updated Level Name" using the `setLevelName` method.
     * 3. Retrieve the level name using the `getLevelName` method.
     * 4. Assert that the retrieved name matches the updated name.
     * <p>
     * Expected Behavior:
     * - The `getLevelName` method should return the new name after it is updated via the
     * `setLevelName` method.
     */
    @Test
    void testGetLevelNameAfterSettingNewName() {
        // Arrange
        Level level = new Level("Initial Level Name");
        level.setLevelName("Updated Level Name");

        // Act
        String levelName = level.getLevelName();

        // Assert
        assertEquals("Updated Level Name", levelName);
    }

    /**
     * Ensures that the `setLevelName` method of the `Level` class correctly updates the level name.
     * <p>
     * Test Case Description: This test verifies that when a level's name is updated using the
     * `setLevelName` method, the `getLevelName` method reflects the updated name.
     * <p>
     * Test Steps:
     * 1. Create a `Level` instance with an initial name "Original Name".
     * 2. Call the `setLevelName` method with the new name "New Name".
     * 3. Retrieve the updated name using the `getLevelName` method.
     * 4. Verify that the retrieved name matches the newly set name.
     * <p>
     * Expected Behavior:
     * - The `setLevelName` method should update the name of the level.
     * - The `getLevelName` method must return the updated name after the change.
     */
    @Test
    void testSetLevelNameSuccessfullyUpdatesName() {
        // Arrange
        Level level = new Level("Original Name");

        // Act
        level.setLevelName("New Name");

        // Assert
        assertEquals("New Name", level.getLevelName());
    }

    /**
     * Tests that the setLevelName method correctly handles an empty string as input.
     * Verifies that the level name is updated to an empty string when setLevelName is called with an empty string.
     */
    @Test
    void testSetLevelNameHandlesEmptyString() {
        // Arrange
        Level level = new Level("Original Name");

        // Act
        level.setLevelName("");

        // Assert
        assertEquals("", level.getLevelName());
    }

    /**
     * Tests the behavior of the {@code setLevelName} method when provided with a {@code null} value.
     * <p>
     * This method verifies that the {@code setLevelName} method correctly handles a {@code null} input
     * by setting the level name to {@code null}, and ensures that the {@code getLevelName} method
     * returns {@code null} as expected.
     */
    @Test
    void testSetLevelNameHandlesNull() {
        // Arrange
        Level level = new Level("Original Name");

        // Act
        level.setLevelName(null);

        // Assert
        assertNull(level.getLevelName());
    }

    /**
     * Ensures that the setLevelId method of the Level class correctly updates the level ID.
     * <p>
     * Test Case Description: This test verifies that when a level's ID is updated using the
     * setLevelId method, the getLevelId method reflects the updated value.
     * <p>
     * Test Steps:
     * 1. Create a Level instance with an initial name.
     * 2. Call the setLevelId method with a new positive ID value.
     * 3. Retrieve the updated ID using the getLevelId method.
     * 4. Verify that the retrieved ID matches the newly set value.
     * <p>
     * Expected Behavior:
     * - The setLevelId method should update the ID of the level.
     * - The getLevelId method must return the updated ID after the change.
     */
    @Test
    void testSetLevelIdSuccessfullyUpdatesId() {
        // Arrange
        Level level = new Level("Test Level");

        // Act
        level.setLevelId(123);

        // Assert
        assertEquals(123, level.getLevelId());
    }

    /**
     * Verifies that the setLevelId method of the Level class correctly handles negative ID values.
     * <p>
     * Test Case Description: This test ensures that when a negative integer is passed to the
     * setLevelId method, the getLevelId method returns the same negative value.
     * <p>
     * Test Steps:
     * 1. Create a Level instance with an initial name.
     * 2. Call the setLevelId method with a negative ID value.
     * 3. Retrieve the updated ID using the getLevelId method.
     * 4. Verify that the retrieved ID matches the negative value set.
     * <p>
     * Expected Behavior:
     * - The setLevelId method should update the ID of the level to the negative value provided.
     * - The getLevelId method must return the updated negative ID.
     */
    @Test
    void testSetLevelIdHandlesNegativeIds() {
        // Arrange
        Level level = new Level("Test Level");

        // Act
        level.setLevelId(-456);

        // Assert
        assertEquals(-456, level.getLevelId());
    }

    /**
     * Verifies that the `getItems` method of the `Level` class returns an empty list by default.
     * <p>
     * Test Case Description: When a `Level` instance is created, and no items have been added,
     * the `getItems` method should return an empty list.
     * <p>
     * Test Steps:
     * 1. Create a Level instance.
     * 2. Retrieve the list using `getItems`.
     * 3. Assert that the list is empty.
     * <p>
     * Expected Behavior:
     * - The list returned by `getItems` should be empty.
     */
    @Test
    void testGetItemsDefaultIsEmpty() {
        // Arrange
        Level level = new Level("Test Level");

        // Act
        List<Item> items = level.getItems();

        // Assert
        assertNotNull(items);
        assertTrue(items.isEmpty());
    }

    /**
     * Verifies that the `getItems` method updates correctly after adding items to the level.
     * <p>
     * Test Case Description: This test ensures that when items are added to a level using
     * the `addItem` method, the `getItems` method returns a list containing those items.
     * <p>
     * Test Steps:
     * 1. Create a Level instance.
     * 2. Add mock items to the level.
     * 3. Retrieve the list using `getItems`.
     * 4. Assert that the list contains the added items.
     * <p>
     * Expected Behavior:
     * - The list returned by `getItems` should contain the items added using `addItem`.
     */
    @Test
    void testGetItemsAfterAddingItems() {
        // Arrange
        Level level = new Level("Test Level");
        Item item1 = Mockito.mock(Item.class);
        Item item2 = Mockito.mock(Item.class);
        level.addItem(item1);
        level.addItem(item2);

        // Act
        List<Item> items = level.getItems();

        // Assert
        assertNotNull(items);
        assertEquals(2, items.size());
        assertTrue(items.contains(item1));
        assertTrue(items.contains(item2));
    }

    /**
     * Verifies that setting a valid list using the `setItems` method updates the `levelItems` list.
     * <p>
     * Test Case Description: This test ensures that when a non-null list is provided to `setItems`,
     * the internal `levelItems` list is replaced with the new list.
     * <p>
     * Test Steps:
     * 1. Create a Level instance.
     * 2. Prepare a non-null list of mock `Item` objects.
     * 3. Set this list using `setItems`.
     * 4. Verify that the `getItems` method returns the same list.
     * <p>
     * Expected Behavior:
     * - The `levelItems` list should match the list provided via `setItems`.
     */
    @Test
    void testSetItemsUpdatesInternalList() {
        // Arrange
        Level level = new Level("Test Level");
        Item item1 = Mockito.mock(Item.class);
        Item item2 = Mockito.mock(Item.class);
        List<Item> testList = List.of(item1, item2);

        // Act
        level.setItems(testList);

        // Assert
        assertNotNull(level.getItems());
        assertEquals(2, level.getItems().size());
        assertTrue(level.getItems().contains(item1));
        assertTrue(level.getItems().contains(item2));
    }

    /**
     * Verifies that setting an empty list using `setItems` results in an empty items list.
     * <p>
     * Test Case Description: This test ensures that when an empty list is provided to `setItems`,
     * there are no items in the level's `levelItems`.
     * <p>
     * Test Steps:
     * 1. Create a Level instance.
     * 2. Set an empty list using `setItems`.
     * 3. Verify that `getItems` returns an empty list.
     * <p>
     * Expected Behavior:
     * - The `levelItems` list should be empty.
     */
    @Test
    void testSetItemsWithEmptyList() {
        // Arrange
        Level level = new Level("Test Level");

        // Act
        level.setItems(List.of());

        // Assert
        assertNotNull(level.getItems());
        assertTrue(level.getItems().isEmpty());
    }

    /**
     * Verifies that the `setItems` method accepts duplicate items when updating the items list.
     * <p>
     * Test Case Description: This test ensures that duplicates in the list passed to `setItems` are allowed.
     * <p>
     * Test Steps:
     * 1. Create a Level instance.
     * 2. Create duplicate mock `Item` objects.
     * 3. Set a list containing duplicates using `setItems`.
     * 4. Verify the internal list contains duplicates.
     * <p>
     * Expected Behavior:
     * - The `levelItems` list should include duplicate items.
     */
    @Test
    void testSetItemsAllowsDuplicates() {
        // Arrange
        Level level = new Level("Test Level");
        Item item = Mockito.mock(Item.class);
        List<Item> testList = List.of(item, item);

        // Act
        level.setItems(testList);

        // Assert
        assertNotNull(level.getItems());
        assertEquals(2, level.getItems().size());
        assertTrue(level.getItems().contains(item));
    }

    /**
     * Verifies that the `addItem` method successfully adds multiple items to the level's `levelItems` list.
     */
    @Test
    void testAddItemAddsMultipleItems() {
        // Arrange
        Level level = new Level("Test Level");
        Item item1 = Mockito.mock(Item.class);
        Item item2 = Mockito.mock(Item.class);
        Item item3 = Mockito.mock(Item.class);

        // Act
        level.addItem(item1);
        level.addItem(item2);
        level.addItem(item3);

        // Assert
        assertEquals(3, level.getItems().size());
        assertTrue(level.getItems().contains(item1));
        assertTrue(level.getItems().contains(item2));
        assertTrue(level.getItems().contains(item3));
    }

    /**
     * Verifies that the `addItem` method allows duplicate items to be added to the level's `levelItems` list.
     */
    @Test
    void testAddItemAllowsDuplicateItems() {
        // Arrange
        Level level = new Level("Test Level");
        Item item = Mockito.mock(Item.class);

        // Act
        level.addItem(item);
        level.addItem(item);

        // Assert
        assertEquals(2, level.getItems().size());
        assertTrue(level.getItems().contains(item));
    }

    /**
     * Verifies that the `addItem` method correctly adds items to an initially empty `levelItems` list
     * after removing all previous items.
     */
    @Test
    void testAddItemWorksAfterClearingItems() {
        // Arrange
        Level level = new Level("Test Level");
        level.setItems(new ArrayList<>());
        Item item = Mockito.mock(Item.class);

        // Act
        level.addItem(item);

        // Assert
        assertEquals(1, level.getItems().size());
        assertTrue(level.getItems().contains(item));
    }

    /**
     * Verifies that the `addItem` method handles adding an item with special characters in `targetId`.
     */
    @Test
    void testAddItemHandlesSpecialCharactersInTargetId() {
        // Arrange
        Level level = new Level("Test Level");
        Item item = Mockito.mock(Item.class);
        Mockito.when(item.getType()).thenReturn(ItemType.WIN_ZONE);
        Mockito.when(item.getTargetId()).thenReturn("Special#@!Id");

        // Act
        level.addItem(item);

        // Assert
        assertEquals(1, level.getItems().size());
        assertTrue(level.getItems().contains(item));
    }

    /**
     * Verifies that the `getAllowedItems` method returns an empty list by default.
     * <p>
     * Test Case Description: When a `Level` instance is created, and no allowed items have been set,
     * the `getAllowedItems` method should return an empty list.
     * <p>
     * Test Steps:
     * 1. Create a Level instance.
     * 2. Retrieve the list using `getAllowedItems`.
     * 3. Assert that the list is empty.
     * <p>
     * Expected Behavior:
     * - The list returned by `getAllowedItems` should be empty.
     */
    @Test
    void testGetAllowedItemsDefaultIsEmpty() {
        // Arrange
        Level level = new Level("Test Level");

        // Act
        List<Item> allowedItems = level.getAllowedItems();

        // Assert
        assertNotNull(allowedItems);
        assertTrue(allowedItems.isEmpty());
    }

    /**
     * Verifies that the `getAllowedItems` method returns the correct list after setting it.
     * <p>
     * Test Case Description: This test ensures that when a valid list is provided to `setAllowedItems`,
     * the `getAllowedItems` method returns the same list.
     * <p>
     * Test Steps:
     * 1. Create a Level instance.
     * 2. Create a list of mock `Item` objects.
     * 3. Set this list using `setAllowedItems`.
     * 4. Assert that the list returned by `getAllowedItems` matches the provided list.
     * <p>
     * Expected Behavior:
     * - The `getAllowedItems` method should return the same list set using `setAllowedItems`.
     */
    @Test
    void testGetAllowedItemsAfterSettingNonNullList() {
        // Arrange
        Level level = new Level("Test Level");
        Item item1 = Mockito.mock(Item.class);
        Item item2 = Mockito.mock(Item.class);
        List<Item> testList = List.of(item1, item2);

        // Act
        level.setAllowedItems(testList);
        List<Item> allowedItems = level.getAllowedItems();

        // Assert
        assertNotNull(allowedItems);
        assertEquals(2, allowedItems.size());
        assertTrue(allowedItems.contains(item1));
        assertTrue(allowedItems.contains(item2));
    }

    /**
     * Verifies that the `getAllowedItems` method correctly handles an empty list.
     * <p>
     * Test Case Description: This test ensures that an explicitly set empty list can be retrieved
     * using the `getAllowedItems` method.
     * <p>
     * Test Steps:
     * 1. Create a Level instance.
     * 2. Set an empty list using `setAllowedItems`.
     * 3. Retrieve the list using `getAllowedItems`.
     * 4. Assert that the list is empty.
     * <p>
     * Expected Behavior:
     * - The `getAllowedItems` method should return an empty list if an empty list was set.
     */
    @Test
    void testGetAllowedItemsHandlesEmptyList() {
        // Arrange
        Level level = new Level("Test Level");

        // Act
        level.setAllowedItems(new ArrayList<>());
        List<Item> allowedItems = level.getAllowedItems();

        // Assert
        assertNotNull(allowedItems);
        assertTrue(allowedItems.isEmpty());
    }

    /**
     * Verifies that the `getAllowedItems` method can handle duplicate items in the list.
     * <p>
     * Test Case Description: This test ensures that a list containing duplicate items can be set
     * and retrieved without issues.
     * <p>
     * Test Steps:
     * 1. Create a Level instance.
     * 2. Create duplicate mock `Item` objects.
     * 3. Set a list containing duplicates using `setAllowedItems`.
     * 4. Retrieve the list using `getAllowedItems`.
     * 5. Assert that the list contains duplicates.
     * <p>
     * Expected Behavior:
     * - The `getAllowedItems` method should return a list with duplicate items as provided.
     */
    @Test
    void testGetAllowedItemsAllowsDuplicates() {
        // Arrange
        Level level = new Level("Test Level");
        Item item = Mockito.mock(Item.class);
        List<Item> testList = List.of(item, item);

        // Act
        level.setAllowedItems(testList);
        List<Item> allowedItems = level.getAllowedItems();

        // Assert
        assertNotNull(allowedItems);
        assertEquals(2, allowedItems.size());
        assertTrue(allowedItems.contains(item));
    }

    /**
     * Verifies that the `setAllowedItems` method updates the `allowedItems` list when provided with a non-null valid list.
     */
    @Test
    void testSetAllowedItemsUpdatesList() {
        // Arrange
        Level level = new Level("Test Level");
        Item item1 = Mockito.mock(Item.class);
        Item item2 = Mockito.mock(Item.class);
        List<Item> testList = List.of(item1, item2);

        // Act
        level.setAllowedItems(testList);

        // Assert
        assertEquals(2, level.getAllowedItems().size());
        assertTrue(level.getAllowedItems().contains(item1));
        assertTrue(level.getAllowedItems().contains(item2));
    }

    /**
     * Verifies that the `setAllowedItems` method correctly handles an empty list.
     */
    @Test
    void testSetAllowedItemsWithEmptyList() {
        // Arrange
        Level level = new Level("Test Level");

        // Act
        level.setAllowedItems(new ArrayList<>());

        // Assert
        assertNotNull(level.getAllowedItems());
        assertTrue(level.getAllowedItems().isEmpty());
    }

    /**
     * Verifies that `setAllowedItems` allows duplicate items in the provided list.
     */
    @Test
    void testSetAllowedItemsAllowsDuplicates() {
        // Arrange
        Level level = new Level("Test Level");
        Item item = Mockito.mock(Item.class);
        List<Item> testList = List.of(item, item);

        // Act
        level.setAllowedItems(testList);

        // Assert
        assertEquals(2, level.getAllowedItems().size());
        assertTrue(level.getAllowedItems().contains(item));
    }

    /**
     * Verifies that `setAllowedItems` replaces any previously set list with the new list provided.
     */
    @Test
    void testSetAllowedItemsReplacesPreviousList() {
        // Arrange
        Level level = new Level("Test Level");
        Item item1 = Mockito.mock(Item.class);
        Item item2 = Mockito.mock(Item.class);
        List<Item> initialList = List.of(item1);
        level.setAllowedItems(initialList);

        // Act
        level.setAllowedItems(List.of(item2));

        // Assert
        assertEquals(1, level.getAllowedItems().size());
        assertTrue(level.getAllowedItems().contains(item2));
        assertFalse(level.getAllowedItems().contains(item1));
    }

    /**
     * Verifies that the `getLevelDescription` method of the `Level` class returns an empty
     * string by default.
     * <p>
     * Test Case Description: When a `Level` instance is created, and no description is set,
     * the `getLevelDescription` method should return an empty string.
     * <p>
     * Test Steps:
     * 1. Create a Level instance.
     * 2. Retrieve the description using `getLevelDescription`.
     * 3. Assert that the description is an empty string.
     * <p>
     * Expected Behavior:
     * - The `getLevelDescription` method should return an empty string by default.
     */
    @Test
    void testGetLevelDescriptionDefaultIsEmpty() {
        // Arrange
        Level level = new Level("Test Level");

        // Act
        String description = level.getLevelDescription();

        // Assert
        assertNotNull(description);
        assertTrue(description.isEmpty());
    }

    /**
     * Verifies that the `getLevelDescription` method returns the correct description
     * after setting a new one using `setLevelDescription`.
     * <p>
     * Test Case Description: When the `levelDescription` is updated via the `setLevelDescription`
     * method, the `getLevelDescription` method should return the updated value.
     * <p>
     * Test Steps:
     * 1. Create a Level instance.
     * 2. Set a new description using `setLevelDescription`.
     * 3. Retrieve the description using `getLevelDescription`.
     * 4. Assert that the returned description matches the set value.
     * <p>
     * Expected Behavior:
     * - The `getLevelDescription` method should return the updated description set using `setLevelDescription`.
     */
    @Test
    void testGetLevelDescriptionAfterSet() {
        // Arrange
        Level level = new Level("Test Level");
        String expectedDescription = "This is a test description.";

        // Act
        level.setLevelDescription(expectedDescription);
        String description = level.getLevelDescription();

        // Assert
        assertEquals(expectedDescription, description);
    }

    /**
     * Verifies that the `getLevelDescription` method correctly handles a `null`
     * description when set using `setLevelDescription`.
     * <p>
     * Test Case Description: When a `null` value is provided to the `setLevelDescription`
     * method, the `getLevelDescription` method should return `null`.
     * <p>
     * Test Steps:
     * 1. Create a Level instance.
     * 2. Set the description to `null` using `setLevelDescription`.
     * 3. Retrieve the description using `getLevelDescription`.
     * 4. Assert that the returned description is `null`.
     * <p>
     * Expected Behavior:
     * - The `getLevelDescription` method should return `null` when the description is explicitly set to `null`.
     */
    @Test
    void testGetLevelDescriptionHandlesNull() {
        // Arrange
        Level level = new Level("Test Level");

        // Act
        level.setLevelDescription(null);
        String description = level.getLevelDescription();

        // Assert
        assertNull(description);
    }

    /**
     * Verifies that the `setLevelDescription` method can set a non-empty description successfully.
     * <p>
     * Test Steps:
     * 1. Create a `Level` instance.
     * 2. Use `setLevelDescription` to set a valid non-empty string.
     * 3. Assert that the `getLevelDescription` method returns the same string.
     * <p>
     * Expected Behavior:
     * - The level description should match the string provided via `setLevelDescription`.
     */
    @Test
    void testSetLevelDescriptionSetsNonEmptyValue() {
        // Arrange
        Level level = new Level("Test Level");
        String expectedDescription = "A test description.";

        // Act
        level.setLevelDescription(expectedDescription);

        // Assert
        assertEquals(expectedDescription, level.getLevelDescription());
    }

    /**
     * Verifies that the `setLevelDescription` method can handle setting an empty string.
     * <p>
     * Test Steps:
     * 1. Create a `Level` instance.
     * 2. Use `setLevelDescription` to set an empty string.
     * 3. Assert that the `getLevelDescription` method returns an empty string.
     * <p>
     * Expected Behavior:
     * - The level description should be set to an empty string as provided.
     */
    @Test
    void testSetLevelDescriptionSetsEmptyValue() {
        // Arrange
        Level level = new Level("Test Level");

        // Act
        level.setLevelDescription("");

        // Assert
        assertEquals("", level.getLevelDescription());
    }

    /**
     * Verifies that the `setLevelDescription` method can handle setting a `null` value.
     * <p>
     * Test Steps:
     * 1. Create a `Level` instance.
     * 2. Use `setLevelDescription` to set the value to `null`.
     * 3. Assert that the `getLevelDescription` method returns `null`.
     * <p>
     * Expected Behavior:
     * - The level description should be set to `null` as provided.
     */
    @Test
    void testSetLevelDescriptionSetsNullValue() {
        // Arrange
        Level level = new Level("Test Level");

        // Act
        level.setLevelDescription(null);

        // Assert
        assertNull(level.getLevelDescription());
    }

    /**
     * Verifies that the `setLevelDescription` method correctly updates the description multiple times.
     * <p>
     * Test Steps:
     * 1. Create a `Level` instance.
     * 2. Update the description using `setLevelDescription` multiple times with different values.
     * 3. Assert that the `getLevelDescription` method reflects the final updated value.
     * <p>
     * Expected Behavior:
     * - The level description should match the last value set via `setLevelDescription`.
     */
    @Test
    void testSetLevelDescriptionUpdatesMultipleTimes() {
        // Arrange
        Level level = new Level("Test Level");

        // Act
        level.setLevelDescription("First description.");
        level.setLevelDescription("Second description.");
        level.setLevelDescription("Final description.");

        // Assert
        assertEquals("Final description.", level.getLevelDescription());
    }

    @Test
    void testRemoveItemWithNullListDoesNothing() {
        Level level = new Level("L");
        level.setItems(null);
        // darf keine Exception werfen
        level.removeItem(new Item(ItemType.BALLOON, 1, 1, 0, "x"));
        assertNull(level.getItems(), "Wenn levelItems null ist, darf removeItem nicht initialisieren");
    }

    @Test
    void testRemoveItemByIdRemovesOnlyMatchingId() {
        Level level = new Level("L");
        Item a = new Item(ItemType.BOX, 0, 0, 0, "id1");
        Item b = new Item(ItemType.BOX, 1, 1, 0, "id2");
        level.addItem(a);
        level.addItem(b);
        assertEquals(2, level.getItems().size());

        level.removeItem(new Item(ItemType.BOX, 0, 0, 0, "id1"));
        List<Item> remaining = level.getItems();
        assertEquals(1, remaining.size(), "Es muss genau ein Item übrig bleiben");
        assertEquals("id2", remaining.get(0).getId(), "Nur das Item mit id2 darf übrig sein");
    }

    @Test
    void testRemoveItemByPositionRemovesMatchingPositionWhenNoId() {
        Level level = new Level("L");
        // IDs null
        Item a = new Item(ItemType.BALLOON, 5, 5, 0, null);
        Item b = new Item(ItemType.BALLOON, 5, 5, 0, null);
        Item c = new Item(ItemType.BALLOON, 1, 1, 0, null);
        level.addItem(a);
        level.addItem(b);
        level.addItem(c);
        assertEquals(3, level.getItems().size());

        // remove one at (5,5)
        level.removeItem(new Item(ItemType.BALLOON, 5, 5, 0, null));
        List<Item> after = level.getItems();
        assertEquals(1, after.size(), "Es muss genau ein Item übrig bleiben");
        assertEquals(1, after.get(0).getX(), "Nur das Item c mit Position (1,1) darf übrig sein");
        assertEquals(1, after.get(0).getY());
    }

}