package mm.view;

import javafx.fxml.FXML;
import javafx.scene.control.ListView;
import mm.controller.InventoryController;
import mm.controller.LevelController;
import mm.model.Item;
import mm.model.ItemType;

import java.util.List;

/**
 * JavaFX-spezifische Implementierung der Level-Ansicht.
 * Erweitert die JavaFXSimulationView und fügt Level-spezifische UI-Elemente hinzu.
 */
public class JavaFXLevelView extends JavaFXSimulationView implements InventoryView {
    /**
     * Represents a JavaFX ListView component specifically designed to display
     * and manage a collection of {@link ItemType} elements. This list is used in
     * the level view context to showcase available item types within a game level.
     * <p>
     * The list provides the ability to:
     * - Add or remove specific item types.
     * - Refresh the display to reflect updated data.
     * - Select an item type, with support for notifying listeners of selection changes.
     * - Display custom item representations using a cell factory.
     * <p>
     * This component is intended to be managed and populated by a corresponding
     * level controller, and interacts heavily with the inventory system.
     */
    @FXML
    private ListView<ItemType> itemTypeList;

    /**
     * Manages the logic and data handling for the level view in the application.
     * This controller is responsible for initializing, interacting with, and
     * managing the various aspects of the level, including its inventory view
     * and associated navigation services.
     * <p>
     * Acts as the primary controller instance for the LevelView UI, handling
     * operations such as loading levels, inventory management, and input
     * synchronization.
     */
    private LevelController levelController;

    /**
     * Initialisiert die Ansicht und erstellt den LevelController.
     */
    @FXML
    public void initialize() {
        levelController = new LevelController();

        // 1) Controller ↔ View koppeln (setzt SimulationView)
        setController(levelController);

        // 2) InventoryView injizieren
        levelController.setInventoryView(this);

        // 3) Eventuell NavigationService übergeben, falls du es hier setzt:
        // levelController.setNavigationService(navigationService);

        // 4) Controller initialisieren
        levelController.initialize();
    }

    /**
     * Setzt den NavigationService für diese View.
     *
     * @param navigationService Der zu verwendende NavigationService
     */
    public void setNavigationService(NavigationService navigationService) {
        if (levelController != null) {
            levelController.setNavigationService(navigationService);
        }
    }

    /**
     * Lädt ein Level mit dem angegebenen Namen.
     *
     * @param levelName Der Name des zu ladenden Levels
     */
    public void loadLevel(String levelName) {
        if (levelController != null) {
            levelController.loadLevel(levelName);
        }
    }

    /**
     * Updates the display of the specified item type with the given amount.
     * This method refreshes the inventory view to reflect changes in the item count.
     *
     * @param itemType The type of item whose display should be updated.
     * @param amount   The new amount of the specified item to display.
     */
    @Override
    public void updateItemAmount(ItemType itemType, int amount) {
        // Aktualisiere die Anzeige für das Item im itemTypeList
        itemTypeList.refresh();
    }

    /**
     * Sets whether the amount of inventory items can be edited by the user.
     * In level mode, the amount is always non-editable regardless of the parameter value.
     *
     * @param editable true if the amount should be editable, false if it should be read-only
     */
    @Override
    public void setAmountEditable(boolean editable) {
        // Im Level-Modus immer nicht editierbar (obwohl die Methode aufgerufen wird)
    }

    /**
     * Clears all items from the inventory view by removing all entries from the
     * underlying item list. This operation resets the displayed items in the
     * inventory, leaving it empty.
     */
    @Override
    public void clearItems() {
        itemTypeList.getItems().clear();
    }

    /**
     * Adds an item of the specified type to the inventory view.
     *
     * @param itemType the type of the item to be added
     */
    @Override
    public void addItem(ItemType itemType) {
        itemTypeList.getItems().add(itemType);
    }

    /**
     * Sets the cell factory for the inventory view, allowing customization of
     * how items are displayed within the list. The provided cell factory
     * determines the appearance and behavior of individual cells in the list.
     *
     * @param cellFactory The cell factory to be used for creating and configuring
     *                    the cells in the inventory list.
     */
    @Override
    public void setCellFactory(ItemTypeCellFactory cellFactory) {
        itemTypeList.setCellFactory(cellFactory);
    }

    /**
     * Refreshes the display of the inventory view. This method ensures that the current
     * state of the item type list is updated and properly rendered to reflect any changes
     * in the inventory or its content.
     */
    @Override
    public void refreshDisplay() {
        itemTypeList.refresh();
    }

    /**
     * Retrieves the currently selected item type from the inventory view's selection model.
     *
     * @return the selected ItemType, or null if no item is currently selected
     */
    @Override
    public ItemType getSelectedItemType() {
        return itemTypeList.getSelectionModel().getSelectedItem();
    }

    /**
     * Sets a listener to handle selection changes in the inventory view. When the selected item changes,
     * the provided listener's `onSelectionChanged` method will be invoked with the newly selected item.
     *
     * @param listener the listener to be invoked upon selection changes in the inventory view.
     *                 If null, no action will be performed on selection change.
     */
    @Override
    public void setOnSelectionChangedListener(InventoryController.OnSelectionChangedListener listener) {
        itemTypeList.getSelectionModel().selectedItemProperty().addListener(
                (observable, oldValue, newValue) -> {
                    if (listener != null) {
                        listener.onSelectionChanged(newValue);
                    }
                }
        );
    }

    @Override
    public void initializeAllowedItemsList(List<Item> items) {
    }

}
