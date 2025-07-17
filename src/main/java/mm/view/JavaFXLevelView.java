package mm.view;

import javafx.fxml.FXML;
import mm.controller.LevelController;

/**
 * JavaFXLevelView is a specialized view in the JavaFX application that extends
 * the AbstractJavaFXInventoryView. This class is particularly tailored to manage
 * the functionality for level-based views, combining simulation and inventory controls.
 * It integrates with the LevelController to handle level-specific operations.
 */
public class JavaFXLevelView extends AbstractJavaFXInventoryView {

    /**
     * Represents the controller responsible for managing level-specific operations within the
     * JavaFXLevelView. The LevelController is initialized and bound to the view during the
     * initialization process of the JavaFXLevelView. It manages interactions between the level,
     * inventory, and simulation components, and acts as the central point for coordinating
     * level-related actions.
     *
     * The LevelController performs the following roles:
     * - Handles level configurations and operations.
     * - Communicates with the simulation and inventory views.
     * - Responds to view and navigation events, coordinating updates accordingly.
     * - Provides mechanisms for loading and managing levels dynamically.
     */
    private LevelController levelController;
    /* ---------- Init ---------- */
    /**
     * Initializes the JavaFXLevelView by setting up its controller relationships and
     * ensuring all necessary components are ready for use. This method establishes the
     * connection between the LevelController and the view, binds the inventory
     * and simulation views, and initializes the controller.
     *
     * The following actions are performed during initialization:
     * - Instantiates the LevelController.
     * - Binds the LevelController to the simulation and inventory views.
     * - Sets the current view and inventory view in the LevelController.
     * - Calls the LevelController's initialization method.
     */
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
    /**
     * Sets the {@code NavigationService} for the {@code JavaFXLevelView}.
     * This method delegates the {@code NavigationService} to the associated {@code LevelController}
     * if it is initialized. The {@code NavigationService} facilitates navigation between different
     * scenes within the application.
     *
     * @param navigationService the {@code NavigationService} instance to be assigned
     *                          for managing scene transitions.
     */
    public void setNavigationService(NavigationService navigationService) {
        if (levelController != null) {
            levelController.setNavigationService(navigationService);
        }
    }

    /**
     * Loads a specified level by its name through the associated LevelController.
     * This method delegates the responsibility of loading and initializing the
     * level to the LevelController if it is properly initialized.
     *
     * @param levelName the name of the level to load. This parameter specifies the
     *                  unique identifier of the level that needs to be loaded.
     */
    public void loadLevel(String levelName) {
        if (levelController != null) {
            levelController.loadLevel(levelName);
        }
    }

    /* ---------- Überschreibungen ---------- */
    /**
     * Sets whether the amount of inventory items can be edited by the user.
     * This implementation ensures that the inventory remains non-editable
     * in certain modes, such as Level mode, regardless of the provided value.
     *
     * @param editable true if the amount should be editable, false if it should be read-only
     */
    @Override
    public void setAmountEditable(boolean editable) {
        // Im Level-Modus niemals editierbar → ignorieren
    }
}