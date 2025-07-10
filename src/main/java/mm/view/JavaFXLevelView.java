package mm.view;

import javafx.fxml.FXML;
import javafx.scene.control.ListView;
import mm.controller.LevelController;
import mm.model.ItemType;
import mm.service.NavigationService;

/**
 * JavaFX-spezifische Implementierung der Level-Ansicht.
 * Erweitert die JavaFXSimulationView und fügt Level-spezifische UI-Elemente hinzu.
 */
public class JavaFXLevelView extends JavaFXSimulationView implements InventoryView {
    @FXML
    private ListView<ItemType> itemTypeList;

    private LevelController levelController;

    /**
     * Initialisiert die Ansicht und erstellt den LevelController.
     */
    @FXML
    public void initialize() {
        levelController = new LevelController();

        // Setze den Controller und die View zuerst
        setController(levelController);
        levelController.setView(this);

        // Übergebe die spezifischen UI-Elemente an den Controller
        levelController.setItemTypeList(itemTypeList);

        // Controller initialisieren
        levelController.initialize();
    }

    /**
     * Setzt den NavigationService für diese View.
     *
     * @param navigationService Der zu verwendende NavigationService
     */
    public void setNavigationService(NavigationService navigationService) {
        if (levelController != null) {
            levelController.setNavigationService(navigationService);
        }
    }

    /**
     * Lädt ein Level mit dem angegebenen Namen.
     *
     * @param levelName Der Name des zu ladenden Levels
     */
    public void loadLevel(String levelName) {
        if (levelController != null) {
            levelController.loadLevel(levelName);
        }
    }

    @Override
    public void updateItemAmount(ItemType itemType, int amount) {
        // Aktualisiere die Anzeige für das Item im itemTypeList
        itemTypeList.refresh();
    }

    @Override
    public void setAmountEditable(boolean editable) {
        // Im Level-Modus immer nicht editierbar (obwohl die Methode aufgerufen wird)
    }


}
