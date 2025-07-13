package mm.view;

import mm.controller.InventoryController;
import mm.model.Item;
import mm.model.ItemType;

import java.util.List;

/**
 * Interface für eine Inventar-Ansicht, die sowohl im Sandbox- als auch im Level-Modus verwendet werden kann.
 * Definiert Methoden zur Anzeige und ggf. Bearbeitung von Inventar-Items.
 */
public interface InventoryView {
    /**
     * Aktualisiert die Anzeige eines bestimmten ItemTypes mit seiner verfügbaren Anzahl.
     *
     * @param itemType Der ItemType, dessen Anzeige aktualisiert werden soll
     * @param amount   Die aktuelle verfügbare Anzahl
     */
    void updateItemAmount(ItemType itemType, int amount);

    /**
     * Sets whether the amount of inventory items can be edited by the user.
     *
     * @param editable true if the amount should be editable, false if it should be read-only
     */
    void setAmountEditable(boolean editable);

    /**
     * Removes all items from the inventory view and clears the displayed item list.
     * This method is typically used to reset the inventory display, ensuring that
     * no items are currently visible to the user.
     */
    void clearItems();

    /**
     * Adds an item of the specified type to the inventory view.
     *
     * @param itemType the type of the item to be added
     */
    void addItem(ItemType itemType);

    /**
     * Sets a custom cell factory for displaying and rendering the inventory items.
     * The cell factory allows customization of how the {@link ItemType} objects
     * are represented within the view, including visual style and behavior.
     *
     * @param cellFactory an {@link ItemTypeCellFactory} instance responsible for creating
     *                    custom {@link } representations of {@link ItemType} objects
     */
    void setCellFactory(ItemTypeCellFactory cellFactory);

    /**
     * Refreshes the display of the inventory view. This method ensures that the current
     * state of the inventory view, including the items and their visual representations,
     * is updated and properly rendered to reflect any changes.
     */
    void refreshDisplay();

    /**
     * Retrieves the currently selected item type in the inventory view.
     *
     * @return the selected ItemType, or null if no item is currently selected
     */
    ItemType getSelectedItemType();

    /**
     * Sets a listener to handle selection change events within the inventory view.
     *
     * @param listener an instance of {@code InventoryController.OnSelectionChangedListener}
     *                 that will be notified when the selected item type changes
     */
    void setOnSelectionChangedListener(InventoryController.OnSelectionChangedListener listener);


    /**
     * Initialisiert die Liste der erlaubten Items im Inventory.
     * Wird vom Controller aufgerufen, um das View mit den aktuell
     * zulässigen Items zu bestücken.
     */
    void initializeAllowedItemsList(List<Item> items);

}