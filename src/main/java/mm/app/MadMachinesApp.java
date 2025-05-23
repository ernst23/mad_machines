package mm.app;

import javafx.application.Application;
import javafx.stage.Stage;
import mm.controller.MenuController;
import mm.view.StartScreen;

/**
 * Represents the main application class for the Mad Machines game.
 * This class serves as the entry point and initializes the various views and controllers.
 * The flow begins with a splash screen and transitions to the menu upon user interaction.
 *
 * The class is responsible for:
 * - Configuring and displaying the initial splash screen.
 * - Transitioning to the main menu when the "Play" button is pressed.
 * - Providing a method to switch to the Level Editor.
 */
public class MadMachinesApp extends Application {
    @Override
    public void start(Stage primaryStage) {
        primaryStage.setResizable(false);
        primaryStage.setTitle("Mad Machines!");

        // 1) Zeige Splash-Screen
        StartScreen splash = new StartScreen();
        primaryStage.setScene(splash.getScene());

        // 2) Wenn Play gedrückt, in MenuController wechseln
        splash.getPlayButton().setOnAction(evt -> {
            MenuController menuCtrl = new MenuController(this);
            menuCtrl.initialize(primaryStage);
        });

        primaryStage.show();
    }

    /**
     * Switches the application to the Level Editor view.
     * This method is responsible for transitioning the user interface
     * from the current state, such as the main menu, to the Level Editor.
     * It is expected to utilize the LevelEditorController for managing
     * the level editor's functionalities and interface.
     */
    public void showLevelEditor() {
        // TODO: impl Menüsteuerung in LevelEditorController
    }

    public static void main(String[] args) {
        launch(args);
    }
}
