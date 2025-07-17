package mm.controller;

import mm.model.Item;
import mm.model.ItemType;
import mm.view.InventoryView;
import mm.view.ItemTypeCellFactory;

import java.util.ArrayList;
import java.util.List;

/**
 * The InventoryController class handles the interaction logic between the InventoryView,
 * managing items and their properties, and additional controllers like DragAndDropController.
 * It supports two modes: Sandbox mode and Level mode, where it manages allowed item types
 * and their states based on the context.
 */
public class InventoryController {
    /**
     * A reference to an {@link InventoryView} instance that acts as the user interface
     * for displaying and managing items in the inventory.
     * This can handle actions such as updating item amounts, enabling or disabling
     * item editing, and responding to selection changes.
     * <p>
     * It serves as a bridge between the inventory model and the visual representation,
     * allowing updates to be reflected in the UI.
     * <p>
     * This field is final and initialized via the constructor of the {@link InventoryController}.
     */
    private final InventoryView inventoryView;
    /**
     * The dragAndDropController is responsible for handling all drag-and-drop operations
     * within the InventoryController. It manages the logic required to enable and process
     * drag-and-drop interactions between inventory items and their corresponding views.
     * <p>
     * This variable operates as the core facilitator for setting up draggable inventory items,
     * handling drag events, and delegating interactions involving item movement or simulation-related
     * operations to the DragAndDropController class.
     */
    private final DragAndDropController dragAndDropController;
    /**
     * Represents the list of currently allowed items that can be managed or used
     * within the inventory system handled by the InventoryController class.
     * This list holds instances of the {@code Item} class and is initialized as
     * an empty list. It is designed to store items that are permitted for certain
     * operations in the inventory, such as placement or modification.
     */
    private List<Item> currentAllowedItems = new ArrayList<>();
    /**
     * Indicates whether the inventory is editable or read-only.
     * When set to true, the inventory allows modifications such as adding or removing items.
     * When set to false, the inventory operates in a read-only state, preventing any changes.
     */
    private boolean editable;
    /**
     * A factory instance of type {@link ItemTypeCellFactory} used to create custom ListCell elements
     * for displaying and interacting with {@link ItemType}s in the inventory view.
     * This factory is responsible for generating cells, optionally making them editable,
     * and managing item amounts and drag-and-drop behavior.
     * <p>
     * This variable is utilized in conjunction with the {@link InventoryView} component
     * and is configured to display the current state and facilitate user interaction with items.
     */
    private ItemTypeCellFactory cellFactory;

    /**
     * Listener interface for handling changes in the amount of a specific item type.
     * This listener is triggered whenever the quantity of an item is updated within the inventory.
     * It allows custom behavior to be defined in response to these changes.
     */
    private OnAmountChangedListener onAmountChangedListener;

    /**
     * Constructs an InventoryController instance, initializing its view, editability state,
     * and setting up a drag and drop controller and cell factory for list management.
     *
     * @param inventoryView an implementation of InventoryView to manage and display inventory items
     * @param editable      a boolean indicating whether the inventory items are editable
     */
    public InventoryController(InventoryView inventoryView, boolean editable) {
        this.inventoryView = inventoryView;
        this.editable = editable;
        this.dragAndDropController = new DragAndDropController();
        setupListCellFactory();
    }


    /**
     * Configures the cell factory for the inventory view, enabling integration with
     * the drag-and-drop controller and item amount editing functionality.
     * This method initializes the behaviors for each cell in the inventory list. It
     * sets up a listener to handle changes in item amounts and a handler to configure
     * drag-and-drop functionality on individual cells. The configured cell factory
     * is then applied to the inventory view.
     */
    private void setupListCellFactory() {
        ItemTypeCellFactory.AmountChangeListener amountChangeListener = (itemType, newAmount) -> {
            updateAllowedItemAmount(itemType, newAmount, this.currentAllowedItems);
        };

        ItemTypeCellFactory.DragSetupHandler dragSetupHandler =
                cell -> dragAndDropController.setupDragDetection(cell);

        cellFactory = new ItemTypeCellFactory(editable, amountChangeListener, dragSetupHandler);
        inventoryView.setCellFactory(cellFactory);
    }


