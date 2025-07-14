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
     * Listener used to handle selection change events in the inventory controller.
     * The implementation of this listener is triggered whenever the selection of an
     * inventory item changes within the user interface.
     * <p>
     * This listener is invoked with the {@link ItemType} of the newly selected item.
     */
    private OnSelectionChangedListener selectionChangedListener;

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
     * Configures the {@code ListCell} factory for the {@code inventoryView} to define how individual cells in the list
     * are displayed and interacted with. This method serves as a setup for creating custom cell behavior and appearance
     * for items represented in the {@code inventoryView}.
     * <p>
     * The configuration leverages an instance of {@code ItemTypeCellFactory}, which is used to create dynamic and
     * customizable list cells. This factory is initialized with the following components:
     * <p>
     * 1. An editing mode flag ({@code editable}) which determines whether the cells are editable.
     * 2. An {@code AmountChangeListener}, responsible for updating item quantities when an amount change event occurs.
     * 3. A {@code DragSetupHandler}, enabling drag-and-drop functionalities on list cells.
     * <p>
     * The method internally performs the following actions:
     * <p>
     * - Implements an {@code AmountChangeListener} interface that listens to changes in item quantities. When an item
     * amount is modified, it updates the allowed item amounts and refreshes relevant data via the
     * {@link #updateAllowedItemAmount} method.
     * - Implements a {@code DragSetupHandler} for configuring drag-and-drop behavior via the
     * {@link dragAndDropController#setupDragDetection(ListCell)} method.
     * - Initializes an {@code ItemTypeCellFactory} instance with the above configurations and sets it
     * as the cell factory for the {@code inventoryView} using {@link inventoryView#setCellFactory}.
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
     * Initializes the list of allowed items for the inventory based on the provided list.
     * If the inventory is editable, missing item types are added with a default amount of zero.
     * If the inventory is not editable, only the provided items are used.
     * Additionally, updates the inventory view and item amounts in the associated cell factory.
     *
     * @param allowedItems the list of items to initialize the inventory with. If null or empty
     *                     and the inventory is editable, all item types are initialized with
     *                     default values.
     */
    public void initializeAllowedItemsList(List<Item> allowedItems) {
        inventoryView.clearItems();

        if (editable) {
            if (allowedItems == null || allowedItems.isEmpty()) {
                // Sandbox-Modus mit Standardwerten (alle ItemTypes mit Anzahl 0)
                this.currentAllowedItems = new ArrayList<>();

                for (ItemType type : ItemType.values()) {
                    inventoryView.addItem(type);

                    // Standard-Item mit 0 Stück erstellen
                    Item item = new Item(type, 0);
                    item.setIsMutable(true);
                    this.currentAllowedItems.add(item);
                }
            } else {
                // Sandbox-Modus mit vordefinierten Items aus geladenem Level
                this.currentAllowedItems = new ArrayList<>(allowedItems);

                // Alle ItemTypes hinzufügen, auch solche, die nicht in allowedItems sind
                for (ItemType type : ItemType.values()) {
                    inventoryView.addItem(type);

                    // Prüfe, ob der Typ bereits in den allowedItems vorhanden ist
                    boolean found = false;
                    for (Item item : this.currentAllowedItems) {
                        if (item.getType() == type) {
                            // Item ist bereits vorhanden, stellen wir sicher, dass es editierbar ist
                            item.setIsMutable(true);
                            found = true;
                            break;
                        }
                    }

                    // Wenn der Typ nicht gefunden wurde, füge ihn mit Anzahl 0 hinzu
                    if (!found) {
                        Item item = new Item(type, 0);
                        item.setIsMutable(true);
                        this.currentAllowedItems.add(item);
                    }
                }
            }
        } else {
            // Level-Modus - nur die vorgegebenen Items anzeigen
            this.currentAllowedItems = new ArrayList<>(allowedItems);

            for (Item item : allowedItems) {
                inventoryView.addItem(item.getType());
            }
        }

        // Wichtig: Die Anzahlen an die CellFactory übergeben
        cellFactory.updateItemAmounts(this.currentAllowedItems);
        inventoryView.initializeAllowedItemsList(currentAllowedItems);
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
    // Methode zum expliziten Aktualisieren der Anzahl eines Items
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
        this.selectionChangedListener = listener;
        inventoryView.setOnSelectionChangedListener(listener);
    }


    /**
     * Retrieves the current list of allowed items.
     *
     * @return a list of {@code Item} objects representing the currently allowed items
     */
    public List<Item> getCurrentAllowedItems() {
        return this.currentAllowedItems;
    }

}