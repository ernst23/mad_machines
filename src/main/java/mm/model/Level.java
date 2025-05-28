package mm.model;

import java.util.ArrayList;
import java.util.List;

/**
 * The type Level.
 */
public class Level {
    private String name;
    private List<Item> inventoryItems = new ArrayList<>();
    private boolean isCompleted = false;
    private List<ItemType> allowedItems;


    /**
     * Instantiates a new Level.
     *
     * @param name the name
     */
    public Level(String name) {
        this.name = name;
    }

    /**
     * Add item.
     *
     * @param item the item
     */
    public void addItem(Item item) {
        inventoryItems.add(item);
    }

    /**
     * Remove item.
     *
     * @param item the item
     */
    public void removeItem(Item item) {
        inventoryItems.remove(item);
    }

    /**
     * Gets items.
     *
     * @return the items
     */
    public List<Item> getItems() {
        return new ArrayList<>(inventoryItems); // Defensive copy
    }

    /**
     * Gets name.
     *
     * @return the name
     */
    public String getName() {
        return name;
    }

    /**
     * Sets completed.
     *
     * @param completed the completed
     */
    public void setCompleted(boolean completed) {
        isCompleted = completed;
    }

    /**
     * Is completed boolean.
     *
     * @return the boolean
     */
    public boolean isCompleted() {
        return isCompleted;
    }

    /**
     * Getter allowedItems
     *
     * @return allowed Items
     */
    public List<ItemType> getAllowedItems() {
        return allowedItems;
    }

    /**
     * Setter allowedItems
     */
    public void setAllowedItems(List<ItemType> allowedItems) {
        this.allowedItems = allowedItems;
    }

}