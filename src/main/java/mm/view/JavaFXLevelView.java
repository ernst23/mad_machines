package mm.view;

import javafx.fxml.FXML;
import mm.controller.LevelController;

public class JavaFXLevelView extends AbstractJavaFXInventoryView {

    private LevelController levelController;

    /* ---------- Init ---------- */
    @FXML
    public void initialize() {
        levelController = new LevelController();

        // Simulation-/Inventory-View koppeln
        setController(levelController);
        setController(levelController);        // Simulation-Controller koppeln
        levelController.setView(this);
        levelController.setInventoryView(this);

        levelController.initialize();
    }

    /* ---------- Level-spezifisch ---------- */
    public void setNavigationService(NavigationService navigationService) {
        if (levelController != null) {
            levelController.setNavigationService(navigationService);
        }
    }

    public void loadLevel(String levelName) {
        if (levelController != null) {
            levelController.loadLevel(levelName);
        }
    }

    /* ---------- Überschreibungen ---------- */
    @Override
    public void setAmountEditable(boolean editable) {
        // Im Level-Modus niemals editierbar → ignorieren
    }
}