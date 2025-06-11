package mm.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import mm.model.LevelProgress;
import mm.service.NavigationService;

/**
 * The type Start screen controller.
 */
public class StartScreenController {
    @FXML
    private Button playButton;

    private NavigationService navigationService;

    /**
     * Sets navigation service.
     *
     * @param navigationService the navigation service
     */
    public void setNavigationService(NavigationService navigationService) {
        this.navigationService = navigationService;
    }

    @FXML
    private void initialize() {
        playButton.setOnAction(event -> navigationService.showMenu());

        // KeyEvent-Handler für den Cheat-Code
        playButton.sceneProperty().addListener((observable, oldScene, newScene) -> {
            if (newScene != null) {
                newScene.setOnKeyPressed(this::handleKeyPress);
            }
        });

    }

    private void handleKeyPress(KeyEvent event) {
        if (event.getCode() == KeyCode.U) {
            System.out.println("DEBUG: Cheat-Code aktiviert - Alle Level werden freigeschaltet!");
            LevelProgress.getInstance().unlockAllLevels();
        }
    }
}