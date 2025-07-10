package mm.view;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.util.Callback;
import mm.model.Item;
import mm.model.ItemType;
import mm.service.TextureService;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Factory für die Erstellung von ListCells für ItemTypes, die sowohl im Sandbox- als auch im Level-Modus verwendet werden können.
 */
public class ItemTypeCellFactory implements Callback<ListView<ItemType>, ListCell<ItemType>> {
    private final boolean editable;
    private final AmountChangeListener amountChangeListener;
    private final DragSetupHandler dragSetupHandler;
    private final Map<ItemType, Integer> itemAmounts = new HashMap<>();

    public interface AmountChangeListener {
        void onAmountChanged(ItemType itemType, int newAmount);
    }

    public interface DragSetupHandler {
        void setupDragDetection(ListCell<ItemType> cell);
    }

    public ItemTypeCellFactory(boolean editable, AmountChangeListener amountChangeListener,
                               DragSetupHandler dragSetupHandler) {
        this.editable = editable;
        this.amountChangeListener = amountChangeListener;
        this.dragSetupHandler = dragSetupHandler;
    }

    /**
     * Setzt die Anzahl für einen bestimmten ItemType.
     * Diese Methode wird vom InventoryController aufgerufen, um die Anzeige zu aktualisieren.
     *
     * @param itemType Der ItemType, dessen Anzahl gesetzt werden soll
     * @param amount   Die anzuzeigende Anzahl
     */
    public void setItemAmount(ItemType itemType, int amount) {
        itemAmounts.put(itemType, amount);
    }

    /**
     * Aktualisiert die Anzahlen für alle ItemTypes basierend auf einer Liste von Items.
     *
     * @param items Die Liste der Items, deren Anzahlen angezeigt werden sollen
     */
    public void updateItemAmounts(List<Item> items) {
        // Zurücksetzen der Map
        itemAmounts.clear();

        // Neue Werte setzen
        for (Item item : items) {
            itemAmounts.put(item.getType(), item.getAmount());
        }
    }

    @Override
    public ListCell<ItemType> call(ListView<ItemType> listView) {
        ListCell<ItemType> cell = new ListCell<ItemType>() {
            @Override
            protected void updateItem(ItemType itemType, boolean empty) {
                super.updateItem(itemType, empty);

                if (empty || itemType == null) {
                    setGraphic(null);
                    setText(null);
                    return;
                }

                // Haupt-Container für die Zelle
                HBox cellContainer = new HBox();
                cellContainer.setAlignment(Pos.CENTER_LEFT);
                cellContainer.setSpacing(5);

                // Linker Teil mit Item-Bild/Name
                VBox itemDisplay = new VBox();
                itemDisplay.setAlignment(Pos.CENTER);

                // Bild für den ItemType anzeigen
                Image image = TextureService.getImageOrNull(itemType);
                if (image != null) {
                    ImageView imageView = new ImageView(image);
                    imageView.setFitWidth(40);
                    imageView.setFitHeight(40);
                    imageView.setPreserveRatio(true);
                    itemDisplay.getChildren().add(imageView);
                } else {
                    Label nameLabel = new Label(itemType.name());
                    itemDisplay.getChildren().add(nameLabel);
                }

                // HBox für die Steuerelemente mit Platzhalter für Rechtsausrichtung
                HBox controlsBox = new HBox();
                controlsBox.setAlignment(Pos.CENTER_RIGHT);
                controlsBox.setSpacing(5);

                // Füllelement, um die Steuerelemente nach rechts zu schieben
                Region spacer = new Region();
                HBox.setHgrow(spacer, Priority.ALWAYS);

                // Anzahl und Steuerelemente
                int amount = itemAmounts.getOrDefault(itemType, 0);

                // Größere Anzeige für die Zahl
                Label amountLabel = new Label(String.valueOf(amount));
                amountLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");

                if (editable) {
                    Button minusButton = new Button("-");
                    minusButton.setStyle("-fx-font-size: 12px; -fx-padding: 2px 6px;");

                    Button plusButton = new Button("+");
                    plusButton.setStyle("-fx-font-size: 12px; -fx-padding: 2px 6px;");

                    minusButton.setOnAction(e -> {
                        if (amount > 0) {
                            amountChangeListener.onAmountChanged(itemType, amount - 1);
                        }
                        e.consume();
                    });

                    plusButton.setOnAction(e -> {
                        amountChangeListener.onAmountChanged(itemType, amount + 1);
                        e.consume();
                    });

                    // Steuerelemente hinzufügen
                    controlsBox.getChildren().addAll(minusButton, amountLabel, plusButton);
                } else {
                    // Nur die Anzahl anzeigen
                    controlsBox.getChildren().add(amountLabel);
                }

                // Alles zusammenstellen
                cellContainer.getChildren().addAll(itemDisplay, spacer, controlsBox);

                // Minimaler Abstand zum rechten Rand
                cellContainer.setPadding(new Insets(0, 10, 0, 0));

                setGraphic(cellContainer);
                setText(null);
            }
        };

        // Drag-Setup
        dragSetupHandler.setupDragDetection(cell);

        return cell;

    }

    public void setDefaultAmounts() {
        // Für alle ItemTypes einen Standardwert von 0 setzen
        for (ItemType type : ItemType.values()) {
            itemAmounts.put(type, 0);
        }
    }

}