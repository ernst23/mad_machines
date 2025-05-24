package mm.app;

import javafx.application.Application;
import javafx.stage.Stage;
import mm.service.NavigationService;

/**
 * The type Mad machines app.
 */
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

    /**
     * The entry point of application.
     *
     * @param args the input arguments
     */
    public static void main(String[] args) {
        launch(args);
    }
}