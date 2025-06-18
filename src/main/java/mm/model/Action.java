package mm.model;

/**
 * Represents an action that can be performed on an item within a game level.
 * An action can involve interacting with an item in various ways, such as
 * placing, removing, rotating, or moving it.
 */
public class Action {
    private Item item;
    private Item itemBefore;
    private String actionType;

    /**
     * Constructs a new Action with the specified item and action type.
     *
     * @param item       the item associated with the action
     * @param actionType the type of action to be performed (e.g., "place", "remove", "rotate", "move")
     */
    public Action(Item item, String actionType) {
        this.item = item;
        this.actionType = actionType;
    }

    /**
     * Constructs a new Action with the specified item, the state of the item before the action,
     * and the type of action to be performed.
     *
     * @param item       the item associated with the action
     * @param itemBefore the state of the item before the action was performed
     * @param actionType the type of action to be performed (e.g., "place", "remove", "rotate", "move")
     */
    public Action(Item item, Item itemBefore, String actionType) {
        this.item = item;
        this.itemBefore = itemBefore;
        this.actionType = actionType;
    }

    /**
     * Retrieves the item associated with the action.
     *
     * @return the Item object linked to this action
     */
    public Item getItem() {
        return item;
    }

    /**
     * Retrieves the state of the item before the action was performed.
     *
     * @return the Item object representing the state of the item before the action
     */
    public Item getItemBefore() {
        return itemBefore;
    }

    /**
     * Retrieves the type of action represented by this instance.
     *
     * @return a String indicating the type of action (e.g., "place", "remove", "rotate", "move")
     */
    public String getActionType() {
        return actionType;
    }

}
