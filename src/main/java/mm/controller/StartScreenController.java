package mm.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import mm.service.NavigationService;
import mm.service.PathService;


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
    private final PathService pathService = PathService.getInstance();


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
            pathService.switchToNextPack();
            updateTheme();
            themeButton.setText("TexturePack" + pathService.getCurrentPackNumber());
        });

        // Initialen Theme-Text setzen
        themeButton.setText("TexturePack" + pathService.getCurrentPackNumber());
    }

    private void updateTheme() {
        String backgroundPath = pathService.getAssetPath("StartScreenBackground.png");
        Image newImage = new Image(getClass().getResourceAsStream(backgroundPath));
        backgroundImage.setImage(newImage);
    }

}


