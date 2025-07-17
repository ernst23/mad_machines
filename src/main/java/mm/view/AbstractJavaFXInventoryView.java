package mm.view;

import javafx.fxml.FXML;
import javafx.scene.control.ListView;
import mm.controller.InventoryController;
import mm.model.Item;
import mm.model.ItemType;

import java.util.List;

/**
 * An abstract base class for JavaFX-based inventory views, extending the
 * {@code JavaFXSimulationView} and implementing the {@code InventoryView} interface.
 * This class serves as a framework for managing and displaying inventory items
 * in JavaFX applications.
 * <p>
 * The {@code AbstractJavaFXInventoryView} provides default implementations for
 * common inventory features such as adding, clearing, refreshing, and selecting items.
 * It also supports setting a custom {@code ItemTypeCellFactory} for customizing
 * item displays and managing selection change events using a listener.
 * <p>
 * Error handling, GUI-specific customizations, and application-specific logic
 * should be implemented in subclasses.
 */
public abstract class AbstractJavaFXInventoryView
        extends JavaFXSimulationView
        implements InventoryView {

    @FXML
    protected ListView<ItemType> itemTypeList;

    // --- Standard-Implementierungen ---

    @Override
    public void updateItemAmount(ItemType itemType, int amount) {
        itemTypeList.refresh();
    }

    @Override
    public void clearItems() {
        itemTypeList.getItems().clear();
    }

    @Override
    public void addItem(ItemType itemType) {
        itemTypeList.getItems().add(itemType);
    }

    @Override
    public void setCellFactory(ItemTypeCellFactory cellFactory) {
        itemTypeList.setCellFactory(cellFactory);
    }

    @Override
    public void refreshDisplay() {
        itemTypeList.refresh();
    }

    @Override
    public ItemType getSelectedItemType() {
        return itemTypeList.getSelectionModel().getSelectedItem();
    }

    @Override
    public void setOnSelectionChangedListener(
            InventoryController.OnSelectionChangedListener listener) {

        itemTypeList.getSelectionModel().selectedItemProperty().addListener(
                (obs, oldVal, newVal) -> {
                    if (listener != null) listener.onSelectionChanged(newVal);
                });
    }

    // die meisten Views brauchen das nicht – leere Default-Impl.
    @Override
    public void initializeAllowedItemsList(List<Item> items) {
        int one = 1;
        one++;
    }
}
