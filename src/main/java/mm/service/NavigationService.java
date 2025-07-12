package mm.service;

import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.stage.Stage;
import mm.model.Level;
import mm.view.FXMLViewFactory;

/**
 * The NavigationService class is responsible for managing the navigation
 * between different scenes within the application. It uses a primary stage
 * and an instance of FXMLViewFactory to load and display various views.
 */
public class NavigationService {
    private final Stage primaryStage;
    private final FXMLViewFactory FXMLViewFactory;

    /**
     * Instantiates a new Navigation service.
     *
     * @param primaryStage the primary stage
     */
    public NavigationService(Stage primaryStage) {
        this.primaryStage = primaryStage;
        this.FXMLViewFactory = new FXMLViewFactory(this);
    }

    /**
     * Displays the start screen of the application by loading the corresponding scene
     * and setting it to the primary stage. This method makes use of the FXMLViewFactory
     * to generate the start screen and ensures it is displayed to the user.
     * <p>
     * The method performs the following tasks:
     * 1. Loads the start screen scene using FXMLViewFactory.
     * 2. Sets the loaded scene to the primary stage.
     * 3. Makes the primary stage visible by calling its show method.
     */
    public void showStartScreen() {
        // 1. Scene laden
        Scene startScene = FXMLViewFactory.createStartScreen();
        // 2. Scene setzen
        assert primaryStage != null;
        primaryStage.setScene(startScene);
        // 3. Erstes Show aufrufen (danach kannst du in Application.sizeToScene() und Min–Sizes setzen)
        primaryStage.show();
    }

    /**
     * Displays the menu screen of the application by setting the corresponding scene
     * to the primary stage. This method uses the FXMLViewFactory to create the menu
     * scene and ensures it is displayed to the user.
     * <p>
     * The method performs the following tasks:
     * 1. Obtains the menu scene using the FXMLViewFactory.
     * 2. Sets the obtained scene to the primary stage for display.
     * <p>
     * This function is intended to be invoked when transitioning to the application's
     * central menu, providing navigation to other features or views within the program.
     */
    public void showMenu() {
        assert primaryStage != null;
        primaryStage.setScene(FXMLViewFactory.createMenu());
    }

    /**
     * Displays the level editor scene by setting it to the primary stage.
     * This method utilizes the FXMLViewFactory to generate the level editor scene and
     * ensures it is presented to the user.
     * <p>
     * The method performs the following operation:
     * 1. Retrieves the level editor scene from the FXMLViewFactory.
     * 2. Sets the retrieved scene to the primary stage, enabling navigation to the level editor.
     * <p>
     * This function is intended for invoking the level editor view where users can create
     * or modify custom levels.
     */
    public void showLevelEditor() {
        assert primaryStage != null;
        primaryStage.setScene(FXMLViewFactory.createLevelEditor());
    }

    /**
     * Displays the specified level by setting the corresponding scene to the primary stage.
     * This method utilizes the FXMLViewFactory to create the level scene based on the given level name
     * and sets it as the active scene in the application window.
     *
     * @param levelName the name of the level to be displayed. This is used to load the appropriate
     *                  level resources and initialize the scene for the specified level.
     */
    public void showLevel(String levelName) {
        LevelService levelService = new LevelService();
        assert primaryStage != null;


        // Versuche erst zu laden, bevor wir die Scene wechseln
        Level level;
        try {
            level = levelService.loadLevel(levelName);
        } catch (Exception e) {
            new Alert(Alert.AlertType.ERROR,
                    "Fehler beim Laden des Levels „" + levelName + "“:\n" + e.getMessage())
                    .showAndWait();
            return;
        }
        if (level == null) {
            new Alert(Alert.AlertType.ERROR,
                    "Level „" + levelName + "“ nicht gefunden oder fehlerhaft.")
                    .showAndWait();
            return;
        }

        // Jetzt erst die View erzeugen und setzen
        primaryStage.setScene(FXMLViewFactory.createLevel(levelName));

        // Falls eine Beschreibung existiert, zeige sie
        String desc = level.getLevelDescription();
        if (desc != null && !desc.isEmpty()) {
            Alert info = new Alert(Alert.AlertType.INFORMATION);
            info.setTitle("Level-Informationen");
            info.setHeaderText(null);
            info.setContentText(desc);
            info.showAndWait();
        }
    }


}