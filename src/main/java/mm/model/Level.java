package mm.model;

import java.util.ArrayList;
import java.util.List;

public class Level {
    private String name;
    private List<Item> items = new ArrayList<>();
    private boolean isCompleted = false;

    public Level(String name) {
        this.name = name;
    }

    public void addItem(Item item) {
        items.add(item);
    }

    public void removeItem(Item item) {
        items.remove(item);
    }

    public List<Item> getItems() {
        return new ArrayList<>(items); // Defensive copy
    }

    public String getName() {
        return name;
    }

    public void setCompleted(boolean completed) {
        isCompleted = completed;
    }

    public boolean isCompleted() {
        return isCompleted;
    }
}