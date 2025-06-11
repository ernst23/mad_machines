package mm.model;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;

import java.util.ArrayList;
import java.util.List;

@JsonDeserialize(using = LevelDeserializer.class)

/**
 * The type Level.
 */
public class Level {
    private String name;
    private boolean unlocked = false;
    private List<Item> inventoryItems = new ArrayList<>();
    private boolean isCompleted = false;
    private List<Item> allowedItems;
    private List<Item> fixedItems;
    private List<Item> placedItems = new ArrayList<>();
    private int levelId;


    // Hinzufügen eines parameterlosen Konstruktors für Jackson
    public Level() {
        this.inventoryItems = new ArrayList<>();
    }

    /**
     * Instantiates a new Level.
     *
     * @param name the name
     */
    public Level(String name) {
        this();  // Ruft den parameterlosen Konstruktor auf
        this.name = name;
    }

    /**
     * Sets name.
     *
     * @param name the name to set
     */
    public void setName(String name) {
        this.name = name;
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

    public void setUnlocked(boolean unlocked) {
        this.unlocked = unlocked;
    }

    public boolean getUnlocked(){
        return unlocked;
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
    public List<Item> getAllowedItems() {
        return allowedItems;
    }

    /**
     * Setter allowedItems
     */
    public void setAllowedItems(List<Item> allowedItems) {
        this.allowedItems = allowedItems;
    }

    public List<Item> getFixedItems() {
        return fixedItems;
    }

    public void addFixedItems(Item item) {
        if (fixedItems == null) {  // Zusätzliche Sicherheit
            fixedItems = new ArrayList<>();
        }

        fixedItems.add(item);
    }

    public List<Item> getPlacedItems() {
        return placedItems;
    }

    public void addPlacedItem(Item item) {
        if (placedItems == null) {
            placedItems = new ArrayList<>();
        }
        placedItems.add(item);
    }

    public int getLevelId() {
        return levelId;
    }

}