package mm.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;

import java.util.ArrayList;
import java.util.List;

@JsonDeserialize(using = LevelDeserializer.class)

/**
 * The type Level.
 */
public class Level {
    @JsonProperty("levelName")
    private String levelName;
    private int levelId;
    private List<Item> allowedItems = new ArrayList<>();
    ; // User platzierbare Items

    @JsonProperty("items") // fest platzierte Items
    private List<Item> levelItems = new ArrayList<>();

    // Konstruktor
    public Level(String levelName) {
        this.levelName = levelName;
    }

    // Basis Getter/Setter
    public String getLevelName() {
        return levelName;
    }

    public void setLevelName(String levelName) {
        this.levelName = levelName;
    }

    public int getLevelId() {
        return levelId;
    }

    public void setLevelId(int levelId) {
        this.levelId = levelId;
    }


    // Items Management, durch das Level vorgegeben und fix
    @JsonProperty("items")
    public List<Item> getItems() {
        return levelItems;
    }

    public void setItems(List<Item> items) {
        this.levelItems = items;
    }

    public void addItem(Item item) {
        if (levelItems == null) {
            levelItems = new ArrayList<>();
        }
        levelItems.add(item);
    }

    // Allowed Items Management - durch den User platzierbar
    public List<Item> getAllowedItems() {
        return allowedItems;
    }

    public void setAllowedItems(List<Item> allowedItems) {
        this.allowedItems = allowedItems;
    }
}