package mm.service;

import javafx.scene.Scene;
import javafx.stage.Stage;
import mm.view.FXMLViewFactory;

/**
 * The type Navigation service.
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


    public void showStartScreen() {
        // 1. Scene laden
        Scene startScene = FXMLViewFactory.createStartScreen();
        // 2. Scene setzen
        primaryStage.setScene(startScene);
        // 3. Erstes Show aufrufen (danach kannst du in Application.sizeToScene() und Min–Sizes setzen)
        primaryStage.show();
    }

    public void showMenu() {
        primaryStage.setScene(FXMLViewFactory.createMenu());
    }

    public void showLevelEditor() {
        primaryStage.setScene(FXMLViewFactory.createLevelEditor());
    }

    public void showLevel(String levelName) {
        primaryStage.setScene(FXMLViewFactory.createLevel(levelName));
    }


}