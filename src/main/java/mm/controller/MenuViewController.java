package mm.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import mm.service.NavigationService;

/**
 * The type Menu view controller.
 */
public class MenuViewController {
    @FXML
    private Button playBtn;

    @FXML
    private Button exitBtn;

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
        playBtn.setOnAction(event -> navigationService.showLevelEditor());
        exitBtn.setOnAction(event -> System.exit(0));
    }
}
