package mm.service;

import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import mm.controller.LevelEditorViewController;
import mm.controller.MenuViewController;
import mm.controller.StartScreenController;

public class ViewFactory {
    private final NavigationService navigationService;

    public ViewFactory(NavigationService navigationService) {
        this.navigationService = navigationService;
    }

    public Scene createStartScreen() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/start_screen.fxml"));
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

    public Scene createMenu() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/menu_view.fxml"));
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

    public Scene createLevelEditor() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/level_editor.fxml"));
            Parent root = loader.load();

            LevelEditorViewController controller = loader.getController();
            controller.setNavigationService(navigationService);

            Scene scene = new Scene(root);
            scene.getStylesheets().add(getClass().getResource("/styles/styles.css").toExternalForm());
            return scene;
        } catch (Exception e) {
            throw new RuntimeException("Failed to load level editor", e);
        }
    }
}