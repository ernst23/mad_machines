package mm.app;

import javafx.application.Application;
import javafx.stage.Stage;
import mm.model.LevelProgress;
import mm.service.NavigationService;

/**
 * The type Mad machines app.
 */
public class MadMachinesApp extends Application {
    private NavigationService navigationService;

    /**
     * Start method of the application.
     *
     * @param primaryStage
     */
    @Override
    public void start(Stage primaryStage) {
        // Titel und Resize-Policy
        primaryStage.setResizable(true);
        primaryStage.setTitle("Mad Machines!");

        // LevelProgress initialisieren
        LevelProgress.getInstance();

        // NavigationService bauen und ersten Screen anzeigen
        navigationService = new NavigationService(primaryStage);
        navigationService.showStartScreen();  // hier wird scene gesetzt und show() gerufen

        // Jetzt erst die Größen­anpassung und Mindestgröße festlegen
        primaryStage.sizeToScene();                   // Fenster exakt an die FXML-Scene anpassen
        primaryStage.setMinWidth(primaryStage.getWidth());
        primaryStage.setMinHeight(primaryStage.getHeight());

        primaryStage.setResizable(false);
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