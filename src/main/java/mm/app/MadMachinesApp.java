package mm.app;

import javafx.application.Application;
import javafx.stage.Stage;
import mm.controller.MenuController;
import mm.view.SplashView;

public class MadMachinesApp extends Application {
    @Override
    public void start(Stage primaryStage) {
        primaryStage.setResizable(false);
        primaryStage.setTitle("Mad Machines!");

        // 1) Zeige Splash-Screen
        SplashView splash = new SplashView();
        primaryStage.setScene(splash.getScene());

        // 2) Wenn Play gedrückt, in MenuController wechseln
        splash.getPlayButton().setOnAction(evt -> {
            MenuController menuCtrl = new MenuController(this);
            menuCtrl.initialize(primaryStage);
        });

        primaryStage.show();
    }

    /** Wird später aufgerufen, um in den Editor zu wechseln */
    public void showLevelEditor() {
        // TODO: impl Menüsteuerung in LevelEditorController
    }

    public static void main(String[] args) {
        launch(args);
    }
}
