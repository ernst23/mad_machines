package mm.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import mm.service.NavigationService;

/**
 * The type Menu view controller.
 */
public class MenuViewController {
    @FXML
    private Button editorBtn;

    @FXML
    private Button exitBtn;

    @FXML
    private Button levelOneBtn;

    @FXML
    private Button levelTwoBtn;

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
        editorBtn.setOnAction(event -> navigationService.showLevelEditor());
        exitBtn.setOnAction(event -> System.exit(0));
        levelOneBtn.setOnAction(event -> navigationService.showLevel("levelOne"));
        levelTwoBtn.setOnAction(event -> navigationService.showLevel("levelTwo"));
    }
}
