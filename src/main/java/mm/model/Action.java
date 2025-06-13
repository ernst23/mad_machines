package mm.model;

public class Action {
    private Item item;
    private Item itemBefore;
    private String actionType;

    //Konstruktor für remove und place
    public Action(Item item, String actionType) {
        this.item = item;
        this.actionType = actionType;
    }
    //Kontruktor für rotate und move
    public Action(Item item, Item itemBefore, String actionType) {
        this.item = item;
        this.itemBefore = itemBefore;
        this.actionType = actionType;
    }

    public Item getItem() {
        return item;
    }

    public Item getItemBefore() {
        return itemBefore;
    }

    public String getActionType() {
        return actionType;
    }

}
