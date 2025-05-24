package mm.service;

import javafx.stage.Stage;

public class NavigationService {
    private final Stage primaryStage;
    private final ViewFactory viewFactory;

    public NavigationService(Stage primaryStage) {
        this.primaryStage = primaryStage;
        this.viewFactory = new ViewFactory(this);
    }

    public void showStartScreen() {
        primaryStage.setScene(viewFactory.createStartScreen());
        primaryStage.show();
    }

    public void showMenu() {
        primaryStage.setScene(viewFactory.createMenu());
    }

    public void showLevelEditor() {
        primaryStage.setScene(viewFactory.createLevelEditor());
    }
}