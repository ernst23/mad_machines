package mm.controller;

import mm.controller.InventoryController.OnSelectionChangedListener;
import mm.model.Item;
import mm.model.ItemType;
import mm.view.InventoryView;
import mm.view.ItemTypeCellFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class InventoryControllerTest {

    private FakeInventoryView view;
    private InventoryController controller;

    static class FakeInventoryView implements InventoryView {
        int clearCount;
        int refreshCount;
        List<ItemType> addedTypes;
        OnSelectionChangedListener selectionListener;
        ItemType selected = ItemType.BOX;
        Object cellFactory; // wir merken uns nur, dass es gesetzt wurde


        public void setCellFactory(Object factory) {
            this.cellFactory = factory;
        }

        @Override
        public void updateItemAmount(ItemType itemType, int amount) {

        }

        @Override
        public void setAmountEditable(boolean editable) {

        }

        @Override
        public void clearItems() {
            clearCount++;
        }

        @Override
        public void addItem(ItemType type) {
            // wir sammeln jedes Mal neu
            if (addedTypes == null) {
                addedTypes = new java.util.ArrayList<>();
            }
            addedTypes.add(type);
        }

        @Override
        public void setCellFactory(ItemTypeCellFactory cellFactory) {

        }

        @Override
        public void refreshDisplay() {
            refreshCount++;
        }

        @Override
        public void setOnSelectionChangedListener(OnSelectionChangedListener l) {
            this.selectionListener = l;
        }

        @Override
        public void initializeAllowedItemsList(List<Item> items) {

        }

        @Override
        public ItemType getSelectedItemType() {
            return selected;
        }
    }

    @BeforeEach
    void init() {
        view = new FakeInventoryView();
    }

    @Test
    void initializeAllowedItems_sandboxMode_addsAllTypesWithZero() {
        controller = new InventoryController(view, true);
        controller.initializeAllowedItemsList(null);

        // clear() einmal
        assertEquals(1, view.clearCount);

        // alle ItemTypes einmal hinzugefügt
        List<ItemType> all = Arrays.asList(ItemType.values());
        assertEquals(all.size(), view.addedTypes.size());
        assertTrue(view.addedTypes.containsAll(all));

        // interne Liste korrekt befüllt
        List<Item> allowed = controller.getCurrentAllowedItems();
        assertEquals(all.size(), allowed.size());
        allowed.forEach(i -> {
            assertEquals(0, i.getAmount());
            assertTrue(i.isMutable());
        });
    }

    @Test
    void initializeAllowedItems_levelMode_onlyGivenItems() {
        controller = new InventoryController(view, false);
        List<Item> preset = List.of(
                new Item(ItemType.BOX, 3),
                new Item(ItemType.PLANK, 5)
        );
        controller.initializeAllowedItemsList(preset);

        // clear() einmal
        assertEquals(1, view.clearCount);

        // nur die beiden Typen hinzugefügt
        assertEquals(2, view.addedTypes.size());
        assertTrue(view.addedTypes.containsAll(List.of(ItemType.BOX, ItemType.PLANK)));

        // interne Liste inhaltlich gleich preset
        assertEquals(preset, controller.getCurrentAllowedItems());
    }

    @Test
    void updateItemAmountDisplay_refreshesView() {
        controller = new InventoryController(view, true);

        // wir ignorieren cellFactory hier, Fokus auf refresh
        controller.updateItemAmountDisplay(ItemType.BOX, 7);
        assertEquals(1, view.refreshCount);
    }

    @Test
    void updateAllowedItemAmount_updatesInternalAndNotifies() {
        controller = new InventoryController(view, true);
        controller.initializeAllowedItemsList(null);
        boolean[] called = {false};
        controller.setOnAmountChangedListener((type, amt) -> {
            called[0] = (type == ItemType.BOX && amt == 9);
        });

        // ändere BOX auf 9
        controller.updateAllowedItemAmount(ItemType.BOX, 9, controller.getCurrentAllowedItems());

        // internal aktualisiert?
        controller.getCurrentAllowedItems().stream()
                .filter(i -> i.getType() == ItemType.BOX)
                .findFirst()
                .ifPresent(i -> assertEquals(9, i.getAmount()));

        // view.refresh und listener gerufen
        assertEquals(1, view.refreshCount);
        assertTrue(called[0]);
    }

    @Test
    void selectionListener_registrationAndGetSelected() {
        controller = new InventoryController(view, true);
        OnSelectionChangedListener l = itemType -> {
        };
        controller.setOnSelectionChangedListener(l);

        // wurde an die View weitergereicht?
        assertSame(l, view.selectionListener);

        // getSelectedItemType leitet durch
        view.selected = ItemType.DOMINO;
        assertEquals(ItemType.DOMINO, controller.getSelectedItemType());
    }
}
