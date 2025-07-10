package mm.controller;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import mm.model.Item;
import mm.model.ItemType;
import mm.service.TextureService;

import java.util.ArrayList;
import java.util.List;

public class InventoryController {

    private final ListView<ItemType> itemTypeList;
    private final DragAndDropController dragAndDropController;

    private List<Item> currentAllowedItems = new ArrayList<>();


    public InventoryController(ListView<ItemType> itemTypeList) {
        this.itemTypeList = itemTypeList;
        this.dragAndDropController = new DragAndDropController();
    }

    public void initializeItemTypes() {
        itemTypeList.getItems().addAll(ItemType.values());
        itemTypeList.getSelectionModel().selectFirst();
        setupListCellFactory();
    }

    public void initializeAllowedItemsList(List<Item> allowedItems) {
        this.currentAllowedItems = allowedItems;

        ObservableList<ItemType> itemChoices = FXCollections.observableArrayList();
        for (Item allowed : allowedItems) {
            itemChoices.add(allowed.getType());
        }

        itemTypeList.setItems(itemChoices);
        setupListCellFactory();
    }

    private void setupListCellFactory() {
        itemTypeList.setCellFactory(listView -> {
            ListCell<ItemType> cell = new ListCell<ItemType>() {
                @Override
                protected void updateItem(ItemType itemType, boolean empty) {
                    super.updateItem(itemType, empty);

                    if (empty || itemType == null) {
                        setGraphic(null);
                        setText(null);
                        return;
                    }

                    // Finde die verbleibende Anzahl für diesen ItemType
                    int remainingItems = 0;
                    for (Item allowedItem : currentAllowedItems) {
                        if (allowedItem.getType() == itemType) {
                            remainingItems = allowedItem.getAmount();
                            break;
                        }
                    }

                    // Bestehende Bildanzeige-Logik beibehalten
                    Image image = TextureService.getImageOrNull(itemType);
                    if (image != null) {
                        ImageView imageView = new ImageView(image);
                        imageView.setFitWidth(50);
                        imageView.setFitHeight(50);
                        imageView.setPreserveRatio(true);
                        setGraphic(imageView);

                        // Anstelle von setText(null) zeigen wir jetzt die Anzahl an
                        setText(" " + remainingItems);
                    } else {
                        setGraphic(null);
                        // Den ItemType-Namen zusammen mit der Anzahl anzeigen
                        setText(itemType.name() + " (" + remainingItems + ")");
                    }
                }
            };
            // Bestehende Drag-and-Drop-Funktionalität beibehalten
            dragAndDropController.setupDragDetection(cell);
            return cell;
        });
    }

    public void updateAllowedItemAmount(ItemType type, int newAmount, List<Item> allowedItems) {
        for (Item item : allowedItems) {
            if (item.getType() == type) {
                item.setAmount(newAmount);

                if (newAmount == 0) {
                    itemTypeList.getItems().remove(type);
                } else if (!itemTypeList.getItems().contains(type)) {
                    itemTypeList.getItems().add(type);
                    itemTypeList.getSelectionModel().select(type);
                }
                break;
            }
        }

        // Die lokale Kopie aktualisieren
        this.currentAllowedItems = allowedItems;
        
        itemTypeList.refresh();
        if (!itemTypeList.getItems().isEmpty() &&
                itemTypeList.getSelectionModel().getSelectedItem() == null) {
            itemTypeList.getSelectionModel().selectFirst();
        }
    }

    public ItemType getSelectedItemType() {
        return itemTypeList.getSelectionModel().getSelectedItem();
    }

    public void clear() {
        itemTypeList.getItems().clear();
    }
}