package mm.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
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
    }
}