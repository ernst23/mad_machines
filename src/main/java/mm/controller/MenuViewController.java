package mm.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import mm.service.NavigationService;
import mm.service.ThemeService;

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

    @FXML
    private ImageView backgroundImage;

    private NavigationService navigationService;
    private final ThemeService themeService = ThemeService.getInstance();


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
        updateTheme();
        editorBtn.setOnAction(event -> navigationService.showLevelEditor());
        exitBtn.setOnAction(event -> System.exit(0));
        levelOneBtn.setOnAction(event -> navigationService.showLevel("levelOne"));
        levelTwoBtn.setOnAction(event -> navigationService.showLevel("levelTwo"));



    }

    private void updateTheme() {
        String backgroundPath = themeService.getAssetPath("MenuBackground.png");
        Image newImage = new Image(getClass().getResourceAsStream(backgroundPath));
        backgroundImage.setImage(newImage);
    }
}
