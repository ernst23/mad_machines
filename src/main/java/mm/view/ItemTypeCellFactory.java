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
    /**
     * Indicates whether the cell factory should allow editing of item amounts.
     * If set to {@code true}, the corresponding UI components will enable user interactions
     * allowing modification of inventory item amounts. If set to {@code false}, item amounts
     * will be displayed as read-only.
     */
    private final boolean editable;
    /**
     * An immutable listener for monitoring changes in item amounts.
     * The listener is notified whenever an item's amount is updated.
     * <p>
     * This instance is utilized internally by the {@link ItemTypeCellFactory}
     * to handle and propagate updates to item amounts, allowing for
     * synchronization or custom behavior when amounts are modified.
     * <p>
     * The associated implementation should ensure that appropriate
     * actions or updates are triggered based on the changes in the item
     * amounts.
     */
    private final AmountChangeListener amountChangeListener;
    /**
     * A handler responsible for setting up drag detection functionality for list cells.
     * This handler is used to configure the drag-and-drop behavior within the list view,
     * enabling users to initiate drag operations by interacting with individual list cells.
     * The specific drag detection logic is implemented by the provided DragSetupHandler interface.
     */
    private final DragSetupHandler dragSetupHandler;
    /**
     * A mapping of item types to their corresponding available quantities.
     * This map is used to track the current inventory amounts for different
     * {@link ItemType}s in the context of the application. The keys in this
     * map represent specific item types, while the values represent their
     * respective counts.
     * <p>
     * This field is immutable (final), ensuring that the reference to the
     * map cannot be modified. However, the contents of the map can still
     * be updated, such as adding, updating, or removing mappings, provided
     * proper methods interact with this field.
     */
    private final Map<ItemType, Integer> itemAmounts = new HashMap<>();

    /**
     * Represents a listener interface for monitoring and responding to changes
     * in the quantity of a specific {@link ItemType}. Implementations of this
     * interface are invoked whenever the amount of an item is updated.
     */
    public interface AmountChangeListener {
        /**
         * Invoked when the amount of a specific item type changes. This method is typically
         * called to notify that the inventory or quantity of an item has been updated.
         *
         * @param itemType  the type of the item whose amount has changed
         * @param newAmount the new amount of the specified item type
         */
        void onAmountChanged(ItemType itemType, int newAmount);
    }

    /**
     * Interface used to define behavior for setting up drag-and-drop functionality
     * within a {@link ListCell}. Implementations of this interface provide the
     * logic required to enable drag detection for cells in a {@link ListView}
     * with items of type {@link ItemType}.
     */
    public interface DragSetupHandler {
        /**
         * Sets up drag-and-drop functionality for the specified {@link ListCell}.
         * This method enables dragging of items represented by the given cell,
         * allowing for interaction and manipulation of items of type {@link ItemType}.
         *
         * @param cell the {@link ListCell} for which drag detection is to be set up;
         *             represents a single item in the {@link ListView} of type {@link ItemType}
         */
        void setupDragDetection(ListCell<ItemType> cell);
    }

    /**
     * Constructs an ItemTypeCellFactory instance with the specified configurations.
     *
     * @param editable             indicates whether the cell factory allows editing of item amounts
     * @param amountChangeListener a listener for handling changes in item amounts
     * @param dragSetupHandler     a handler for setting up drag-and-drop functionality for items
     */
    public ItemTypeCellFactory(boolean editable, AmountChangeListener amountChangeListener,
                               DragSetupHandler dragSetupHandler) {
        this.editable = editable;
        this.amountChangeListener = amountChangeListener;
        this.dragSetupHandler = dragSetupHandler;
    }

    /**
     * Sets the amount of a specific item type in the inventory.
     *
     * @param itemType the type of item for which the amount is being set
     * @param amount   the new amount to be set for the specified item type
     */
    public void setItemAmount(ItemType itemType, int amount) {
        itemAmounts.put(itemType, amount);
    }

    /**
     * Updates the item amounts in the internal data structure by clearing
     * the current values and then setting new values based on the provided list of items.
     *
     * @param items a list of {@code Item} objects whose types and amounts are used
     *              to populate the internal data structure
     */
    public void updateItemAmounts(List<Item> items) {
        // Zurücksetzen der Map
        itemAmounts.clear();

        // Neue Werte setzen
        for (Item item : items) {
            itemAmounts.put(item.getType(), item.getAmount());
        }
    }

    /**
     * Baut eine JavaFX-{@link ListCell} für einen {@link ItemType} inkl. Icon,
     * Mengenanzeige und optionalen +/- Buttons (wenn {@link #editable} true ist).
     * <p>
     * Die komplette Zellstruktur (Layout, Controls, Event-Handler) liegt bewusst
     * gebündelt in dieser Methode, weil JavaFX-Cell-Factories idiomatisch eine
     * anonyme {@code ListCell} erzeugen. Ein aggressive Herausziehen vieler
     * Hilfsmethoden würde:
     * <ul>
     *   <li>das Lesen / schnelle UI-Tuning im Praktikum erschweren,</li>
     *   <li>die Bindung an innere Variablen (editable, Listener) fragmentieren,</li>
     *   <li>und Performance nicht messbar verbessern (Zellen sind wenige & werden recycelt).</li>
     * </ul>
     * Daher unterdrücken wir die PMD-NCSS-Warnung lokal.
     *
     * @param listView ListView, für die Zellen erzeugt werden
     * @return konfigurierte ListCell für {@link ItemType}
     */
    @SuppressWarnings("PMD.NcssCount")
    // UI-Zellenaufbau bewusst inline; Aufsplitten verschlechtert Lesbarkeit & Wartbarkeit im Praktikumskontext.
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

    /**
     * Sets default amounts of all {@link ItemType}s to 0.
     * This method initializes or resets the {@code itemAmounts} map,
     * ensuring that each {@link ItemType} is assigned a default value of 0.
     */
    public void setDefaultAmounts() {
        // Für alle ItemTypes einen Standardwert von 0 setzen
        for (ItemType type : ItemType.values()) {
            itemAmounts.put(type, 0);
        }
    }

}