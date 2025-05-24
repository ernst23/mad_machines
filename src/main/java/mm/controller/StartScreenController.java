package mm.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import mm.service.NavigationService;

public class StartScreenController {
    @FXML
    private Button playButton;

    private NavigationService navigationService;

    public void setNavigationService(NavigationService navigationService) {
        this.navigationService = navigationService;
    }

    @FXML
    private void initialize() {
        playButton.setOnAction(event -> navigationService.showMenu());
    }
}