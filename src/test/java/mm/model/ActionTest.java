package mm.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

/**
 * Unit tests for the Action class.
 */
class ActionTest {

    /**
     * getItemType returns the provided ItemType or null.
     */
    @Test
    void testGetItemType() {
        Item mockItem = mock(Item.class);
        Action withType = new Action(mockItem, "a", ItemType.PLANK, 1, 2);
        assertEquals(ItemType.PLANK, withType.getItemType());

        Action withoutType = new Action(mockItem, "b", null, 1, 2);
        assertNull(withoutType.getItemType());
    }

    /**
     * getActionType returns the provided actionType or null.
     */
    @Test
    void testGetActionType() {
        Item mockItem = mock(Item.class);
        Action a1 = new Action(mockItem, "update");
        assertEquals("update", a1.getActionType());

        Action a2 = new Action(mockItem, null);
        assertNull(a2.getActionType());
    }

    /**
     * getItem returns the associated Item or null.
     */
    @Test
    void testGetItem() {
        Item item = mock(Item.class);
        assertSame(item, new Action(item, "").getItem());
        assertNull(new Action(null, "").getItem());
    }

    /**
     * getItemBefore returns the provided previous Item or null.
     */
    @Test
    void testGetItemBefore() {
        Item i = mock(Item.class);
        Item before = mock(Item.class);
        assertSame(before, new Action(i, before, "t").getItemBefore());
        assertNull(new Action(i, null, "t").getItemBefore());
    }

    /**
     * previousAmount and newAmount getters return exactly the passed values, including zero.
     */
    @Test
    void testAmountGetters() {
        Item mockItem = mock(Item.class);
        Action withAmounts = new Action(mockItem, "t", ItemType.PLANK, 5, 10);
        assertEquals(Integer.valueOf(5), withAmounts.getPreviousAmount(), "getPreviousAmount muss den Wert 5 liefern");
        assertEquals(Integer.valueOf(10), withAmounts.getNewAmount(), "getNewAmount muss den Wert 10 liefern");

        Action zeroAmounts = new Action(mockItem, "t", ItemType.PLANK, 0, 0);
        assertEquals(Integer.valueOf(0), zeroAmounts.getPreviousAmount(), "getPreviousAmount muss 0 liefern bei 0-Eingabe");
        assertEquals(Integer.valueOf(0), zeroAmounts.getNewAmount(), "getNewAmount muss 0 liefern bei 0-Eingabe");
    }

    /**
     * getItemType returns the provided ItemType or null.
     */
    /**
     * hasAmountInfo returns true only when itemType, previousAmount and newAmount are non-null.
     */
    @Test
    void testHasAmountInfo() {
        Item mockItem = mock(Item.class);
        // all present
        Action full = new Action(mockItem, "t", ItemType.BALLOON, 1, 2);
        assertTrue(full.hasAmountInfo(), "hasAmountInfo muss true sein, wenn alle Felder vorhanden");
        // missing type
        Action noType = new Action(mockItem, "t", null, 1, 2);
        assertFalse(noType.hasAmountInfo(), "hasAmountInfo muss false sein, wenn itemType null");
    }
}
