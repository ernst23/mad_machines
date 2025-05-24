package mm.controller;

import javafx.fxml.FXML;
import javafx.scene.canvas.Canvas;
import javafx.scene.control.Button;
import mm.service.NavigationService;

public class LevelEditorViewController {
    @FXML
    private Canvas canvas;

    @FXML
    private Button backButton;

    private NavigationService navigationService;

    public void setNavigationService(NavigationService navigationService) {
        this.navigationService = navigationService;
    }

    @FXML
    private void initialize() {
        backButton.setOnAction(event -> navigationService.showMenu());
    }
}