    /**
     * Initializes the list of allowed items in the inventory based on the provided list.
     * The method updates the internal allowed items list and refreshes the inventory view
     * accordingly. Depending on the editability mode, it either initializes a default sandbox
     * setup, uses the provided allowed items for the sandbox, or configures the level mode.
     *
     * @param allowedItems the list of {@code Item} objects to initialize the inventory with.
     *                     If the list is null or empty and the inventory is editable,
     *                     a default sandbox setup is used.
     */
    public void initializeAllowedItemsList(List<Item> allowedItems) {
        inventoryView.clearItems();
        currentAllowedItems = new ArrayList<>();

        if (editable) {
            if (allowedItems == null || allowedItems.isEmpty()) {
                initSandboxDefaults();
            } else {
                initSandboxWith(allowedItems);
            }
        } else {
            initLevelMode(allowedItems);
        }

        cellFactory.updateItemAmounts(currentAllowedItems);
        inventoryView.initializeAllowedItemsList(currentAllowedItems);
    }

    /**
     * Initializes default values for the sandbox mode.
     * <p>
     * This method sets up the inventory with all item types, each with a default amount
     * of zero. The items are marked as mutable and added to the list of currently allowed items.
     * The inventory view is updated to include all item types.
     * <p>
     * It ensures that all item types defined in the {@code ItemType} enum are represented
     * in the sandbox mode, serving as a starting template or default configuration
     * for editable scenarios.
     */
    private void initSandboxDefaults() {
        // alle ItemTypes mit Menge 0 anlegen
        for (ItemType type : ItemType.values()) {
            inventoryView.addItem(type);
            Item item = new Item(type, 0);
            item.setIsMutable(true);
            currentAllowedItems.add(item);
        }
    }

    /**
     * Initializes the sandbox mode with a specified list of allowed items.
     * This method adds the given items to the current allowed items list while
     * also supplementing it to ensure all item types are represented.
     * If an item type is not already present in the allowed items, it is added
     * with a default mutable item. The inventory view is updated to reflect the changes.
     *
     * @param allowedItems the list of {@code Item} objects to initialize the sandbox with.
     */
    private void initSandboxWith(List<Item> allowedItems) {
        // vorgegebene plus fehlende Typen ergänzen
        currentAllowedItems.addAll(allowedItems);
        for (ItemType type : ItemType.values()) {
            if (currentAllowedItems.stream().noneMatch(i -> i.getType() == type)) {
                inventoryView.addItem(type);
                Item item = new Item(type, 0);
                item.setIsMutable(true);
                currentAllowedItems.add(item);
            } else {
                inventoryView.addItem(type);
            }
        }
    }

    /**
     * Initializes the level mode by displaying only the allowed items.
     * This method updates the inventory view to include the specified items
     * and maintains a record of the allowed items.
     *
     * @param allowedItems the list of {@code Item} objects that are allowed and should be displayed in the inventory view
     */
    private void initLevelMode(List<Item> allowedItems) {
        // nur die gelieferten Items anzeigen
        for (Item item : allowedItems) {
            inventoryView.addItem(item.getType());
            currentAllowedItems.add(item);
        }
    }


