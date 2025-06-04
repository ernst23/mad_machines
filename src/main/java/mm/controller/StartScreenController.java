package mm.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import mm.service.NavigationService;
import mm.service.ThemeService;


/**
 * The type Start screen controller.
 */
public class StartScreenController {
    @FXML
    private Button playButton;
    @FXML
    private Button themeButton;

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
        playButton.setOnAction(event -> navigationService.showMenu());

        themeButton.setOnAction(event -> {
            themeService.switchToNextPack();
            updateTheme();
            themeButton.setText("TexturePack" + themeService.getCurrentPackNumber());
        });

        // Initialen Theme-Text setzen
        themeButton.setText("TexturePack" + themeService.getCurrentPackNumber());
    }

    private void updateTheme() {
        String backgroundPath = themeService.getAssetPath("StartScreenBackground.png");
        Image newImage = new Image(getClass().getResourceAsStream(backgroundPath));
        backgroundImage.setImage(newImage);
    }

}


