package mm.controller;

import javafx.scene.control.ListView;
import mm.model.Item;
import mm.model.ItemType;
import mm.view.ItemTypeCellFactory;

import java.util.ArrayList;
import java.util.List;

public class InventoryController {
    private final ListView<ItemType> itemTypeList;
    private final DragAndDropController dragAndDropController;
    private List<Item> currentAllowedItems = new ArrayList<>();
    private boolean editable;
    private ItemTypeCellFactory cellFactory;


    public InventoryController(ListView<ItemType> itemTypeList, boolean editable) {
        this.itemTypeList = itemTypeList;
        this.editable = editable;
        this.dragAndDropController = new DragAndDropController();
        setupListCellFactory();
    }

    private void setupListCellFactory() {
        ItemTypeCellFactory.AmountChangeListener amountChangeListener = (itemType, newAmount) -> {
            updateAllowedItemAmount(itemType, newAmount, this.currentAllowedItems);
        };

        ItemTypeCellFactory.DragSetupHandler dragSetupHandler =
                cell -> dragAndDropController.setupDragDetection(cell);

        cellFactory = new ItemTypeCellFactory(editable, amountChangeListener, dragSetupHandler);
        itemTypeList.setCellFactory(cellFactory);
    }


    /**
     * Initialisiert die Liste der erlaubten Items für das UI.
     * Im Level-Modus werden nur die erlaubten Items angezeigt.
     * Im Sandbox-Modus werden alle verfügbaren ItemTypes angezeigt.
     *
     * @param allowedItems Die Liste der erlaubten Items oder null für alle im Sandbox-Modus
     */
    public void initializeAllowedItemsList(List<Item> allowedItems) {
        itemTypeList.getItems().clear();

        if (editable) {
            if (allowedItems == null || allowedItems.isEmpty()) {
                // Sandbox-Modus mit Standardwerten (alle ItemTypes mit Anzahl 0)
                this.currentAllowedItems = new ArrayList<>();

                for (ItemType type : ItemType.values()) {
                    itemTypeList.getItems().add(type);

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
                    itemTypeList.getItems().add(type);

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
                itemTypeList.getItems().add(item.getType());
            }
        }

        // Wichtig: Die Anzahlen an die CellFactory übergeben
        cellFactory.updateItemAmounts(this.currentAllowedItems);
    }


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

        // Aktualisiere die Anzeige
        itemTypeList.refresh();
    }


    // Callback-Interface und Setter
    public interface OnAmountChangedListener {
        void onAmountChanged(ItemType type, int newAmount);
    }

    private OnAmountChangedListener onAmountChangedListener;

    public void setOnAmountChangedListener(OnAmountChangedListener listener) {
        this.onAmountChangedListener = listener;
    }

    // Methode zum expliziten Aktualisieren der Anzahl eines Items
    public void updateItemAmountDisplay(ItemType type, int amount) {
        cellFactory.setItemAmount(type, amount);
        itemTypeList.refresh();
    }


    /**
     * Gibt den aktuell in der ListView ausgewählten ItemType zurück.
     *
     * @return Der aktuell ausgewählte ItemType oder null, wenn nichts ausgewählt ist
     */
    public ItemType getSelectedItemType() {
        return itemTypeList.getSelectionModel().getSelectedItem();
    }

    public interface OnSelectionChangedListener {
        void onSelectionChanged(ItemType itemType);
    }

    private OnSelectionChangedListener selectionChangedListener;

    public void setOnSelectionChangedListener(OnSelectionChangedListener listener) {
        this.selectionChangedListener = listener;

        // Listener für die ListView einrichten
        itemTypeList.getSelectionModel().selectedItemProperty().addListener(
                (observable, oldValue, newValue) -> {
                    if (selectionChangedListener != null) {
                        selectionChangedListener.onSelectionChanged(newValue);
                    }
                }
        );
    }

    /**
     * Gibt die aktuelle Liste der erlaubten Items zurück.
     *
     * @return Die Liste der aktuellen erlaubten Items
     */
    public List<Item> getCurrentAllowedItems() {
        return this.currentAllowedItems;
    }

}