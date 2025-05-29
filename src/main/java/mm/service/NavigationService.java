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

    /**
     * Show start screen.
     */
    public void showStartScreen() {
        primaryStage.setScene(FXMLViewFactory.createStartScreen());
        primaryStage.show();
    }

    /**
     * Show menu.
     */
    public void showMenu() {
        primaryStage.setScene(FXMLViewFactory.createMenu());
    }

    /**
     * Show level editor.
     */
    public void showLevelEditor() {
        primaryStage.setScene(FXMLViewFactory.createLevelEditor());
    }

    /**
     * Show Level Screen
     */
    public void showLevel(String levelName){
        Scene scene = FXMLViewFactory.createLevel(levelName);
        primaryStage.setScene(scene);
    }
}