    /**
     * Updates the allowed amount of a specific item type in the list of allowed items.
     * This method ensures the item's amount is updated in the internal data structure,
     * updates any relevant UI through the view, and notifies any listeners about the change.
     *
     * @param type         The type of the item whose allowed amount is to be updated.
     * @param newAmount    The new allowed amount to be set for the specified item type.
     * @param allowedItems The list of items identifying allowed items in the inventory.
     */
    void updateAllowedItemAmount(ItemType type, int newAmount, List<Item> allowedItems) {
        // Aktualisiere das Item in der Liste
        for (Item item : this.currentAllowedItems) {
            if (item.getType() == type) {
                item.setAmount(newAmount);
                break;
            }
        }

        // Aktualisiere die Anzeige in der CellFactory
        cellFactory.setItemAmount(type, newAmount);

        // Benachrichtige den Controller (falls nötig)
        if (onAmountChangedListener != null) {
            onAmountChangedListener.onAmountChanged(type, newAmount);
        }

        // Aktualisiere die Anzeige über das View-Interface
        inventoryView.refreshDisplay();
    }


    /**
     * An interface to define a callback method that is triggered when the amount of a specific
     * item type changes.
     */
    // Callback-Interface und Setter
    public interface OnAmountChangedListener {
        /**
         * Called whenever the amount of a specific item type changes.
         *
         * @param type      The type of item whose amount has changed. It must be a valid {@link ItemType}.
         * @param newAmount The new amount of the specified item type. This value represents the updated quantity.
         */
        void onAmountChanged(ItemType type, int newAmount);
    }


    /**
     * Sets a listener to be notified whenever the amount of an item changes.
     *
     * @param listener the listener to be triggered when an item's amount is updated.
     *                 The listener should implement the OnAmountChangedListener interface.
     */
    public void setOnAmountChangedListener(OnAmountChangedListener listener) {
        this.onAmountChangedListener = listener;
    }

    /**
     * Updates the display of the item amount for the specified item type.
     * This method ensures that the UI reflects the current amount of the given item type
     * by updating the internal data and refreshing the display.
     *
     * @param type   The type of the item whose amount display needs to be updated.
     * @param amount The new amount of the specified item type to be displayed.
     */
    public void updateItemAmountDisplay(ItemType type, int amount) {
        cellFactory.setItemAmount(type, amount);
        inventoryView.refreshDisplay();
    }


    /**
     * Retrieves the currently selected item type in the inventory.
     *
     * @return the selected {@code ItemType}, or {@code null} if no item type is selected.
     */
    public ItemType getSelectedItemType() {
        return inventoryView.getSelectedItemType();
    }


    /**
     * The OnSelectionChangedListener interface provides a callback mechanism to notify
     * when the selected item type in an inventory changes. This interface is typically
     * used for scenarios where updates or actions need to be triggered in response
     * to changes in the inventory selection by the user or programmatically.
     * <p>
     * Implementers of this interface should define behavior in the {@code onSelectionChanged}
     * method, which is invoked whenever the currently selected item type is updated.
     */
    public interface OnSelectionChangedListener {
        /**
         * This method is invoked when the selected item type changes.
         * It serves as a callback to handle updates or actions based on
         * the newly selected item type.
         *
         * @param itemType the newly selected item type, represented as an instance of {@code ItemType}.
         */
        void onSelectionChanged(ItemType itemType);
    }


    /**
     * Sets a listener that will be notified when the selection in the inventory changes.
     * The provided listener will be invoked whenever the selected item type is updated.
     *
     * @param listener the listener to notify when the selection changes.
     *                 Must implement the {@link OnSelectionChangedListener} interface.
     */
    public void setOnSelectionChangedListener(OnSelectionChangedListener listener) {
        /*
         * Listener used to handle selection change events in the inventory controller.
         * The implementation of this listener is triggered whenever the selection of an
         * inventory item changes within the user interface.
         * <p>
         * This listener is invoked with the {@link ItemType} of the newly selected item.
         */
        inventoryView.setOnSelectionChangedListener(listener);
    }


    /**
     * Retrieves the current list of items that are allowed in the inventory.
     *
     * @return a list of {@code Item} objects representing the currently allowed items in the inventory.
     */
    public List<Item> getCurrentAllowedItems() {
        return this.currentAllowedItems;
    }

}