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

import java.util.List;

public class InventoryController {

    private final ListView<ItemType> itemTypeList;
    private final DragAndDropController dragAndDropController;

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

                    Image image = TextureService.getImageOrNull(itemType);
                    if (image != null) {
                        ImageView imageView = new ImageView(image);
                        imageView.setFitWidth(50);
                        imageView.setFitHeight(50);
                        imageView.setPreserveRatio(true);
                        setGraphic(imageView);
                        setText(null);
                    } else {
                        setGraphic(null);
                        setText(itemType.name());
                    }
                }
            };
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