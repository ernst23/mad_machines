package mm.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import mm.service.NavigationService;

public class MenuViewController {
    @FXML
    private Button playBtn;

    @FXML
    private Button exitBtn;

    private NavigationService navigationService;

    public void setNavigationService(NavigationService navigationService) {
        this.navigationService = navigationService;
    }

    @FXML
    private void initialize() {
        playBtn.setOnAction(event -> navigationService.showLevelEditor());
        exitBtn.setOnAction(event -> System.exit(0));
    }
}
