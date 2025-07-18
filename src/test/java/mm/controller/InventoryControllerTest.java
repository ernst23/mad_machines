package mm.controller;

import mm.controller.InventoryController.OnSelectionChangedListener;
import mm.model.Item;
import mm.model.ItemType;
import mm.view.InventoryView;
import mm.view.ItemTypeCellFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Test class for the `InventoryController` class.
 * This class contains unit tests that verify the behavior of the `InventoryController`
 * and its interactions with the `InventoryView`. It uses a fake implementation of `InventoryView`
 * (`FakeInventoryView`) to simulate and observe controller behavior under different scenarios.
 */
class InventoryControllerTest {

    private FakeInventoryView view;
    private InventoryController controller;

    /**
     * This is a mock implementation of the {@link InventoryView} interface, used for testing purposes.
     * It provides functionality to simulate the behavior of an inventory view without actual UI components.
     */
    static class FakeInventoryView implements InventoryView {
        int clearCount;
        int refreshCount;
        List<ItemType> addedTypes;
        OnSelectionChangedListener selectionListener;
        ItemType selected = ItemType.BOX;
        Object cellFactory; // wir merken uns nur, dass es gesetzt wurde


        public void setCellFactory(Object factory) {
            this.cellFactory = factory;
        }

        /**
         * Updates the amount of a specific item type in the inventory view.
         * Allows for modifying the number of items of the specified type.
         *
         * @param itemType the {@link ItemType} to update. Represents the type of item, such as PLANK, BALL, or BOX.
         * @param amount   the new amount to be set for the specified {@code itemType}. Must be a non-negative integer.
         */
        @Override
        public void updateItemAmount(ItemType itemType, int amount) {

        }

        /**
         * Sets whether the amount field in the inventory view is editable.
         *
         * @param editable a boolean value indicating if the amount field should be editable.
         *                 If {@code true}, the field becomes editable; if {@code false}, it is read-only.
         */
        @Override
        public void setAmountEditable(boolean editable) {

        }

        /**
         * Clears all items in the inventory view.
         * Increments the internal counter to track the number of clear operations performed.
         */
        @Override
        public void clearItems() {
            clearCount++;
        }

        /**
         * Adds an item of the specified type to the inventory view.
         * This method keeps track of the added item types in an internal list.
         *
         * @param type the {@link ItemType} to be added to the inventory view.
         *             Represents the type of the item to be added, such as a plank, ball, or box.
         */
        @Override
        public void addItem(ItemType type) {
            // wir sammeln jedes Mal neu
            if (addedTypes == null) {
                addedTypes = new java.util.ArrayList<>();
            }
            addedTypes.add(type);
        }

        /**
         * Sets a custom cell factory for rendering items in the inventory view.
         * This method allows for specifying how each item type should be displayed
         * within the inventory.
         *
         * @param cellFactory the {@code ItemTypeCellFactory} instance to use for rendering the cells.
         *                    The provided factory determines the appearance and behavior
         *                    of each item type in the inventory view.
         */
        @Override
        public void setCellFactory(ItemTypeCellFactory cellFactory) {

        }

        /**
         * Updates the display of the inventory view.
         * Increments the internal refresh counter to track the number of times the display has been refreshed.
         */
        @Override
        public void refreshDisplay() {
            refreshCount++;
        }

        /**
         * Sets a listener to observe changes in the selected item type within the inventory.
         * The provided {@code OnSelectionChangedListener} will be notified whenever the selection changes.
         *
         * @param l the {@code OnSelectionChangedListener} instance that handles selection change events.
         *          Pass {@code null} to remove any existing listener.
         */
        @Override
        public void setOnSelectionChangedListener(OnSelectionChangedListener l) {
            this.selectionListener = l;
        }

        /**
         * Initializes the list of allowed items for the inventory view.
         *
         * @param items the list of items to be set as allowed items
         */
        @Override
        public void initializeAllowedItemsList(List<Item> items) {

        }

        /**
         * Returns the currently selected item type within the inventory view.
         *
         * @return the selected {@link ItemType}, representing the item type
         * currently chosen or highlighted in the inventory.
         */
        @Override
        public ItemType getSelectedItemType() {
            return selected;
        }
    }

    /**
     * Initializes the necessary components required for the test execution.
     * <p>
     * This method is executed before each test by the JUnit framework.
     * Specifically, it sets up a new instance of a `FakeInventoryView` and assigns it
     * to the `view` field of the test class. The `FakeInventoryView` serves as a mock
     * implementation of the `InventoryView` interface, allowing the tests to simulate
     * and verify interactions with the view component without relying on actual UI
     * elements or production logic.
     */
    @BeforeEach
    void init() {
        view = new FakeInventoryView();
    }

    /**
     * Tests the initialization of the allowed items list in sandbox mode.
     * <p>
     * This test verifies that the `initializeAllowedItemsList` method of the `InventoryController`
     * behaves as expected when the controller is in sandbox mode:
     * <p>
     * 1. Ensures the `clear` method of the view is called exactly once to reset the item list.
     * 2. Confirms that all possible `ItemType` values are added to the view exactly once.
     * 3. Validates that the internal list of allowed items in the controller is populated with the correct data,
     * where each item has an amount of zero and is marked as mutable.
     * <p>
     * Assertions:
     * - Verifies that the view's `clear` method is called exactly once.
     * - Validates that all item types (`ItemType.values()`) are present in the `addedTypes` list of the view.
     * - Checks that the internal list of allowed items contains all item types with the correct initial properties:
     * amount set to zero and mutability set to true.
     */
    @Test
    void initializeAllowedItems_sandboxMode_addsAllTypesWithZero() {
        controller = new InventoryController(view, true);
        controller.initializeAllowedItemsList(null);

        // clear() einmal
        assertEquals(1, view.clearCount);

        // alle ItemTypes einmal hinzugefügt
        List<ItemType> all = Arrays.asList(ItemType.values());
        assertEquals(all.size(), view.addedTypes.size());
        assertTrue(view.addedTypes.containsAll(all));

        // interne Liste korrekt befüllt
        List<Item> allowed = controller.getCurrentAllowedItems();
        assertEquals(all.size(), allowed.size());
        allowed.forEach(i -> {
            assertEquals(0, i.getAmount());
            assertTrue(i.isMutable());
        });
    }

