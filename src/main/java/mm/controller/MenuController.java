package mm.controller;

import javafx.stage.Stage;
import mm.app.MadMachinesApp;
import mm.view.MenuView;

public class MenuController {
    private final MadMachinesApp app;
    private final MenuView view;

    public MenuController(MadMachinesApp app) {
        this.app = app;
        this.view = new MenuView();
    }

    public void initialize(Stage primaryStage) {
        view.render(primaryStage);

        view.getPlayButton().setOnAction(evt -> {
            app.showLevelEditor();
        });
        view.getExitButton().setOnAction(evt -> {
            System.exit(0);
        });
    }
}
