package mm.view;

import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import mm.controller.LevelController;
import mm.controller.MenuViewController;
import mm.controller.SandboxController;
import mm.controller.StartScreenController;
import mm.service.NavigationService;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.Objects;

/**
 * The FXMLViewFactory class is responsible for creating and managing JavaFX scenes
 * for different views within the application. This factory leverages FXML resources
 * to load view definitions and their associated controllers, and provides methods
 * for generating various scenes such as the start screen, menu, level editor,
 * and individual level views.
 */
public class FXMLViewFactory {
    private final NavigationService navigationService;

    /**
     * Instantiates a new Fxml view factory.
     *
     * @param navigationService the navigation service
     */
    public FXMLViewFactory(NavigationService navigationService) {
        this.navigationService = navigationService;
    }

    /**
     * Create start screen scene.
     *
     * @return the scene
     */
    public Scene createStartScreen() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/StartScreen.fxml"));
            Parent root = loader.load();

            StartScreenController controller = loader.getController();
            controller.setNavigationService(navigationService);

            Scene scene = new Scene(root);
            scene.getStylesheets().add(Objects.requireNonNull(getClass().getResource("/styles/styles.css")).toExternalForm());
            return scene;
        } catch (Exception e) {
            throw new RuntimeException("Failed to load start screen", e);
        }
    }

    /**
     * Create menu scene.
     *
     * @return the scene
     */
    public Scene createMenu() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/Menu.fxml"));
            Parent root = loader.load();

            MenuViewController controller = loader.getController();
            controller.setNavigationService(navigationService);

            Scene scene = new Scene(root);
            scene.getStylesheets().add(Objects.requireNonNull(getClass().getResource("/styles/styles.css")).toExternalForm());
            return scene;
        } catch (Exception e) {
            throw new RuntimeException("Failed to load menu", e);
        }
    }

    /**
     * Create level editor scene.
     *
     * @return the scene
     */
    public Scene createLevelEditor() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/Sandbox.fxml"));
            Parent root = loader.load();

            SandboxController controller = loader.getController();
            controller.setNavigationService(navigationService);

            Scene scene = new Scene(root);
            scene.getStylesheets().add(Objects.requireNonNull(getClass().getResource("/styles/styles.css")).toExternalForm());
            return scene;
        } catch (Exception e) {
            throw new RuntimeException("Failed to load level editor", e);
        }
    }

    /**
     * Creates a new scene for the specified level.
     * This method loads the level's FXML file, initializes the level's controller, sets the navigation service,
     * and applies the stylesheet to the created scene.
     *
     * @param levelName the name of the level to be loaded
     * @return the created scene for the specified level
     * @throws RuntimeException if the FXML file cannot be found, loading the level fails, or any unexpected error occurs
     */
    public Scene createLevel(String levelName) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/Level.fxml"));
            Parent root = loader.load();

            LevelController controller = loader.getController();
            controller.setNavigationService(navigationService);
            controller.loadLevel(levelName);

            Scene scene = new Scene(root);
            scene.getStylesheets().add(Objects.requireNonNull(getClass().getResource("/styles/styles.css")).toExternalForm());
            return scene;

        } catch (FileNotFoundException e) {
            throw new RuntimeException("Level-Datei nicht gefunden: " + e.getMessage(), e);
        } catch (IOException e) {
            throw new RuntimeException("Fehler beim Laden des Levels: " + e.getMessage(), e);
        } catch (Exception e) {
            throw new RuntimeException("Unerwarteter Fehler beim Laden des Levels: " + e.getMessage(), e);
        }

    }
}