    /**
     * Tests the initialization of the allowed items list in level mode with a predefined set of items.
     * <p>
     * This test verifies that the `initializeAllowedItemsList` method in the `InventoryController`
     * performs the following operations when the controller is in level mode:
     * <p>
     * 1. Ensures that the view's `clear` method is called exactly once to reset the existing item list.
     * 2. Confirms that only the specific item types from the provided preset list are added to the view.
     * 3. Validates that the internal list of allowed items in the controller matches the provided preset list.
     * <p>
     * Assertions:
     * - Verifies the invocation count of the `clear` method on the view.
     * - Checks that the `addItem` method on the view is called only with the item types from the preset list.
     * - Ensures the internal state of the controller's allowed items list accurately reflects the input preset.
     */
    @Test
    void initializeAllowedItems_levelMode_onlyGivenItems() {
        controller = new InventoryController(view, false);
        List<Item> preset = List.of(
                new Item(ItemType.BOX, 3),
                new Item(ItemType.PLANK, 5)
        );
        controller.initializeAllowedItemsList(preset);

        // clear() einmal
        assertEquals(1, view.clearCount);

        // nur die beiden Typen hinzugefügt
        assertEquals(2, view.addedTypes.size());
        assertTrue(view.addedTypes.containsAll(List.of(ItemType.BOX, ItemType.PLANK)));

        // interne Liste inhaltlich gleich preset
        assertEquals(preset, controller.getCurrentAllowedItems());
    }

    /**
     * Tests the functionality of updating the item amount display in the inventory controller.
     * <p>
     * This test ensures that the `updateItemAmountDisplay` method performs the following:
     * 1. Successfully modifies the item amount for a specific {@code ItemType}.
     * 2. Invokes the view's refresh method to reflect the updated amounts in the user interface.
     * <p>
     * Assertions include verifying that the view's `refreshCount` property is incremented as expected
     * when the method is called, indicating the view has been refreshed.
     */
    @Test
    void updateItemAmountDisplay_refreshesView() {
        controller = new InventoryController(view, true);

        // wir ignorieren cellFactory hier, Fokus auf refresh
        controller.updateItemAmountDisplay(ItemType.BOX, 7);
        assertEquals(1, view.refreshCount);
    }

    /**
     * Tests the functionality of updating the allowed item amount for a specific item type in the inventory controller.
     * <p>
     * This method verifies the following:
     * 1. Updates to the allowed item amount for a specific type correctly modify the internal state.
     * 2. The view's `refresh` method is invoked to reflect changes in the user interface.
     * 3. Any registered `OnAmountChangedListener` is appropriately notified with the correct item type and updated amount.
     * <p>
     * Assertions include:
     * - Ensuring the internal state of allowed items is accurately updated to reflect the new amount.
     * - Verifying the view's refresh method is invoked exactly once.
     * - Confirming the `OnAmountChangedListener` is triggered with the expected item type and updated amount.
     */
    @Test
    void updateAllowedItemAmount_updatesInternalAndNotifies() {
        controller = new InventoryController(view, true);
        controller.initializeAllowedItemsList(null);
        boolean[] called = {false};
        controller.setOnAmountChangedListener((type, amt) -> {
            called[0] = (type == ItemType.BOX && amt == 9);
        });

        // ändere BOX auf 9
        controller.updateAllowedItemAmount(ItemType.BOX, 9, controller.getCurrentAllowedItems());

        // internal aktualisiert?
        controller.getCurrentAllowedItems().stream()
                .filter(i -> i.getType() == ItemType.BOX)
                .findFirst()
                .ifPresent(i -> assertEquals(9, i.getAmount()));

        // view.refresh und listener gerufen
        assertEquals(1, view.refreshCount);
        assertTrue(called[0]);
    }

    /**
     * Tests the functionality of registering a selection listener and retrieving the selected item type.
     * <p>
     * This method verifies the following:
     * 1. When a selection listener is set on the controller, it is appropriately passed to the view.
     * 2. The controller's method to retrieve the selected item type correctly delegates the request to the view
     * and returns the expected value.
     * <p>
     * Assertions include:
     * - Ensuring the selection listener set on the controller is the same instance passed to the view.
     * - Confirming that the selected item type retrieved from the controller matches the value set in the view.
     */
    @Test
    void selectionListener_registrationAndGetSelected() {
        controller = new InventoryController(view, true);
        OnSelectionChangedListener l = itemType -> {
        };
        controller.setOnSelectionChangedListener(l);

        // wurde an die View weitergereicht?
        assertSame(l, view.selectionListener);

        // getSelectedItemType leitet durch
        view.selected = ItemType.DOMINO;
        assertEquals(ItemType.DOMINO, controller.getSelectedItemType());
    }
}
