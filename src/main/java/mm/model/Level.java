package mm.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import mm.service.LevelDeserializer;

import java.util.ArrayList;
import java.util.List;

/**
 * The Level class represents a game level, containing properties like the level's name,
 * unique identifier, description, and lists of placed items and allowed items.
 * This class also provides methods to manage and manipulate these properties.
 */
@JsonDeserialize(using = LevelDeserializer.class)
public class Level {
    @JsonProperty("levelName")
    private String levelName;

    @JsonProperty("levelDescription")
    private String levelDescription = "";

    @JsonProperty("levelId")
    private int levelId;

    @JsonProperty("allowedItems")
    private List<Item> allowedItems = new ArrayList<>(); // User platzierbare Items

    @JsonProperty("items") // fest platzierte Items
    private List<Item> levelItems = new ArrayList<>();

    /**
     * Constructs a new Level instance with the specified level name.
     *
     * @param levelName the name of the level
     */
    public Level(String levelName) {
        this.levelName = levelName;
    }

    /**
     * Retrieves the name of the level.
     *
     * @return the name of the level as a String
     */
    public String getLevelName() {
        return levelName;
    }

    /**
     * Sets the name of the level.
     *
     * @param levelName the name of the level to set
     */
    public void setLevelName(String levelName) {
        this.levelName = levelName;
    }

    /**
     * Retrieves the unique identifier of the level.
     *
     * @return the level ID as an integer
     */
    public int getLevelId() {
        return levelId;
    }

    /**
     * Sets the unique identifier for the level.
     *
     * @param levelId the unique identifier of the level to set
     */
    public void setLevelId(int levelId) {
        this.levelId = levelId;
    }

    /**
     * Retrieves the list of items that are predefined and placed in the level.
     *
     * @return a list of {@code Item} objects representing the items placed in the level
     */
    @JsonProperty("items")
    public List<Item> getItems() {
        return levelItems;
    }

    /**
     * Sets the list of predefined items for the level.
     *
     * @param items the list of {@code Item} objects to be set for the level
     */
    public void setItems(List<Item> items) {
        this.levelItems = items;
    }

    /**
     * Adds an item to the level's predefined items list. If the provided item is
     * of type WIN_ZONE, it logs its target ID, and if the item has a non-null ID,
     * it logs the ID. The item is then added to the internal list of level items.
     *
     * @param item the {@code Item} object to be added to the level's predefined items
     */
    public void addItem(Item item) {
        if (levelItems == null) {
            levelItems = new ArrayList<>();
        }
        if (item.getType() == ItemType.WIN_ZONE) {
            System.out.println("WIN_ZONE wird hinzugefügt mit targetId: " + item.getTargetId());
        }
        if (item.getId() != null) {
            System.out.println("Item wird hinzugefügt mit ID: " + item.getId());
        }

        levelItems.add(item);
    }

    /**
     * Retrieves the list of items that are allowed to be placed or interacted with
     * in this specific level context.
     *
     * @return a list of {@code Item} objects representing the allowed items in the level
     */
    public List<Item> getAllowedItems() {
        return allowedItems;
    }

    /**
     * Sets the list of allowed items for the level. These items represent the objects
     * that can be placed or interacted with in this specific level context.
     *
     * @param allowedItems a list of {@code Item} objects representing the items allowed in this level
     */
    public void setAllowedItems(List<Item> allowedItems) {
        this.allowedItems = allowedItems;
    }

    /**
     * Retrieves the description of the level.
     *
     * @return the description of the level as a String
     */
    public String getLevelDescription() {
        return levelDescription;
    }

    /**
     * Sets the description of the level.
     *
     * @param levelDescription the description to set for the level
     */
    public void setLevelDescription(String levelDescription) {
        this.levelDescription = levelDescription;
    }

    /**
     * Entfernt ein Item aus der Liste der Level-Items.
     *
     * @param item Das zu entfernende Item
     */
    public void removeItem(Item item) {
        if (levelItems == null) {
            return;
        }

        // Entferne Items mit der gleichen ID
        if (item.getId() != null) {
            levelItems.removeIf(i -> item.getId().equals(i.getId()));
        }

        // Wenn keine ID vorhanden ist, versuche anhand der Position zu entfernen
        levelItems.removeIf(i ->
                i.getType() == item.getType() &&
                        i.getX() == item.getX() &&
                        i.getY() == item.getY() &&
                        i.getAngle() == item.getAngle()
        );
    }
}