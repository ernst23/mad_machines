package mm.view;

import mm.controller.InventoryController;
import mm.model.ItemType;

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
     * Setzt, ob die Bearbeitung der Item-Anzahl möglich sein soll.
     * Im Sandbox-Modus sollte dies true sein, im Level-Modus false.
     *
     * @param editable Ob die Bearbeitung der Anzahl erlaubt ist
     */
    void setAmountEditable(boolean editable);

    void clearItems();

    void addItem(ItemType itemType);

    void setCellFactory(ItemTypeCellFactory cellFactory);

    void refreshDisplay();

    ItemType getSelectedItemType();

    void setOnSelectionChangedListener(InventoryController.OnSelectionChangedListener listener);


}