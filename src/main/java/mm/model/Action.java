package mm.model;

/**
 * Represents an action that can be performed on an item within a game level.
 * An action can involve interacting with an item in various ways, such as
 * placing, removing, rotating, or moving it.
 */
public class Action {
    private final Item item;
    private Item itemBefore;
    private final String actionType;
    private ItemType itemType;
    private Integer previousAmount;
    private Integer newAmount;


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
     * Constructs a new Action with the specified item, action type, item type,
     * and amount information.
     * <p>
     * Diese Überladung wird speziell vom Inventory/Undo-Stack genutzt: wir brauchen
     * *alle* Werte (Item, Aktionstyp, ItemType, vorherige und neue Menge), um Undo/Redo
     * korrekt durchführen und UI aktualisieren zu können. Ein Parameterobjekt würde hier
     * nur Boilerplate erzeugen – zudem greifen Tests auf diese Signatur zu.
     * <p>
     * **PMD-Hinweis:** Langer Parameterliste bewusst; siehe Kommentar oben.
     */
    @SuppressWarnings("PMD.ExcessiveParameterList")
    // Engine-/Undo-nahe API: alle Werte Pflicht; Bündelung würde Tests & Klarheit verschlechtern.
    public Action(Item item, String actionType, ItemType itemType, int previousAmount, int newAmount) {
        this.item = item;
        this.actionType = actionType;
        this.itemType = itemType;
        this.previousAmount = previousAmount;
        this.newAmount = newAmount;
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

    /**
     * Retrieves the item type associated with this action.
     *
     * @return the ItemType of this action, or null if not set
     */
    public ItemType getItemType() {
        return itemType;
    }

    /**
     * Retrieves the previous amount before this action was performed.
     *
     * @return the previous amount as Integer, or null if not set
     */
    public Integer getPreviousAmount() {
        return previousAmount;
    }

    /**
     * Retrieves the new amount after this action was performed.
     *
     * @return the new amount as Integer, or null if not set
     */
    public Integer getNewAmount() {
        return newAmount;
    }

    /**
     * Checks if this action contains amount information.
     *
     * @return true if this action has itemType and amount information, false otherwise
     */
    public boolean hasAmountInfo() {
        return itemType != null && previousAmount != null && newAmount != null;
    }


    /**
     * Retrieves the type of the action.
     *
     * @return a String representing the type of the action
     */
    public String getType() {
        return actionType;
    }
}
