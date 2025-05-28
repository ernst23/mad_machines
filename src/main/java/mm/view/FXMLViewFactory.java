package mm.view;

import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import mm.controller.LevelController;
import mm.controller.LevelEditorController;
import mm.controller.MenuViewController;
import mm.controller.StartScreenController;
import mm.service.NavigationService;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.net.URL;

/**
 * The type Fxml view factory.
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
            scene.getStylesheets().add(getClass().getResource("/styles/styles.css").toExternalForm());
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
            scene.getStylesheets().add(getClass().getResource("/styles/styles.css").toExternalForm());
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
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/LevelEditor.fxml"));
            Parent root = loader.load();

            LevelEditorController controller = loader.getController();
            controller.setNavigationService(navigationService);

            Scene scene = new Scene(root);
            scene.getStylesheets().add(getClass().getResource("/styles/styles.css").toExternalForm());
            return scene;
        } catch (Exception e) {
            throw new RuntimeException("Failed to load level editor", e);
        }
    }

    public Scene createLevel(){
        try {
            System.out.println("Versuche Level.fxml zu laden...");
            URL resourceUrl = getClass().getResource("/fxml/Level.fxml");
            System.out.println("Resource URL: " + resourceUrl);

            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/Level.fxml"));
            System.out.println("FXML Loader erstellt");

            Parent root = loader.load();
            System.out.println("FXML erfolgreich geladen");


            LevelController controller = loader.getController();
            controller.setNavigationService(navigationService);

            Scene scene = new Scene(root);
            scene.getStylesheets().add(getClass().getResource("/styles/styles.css").toExternalForm());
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