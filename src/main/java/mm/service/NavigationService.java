package mm.service;

import javafx.stage.Stage;
import mm.view.FXMLViewFactory;

public class NavigationService {
    private final Stage primaryStage;
    private final FXMLViewFactory FXMLViewFactory;

    public NavigationService(Stage primaryStage) {
        this.primaryStage = primaryStage;
        this.FXMLViewFactory = new FXMLViewFactory(this);
    }

    public void showStartScreen() {
        primaryStage.setScene(FXMLViewFactory.createStartScreen());
        primaryStage.show();
    }

    public void showMenu() {
        primaryStage.setScene(FXMLViewFactory.createMenu());
    }

    public void showLevelEditor() {
        primaryStage.setScene(FXMLViewFactory.createLevelEditor());
    }
}