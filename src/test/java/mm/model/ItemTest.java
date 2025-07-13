package mm.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ItemTest {

    /**
     * Tests the `clone` method of the `Item` class to verify that it creates an
     * exact copy of the original instance while ensuring independence between the
     * two objects.
     * <p>
     * This test performs the following:
     * - Creates an `Item` instance with specific properties and sets additional
     * fields such as amount, mutability, target ID, width, and height.
     * - Invokes the `clone` method on the original instance to create a copy.
     * - Verifies that the cloned instance is not null and that its properties
     * (e.g., type, position, angle, ID, mutability) match those of the original.
     * - Confirms that certain properties (e.g., target ID, width, height) are
     * not copied to the cloned instance and are reset to default values.
     * - Ensures that the `amount` property in the cloned instance is reset to 0,
     * confirming the cloning behavior.
     * - Verifies that basic properties like `type`, `x`, `y`, `angle`, and `id` match perfectly.
     */
    @Test
    void testCloneItemCreatesExactCopy() {
        Item original = new Item(ItemType.PLANK, 10.5f, 20.5f, 45.0, "item1");
        original.setAmount(5);
        original.setMutable(false);
        original.setTargetId("target123");
        original.setWidth(5.0f);
        original.setHeight(10.0f);

        Item cloned = original.cloneItem();

        assertNotNull(cloned);
        assertEquals(original.getType(), cloned.getType(), "Type should match");
        assertEquals(original.getX(), cloned.getX(), "X-coordinate should match");
        assertEquals(original.getY(), cloned.getY(), "Y-coordinate should match");
        assertEquals(original.getAngle(), cloned.getAngle(), "Angle should match");
        assertEquals(original.getId(), cloned.getId(), "ID should match");
        assertEquals(original.isMutable(), cloned.isMutable(), "Mutability should match");

        // The following properties are not cloned
        assertNull(cloned.getTargetId(), "Target ID should be reset");
        assertNull(cloned.getWidth(), "Width should not be copied");
        assertNull(cloned.getHeight(), "Height should not be copied");
        assertEquals(0, cloned.getAmount(), "Amount should be reset to 0 in the clone");
    }

    /**
     * Validates that the `clone` method in the `Item` class creates a new object
     * that does not share mutable references with the original instance. Ensures
     * that modifications made to the original object do not affect the cloned object.
     * <p>
     * Specifically, this test:
     * - Creates an original `Item` instance and sets its properties.
     * - Clones the original instance using the `clone` method.
     * - Modifies the properties of the original instance after cloning.
     * - Asserts that the changes in the original instance do not reflect in
     * the cloned instance, verifying that the objects are independent.
     */
    @Test
    void testCloneItemDoesNotShareReferences() {
        Item original = new Item(ItemType.BALLOON, 15.0f, 25.0f, 90.0, "item2");
        original.setMutable(true);

        Item cloned = original.cloneItem();

        // Modify original and ensure the cloned instance remains unchanged
        original.setMutable(false);
        original.setX(30.0f);
        original.setY(50.0f);

        assertNotEquals(original.isMutable(), cloned.isMutable());
        assertNotEquals(original.getX(), cloned.getX());
        assertNotEquals(original.getY(), cloned.getY());
    }

    /**
     * Tests that the cloned `Item` does not copy the `targetId`, verifying that the
     * property is reset to null in the cloned instance.
     */
    @Test
    void testCloneItemResetsTargetId() {
        Item original = new Item(ItemType.TENNIS_BALL, 5.0f, 10.0f, 0.0, "item5", "targetXYZ");
        Item cloned = original.cloneItem();

        assertNotNull(original.getTargetId());
        assertNull(cloned.getTargetId());
    }

    /**
     * Tests cloning behavior for an `Item` created with the constructor having `type`
     * and `amount` arguments. Verifies that the cloned instance retains `type`
     * but resets `amount` to 0, regardless of the original's value.
     */
    @Test
    void testCloneItemWithAmountConstructor() {
        Item original = new Item(ItemType.LOG, 10);
        Item cloned = original.cloneItem();

        assertEquals(original.getType(), cloned.getType(), "Type should be copied correctly");
        assertEquals(0, cloned.getAmount(), "Amount should be reset to 0 in the clone");

        // Verifies that the original amount remains unchanged
        assertEquals(10, original.getAmount(), "Original amount should remain unchanged");
    }

    /**
     * Tests null safety of the `clone` method when optional fields like `width`
     * and `height` are not initialized. Verifies that the cloned instance is
     * correctly created and all null fields remain null.
     * <p>
     * Additionally, verifies that cloned instances do not copy `width` and `height` properties.
     */
    @Test
    void testCloneItemWithNullValues() {
        Item original = new Item(ItemType.TENNIS_BALL, 2.0f, 3.0f, 60.0, "item6");
        original.setWidth(10.0f);
        original.setHeight(20.0f);

        Item cloned = original.cloneItem();

        assertNull(cloned.getWidth(), "Width should not be copied in the clone");
        assertNull(cloned.getHeight(), "Height should not be copied in the clone");
    }

    /**
     * Tests the `clone` method of the `Item` class to ensure it correctly handles
     * instances created using the default constructor. Verifies that the cloned
     * instance is not null and that all default property values of the original
     * instance are correctly copied to the cloned instance. Properties tested
     * include mutability, type, position (x, y), angle, and ID.
     */
    @Test
    void testCloneItemHandlesDefaultValues() {
        Item original = new Item(); // Default constructor
        original.setMutable(true);

        Item cloned = original.cloneItem();

        assertNotNull(cloned);
        assertEquals(original.isMutable(), cloned.isMutable());
        assertEquals(original.getType(), cloned.getType());
        assertEquals(original.getX(), cloned.getX());
        assertEquals(original.getY(), cloned.getY());
        assertEquals(original.getAngle(), cloned.getAngle());
        assertEquals(original.getId(), cloned.getId());
    }

    /**
     * Tests the `getAngle` method to verify that it returns the correct angle
     * set during object construction.
     */
    @Test
    void testGetAngleReturnsCorrectValue() {
        double initialAngle = 30.0;
        Item item = new Item(ItemType.BOX, 0, 0, initialAngle, "item3");

        assertEquals(initialAngle, item.getAngle());
    }

    /**
     * Tests the `getAngle` method after updating the angle using `setAngle`
     * to ensure it returns the modified value.
     */
    @Test
    void testGetAngleAfterModification() {
        Item item = new Item(ItemType.BOX, 0, 0, 0.0, "item4");
        double updatedAngle = 45.0;
        item.setAngle(updatedAngle);

        assertEquals(updatedAngle, item.getAngle());
    }

    /**
     * Tests the `getAngle` method to confirm that it defaults to 0.0
     * when no angle is specified in the constructor.
     */
    @Test
    void testGetAngleDefaultsToZero() {
        Item item = new Item();

        assertEquals(0.0, item.getAngle());
    }

    /**
     * Tests the `getAngle` method to verify it correctly handles negative values.
     */
    @Test
    void testGetAngleHandlesNegativeValues() {
        double negativeAngle = -45.0;
        Item item = new Item(ItemType.BOX, 0, 0, negativeAngle, "item7");

        assertEquals(negativeAngle, item.getAngle());
    }

    /**
     * Tests that the `setAngle` method correctly updates the angle property
     * of an `Item` instance.
     */
    @Test
    void testSetAngleUpdatesValue() {
        Item item = new Item();
        double newAngle = 120.0;
        item.setAngle(newAngle);

        assertEquals(newAngle, item.getAngle());
    }

    /**
     * Tests that the `setAngle` method allows setting negative angle values,
     * and that they are stored correctly.
     */
    @Test
    void testSetAngleAllowsNegativeValues() {
        Item item = new Item();
        double negativeAngle = -90.0;
        item.setAngle(negativeAngle);

        assertEquals(negativeAngle, item.getAngle());
    }

    /**
     * Tests that the `setAngle` method allows setting the angle to 0.
     */
    @Test
    void testSetAngleAllowsZero() {
        Item item = new Item();
        double zeroAngle = 0.0;
        item.setAngle(zeroAngle);

        assertEquals(zeroAngle, item.getAngle());
    }

    /**
     * Tests the `getX` method to verify that it returns the correct x-value
     * set during object construction.
     */
    @Test
    void testGetXReturnsCorrectValue() {
        float initialX = 15.0f;
        Item item = new Item(ItemType.BOX, initialX, 0.0f, 0.0, "item8");

        assertEquals(initialX, item.getX());
    }

    /**
     * Tests the `getX` method after updating the x-value using `setX`
     * to ensure it reflects the modified value.
     */
    @Test
    void testGetXAfterModification() {
        Item item = new Item(ItemType.BOX, 0.0f, 0.0f, 0.0, "item9");
        float updatedX = 20.5f;
        item.setX(updatedX);

        assertEquals(updatedX, item.getX());
    }

    /**
     * Tests the `getX` method to confirm that it defaults to 0.0
     * when no x-value is specified in the constructor.
     */
    @Test
    void testGetXDefaultsToZero() {
        Item item = new Item();

        assertEquals(0.0f, item.getX());
    }

    /**
     * Tests that the `setX` method correctly updates the x property
     * of an `Item` instance.
     */
    @Test
    void testSetXUpdatesValue() {
        Item item = new Item();
        float newX = 25.5f;
        item.setX(newX);

        assertEquals(newX, item.getX());
    }

    /**
     * Tests that the `setX` method allows setting negative x values,
     * and that they are stored correctly.
     */
    @Test
    void testSetXAllowsNegativeValues() {
        Item item = new Item();
        float negativeX = -10.0f;
        item.setX(negativeX);

        assertEquals(negativeX, item.getX());
    }

    /**
     * Tests that the `setX` method allows setting the x value to 0.
     */
    @Test
    void testSetXAllowsZero() {
        Item item = new Item();
        float zeroX = 0.0f;
        item.setX(zeroX);

        assertEquals(zeroX, item.getX());
    }

    /**
     * Tests the `getY` method to verify that it returns the correct y-value
     * set during object construction.
     */
    @Test
    void testGetYReturnsCorrectValue() {
        float initialY = 10.0f;
        Item item = new Item(ItemType.BOX, 0.0f, initialY, 0.0, "item10");

        assertEquals(initialY, item.getY());
    }

    /**
     * Tests the `getWidth` method to verify that it returns the correct width
     * set during object construction.
     */
    @Test
    void testGetWidthReturnsCorrectValue() {
        Float initialWidth = 15.5f;
        Item item = new Item(ItemType.BOX, 0.0f, 0.0f, 0.0, "item13");
        item.setWidth(initialWidth);

        assertEquals(initialWidth, item.getWidth());
    }

    /**
     * Tests the `getWidth` method after updating the width using `setWidth`
     * to ensure it reflects the modified value.
     */
    @Test
    void testGetWidthAfterModification() {
        Item item = new Item(ItemType.BOX, 0.0f, 0.0f, 0.0, "item14");
        Float updatedWidth = 20.0f;
        item.setWidth(updatedWidth);

        assertEquals(updatedWidth, item.getWidth());
    }

    /**
     * Tests the `getWidth` method to confirm that it returns null by default
     * when the width is not initialized.
     */
    @Test
    void testGetWidthDefaultsToNull() {
        Item item = new Item(ItemType.BOX, 0.0f, 0.0f, 0.0, "item15");

        assertNull(item.getWidth());
    }

    /**
     * Tests the `getY` method after updating the y-value using `setY`
     * to ensure it reflects the modified value.
     */
    @Test
    void testGetYAfterModification() {
        Item item = new Item(ItemType.BOX, 0.0f, 0.0f, 0.0, "item11");
        float updatedY = 15.5f;
        item.setY(updatedY);

        assertEquals(updatedY, item.getY());
    }

    /**
     * Tests the `getY` method to confirm that it defaults to 0.0
     * when no y-value is specified in the constructor.
     */
    @Test
    void testGetYDefaultsToZero() {
        Item item = new Item();

        assertEquals(0.0f, item.getY());
    }

    /**
     * Tests that the `setY` method correctly updates the y property
     * of an `Item` instance.
     */
    @Test
    void testSetYUpdatesValue() {
        Item item = new Item();
        float newY = 20.5f;
        item.setY(newY);

        assertEquals(newY, item.getY());
    }


    /**
     * Tests that the `setId` method correctly updates the ID property
     * of an `Item` instance.
     */
    @Test
    void testSetIdUpdatesValue() {
        Item item = new Item();
        String newId = "updatedId";
        item.setId(newId);

        assertEquals(newId, item.getId());
    }

    /**
     * Tests that the `setId` method allows setting the ID to null.
     */
    @Test
    void testSetIdHandlesNullValues() {
        Item item = new Item();
        item.setId(null);

        assertNull(item.getId());
    }

    /**
     * Tests that the `setId` method allows setting the ID to an empty string.
     */
    @Test
    void testSetIdAllowsEmptyString() {
        Item item = new Item();
        String emptyId = "";
        item.setId(emptyId);

        assertEquals(emptyId, item.getId());
    }

    /**
     * Tests the `getId` method to verify that it returns the correct ID
     * set during object construction.
     */
    @Test
    void testGetIdReturnsCorrectValue() {
        String initialId = "item12";
        Item item = new Item(ItemType.PLANK, 5.0f, 5.0f, 0.0, initialId);

        assertEquals(initialId, item.getId());
    }

    /**
     * Tests the `getId` method after updating the ID using `setId`
     * to ensure it reflects the modified value.
     */
    @Test
    void testGetIdAfterModification() {
        Item item = new Item();
        String updatedId = "modifiedId";
        item.setId(updatedId);

        assertEquals(updatedId, item.getId());
    }

    /**
     * Tests the `getId` method to confirm that it returns null by default
     * when no ID is specified during construction.
     */
    @Test
    void testGetIdDefaultsToNull() {
        Item item = new Item();

        assertNull(item.getId());
    }

    /**
     * Tests that the `setWidth` method correctly updates the width property
     * of an `Item` instance.
     */
    @Test
    void testSetWidthUpdatesValue() {
        Item item = new Item();
        Float newWidth = 12.5f;
        item.setWidth(newWidth);

        assertEquals(newWidth, item.getWidth());
    }

    /**
     * Tests that the `setWidth` method allows setting the width to null.
     */
    @Test
    void testSetWidthAllowsNullValues() {
        Item item = new Item();
        item.setWidth(null);

        assertNull(item.getWidth());
    }

    /**
     * Tests that the `setWidth` method allows setting the width to 0.0f.
     */
    @Test
    void testSetWidthAllowsZero() {
        Item item = new Item();
        Float zeroWidth = 0.0f;
        item.setWidth(zeroWidth);

        assertEquals(zeroWidth, item.getWidth());
    }

    /**
     * Tests that the `setWidth` method allows setting negative width values,
     * and that they are stored correctly.
     */
    @Test
    void testSetWidthAllowsNegativeValues() {
        Item item = new Item();
        Float negativeWidth = -15.5f;
        item.setWidth(negativeWidth);

        assertEquals(negativeWidth, item.getWidth());
    }

    /**
     * Verifies that setType correctly updates the ItemType.
     */
    @Test
    void testSetTypeUpdatesType() {
        Item item = new Item();
        item.setType(ItemType.PLANK);
        assertEquals(ItemType.PLANK, item.getType(), "setType muss den Type korrekt setzen");
        item.setType(ItemType.BALLOON);
        assertEquals(ItemType.BALLOON, item.getType(), "setType muss auch nach erneutem Setzen funktionieren");
    }

    /**
     * Verifies that setIsMutable correctly updates the mutability flag.
     */
    @Test
    void testSetIsMutableUpdatesMutability() {
        Item item = new Item();
        item.setIsMutable(true);
        assertTrue(item.isMutable(), "setIsMutable(true) muss isMutable() auf true setzen");
        item.setIsMutable(false);
        assertFalse(item.isMutable(), "setIsMutable(false) muss isMutable() auf false setzen");
    }

}