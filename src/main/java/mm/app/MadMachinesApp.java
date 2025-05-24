package mm.app;

import javafx.application.Application;
import javafx.stage.Stage;
import mm.service.NavigationService;

public class MadMachinesApp extends Application {
    private NavigationService navigationService;

    @Override
    public void start(Stage primaryStage) {
        primaryStage.setMinWidth(800);
        primaryStage.setMinHeight(600);

        primaryStage.setResizable(false);
        primaryStage.setTitle("Mad Machines!");

        navigationService = new NavigationService(primaryStage);
        navigationService.showStartScreen();
    }

    public static void main(String[] args) {
        launch(args);
    }
}