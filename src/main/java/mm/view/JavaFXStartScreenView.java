package mm.view;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.AnchorPane;
import mm.model.LevelProgress;
import mm.service.NavigationService;
import mm.service.PathService;

import java.util.Objects;


/**
 * The JavaFXStartScreenView class is responsible for handling the user interaction and initial setup
 * for the start screen of the application. It manages navigation between screens and theme updates.
 * This class is linked with the corresponding FXML start screen layout.
 */
public class JavaFXStartScreenView {
    @FXML
    private Button playButton;
    @FXML
    private Button themeButton;
    @FXML
    private AnchorPane rootPane;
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

    /**
     * Initializes the start screen controller and configures the user interface elements and their behavior.
     * This method is automatically invoked by the JavaFX framework after the FXML elements have been loaded.
     * <p>
     * Key Responsibilities:
     * - Sets up the `playButton` to navigate to the menu screen when clicked.
     * - Configures the `themeButton` to cycle through available themes and updates the UI when clicked.
     * - Initializes the theme button's text and style based on the current texture pack.
     * - Adds a key listener to the root pane for unlocking all levels when the "U" key is pressed.
     * <p>
     * Key Behaviors:
     * - The `playButton` uses `navigationService.showMenu()` to navigate to the menu screen.
     * - The `themeButton` uses `pathService.switchToNextPack()` and `updateTheme()` to change the theme.
     * - The initial theme-related text and style of the `themeButton` are set during initialization.
     * - A cheat action is enabled through a key listener, allowing all levels to be unlocked when the "U" key is pressed.
     * <p>
     * Notes:
     * - Ensures focus is set on the root pane after initialization to handle key press events.
     * - The key listener for the cheat feature logs debug messages when activated.
     */
    @FXML
    private void initialize() {
        playButton.setOnAction(event -> navigationService.showMenu());

        themeButton.setOnAction(event -> {
            pathService.switchToNextPack();
            updateTheme();
            themeButton.setText("₊⊹ " + pathService.getCurrentPackNumber());
        });

        // Initialen Theme-Text setzen
        themeButton.setText("₊⊹ " + pathService.getCurrentPackNumber());
        themeButton.setStyle("-fx-text-fill: grey;");
        themeButton.setText("₊⊹ " + pathService.getCurrentPackNumber());

        // --- NEU: Key-Listener für 'U' ---
        // Stelle sicher, dass wir später den Fokus auf die Pane setzen:
        Platform.runLater(() -> {
            rootPane.requestFocus();
            rootPane.setOnKeyPressed(e -> {
                if (e.getCode() == KeyCode.U) {
                    LevelProgress.getInstance().unlockAllLevels();
                    System.out.println("DEBUG: Cheat aktiviert, alle Level freigeschaltet");
                }
            });
        });
    }

    /**
     * Updates the visual theme of the start screen based on the current texture pack number.
     * <p>
     * This method modifies the appearance of UI components, such as the theme button's
     * text color, and updates the start screen's background image.
     * <p>
     * Behavior:
     * - Changes the `themeButton` text color to grey if the current pack number is 1,
     * otherwise sets it to white.
     * - Retrieves the file path for the background image based on the current texture
     * pack using the `pathService` and updates the `backgroundImage` accordingly.
     * <p>
     * Dependencies:
     * - Relies on `pathService` to determine the current texture pack number and asset paths.
     * - Depends on valid `themeButton` and `backgroundImage` components being available
     * and initialized.
     */
    private void updateTheme() {
        if (pathService.getCurrentPackNumber() == 1) {
            themeButton.setStyle("-fx-text-fill: grey;"); // Beispiel: Rot für Pack 1
        } else {
            themeButton.setStyle("-fx-text-fill: white;");
        }
        String backgroundPath = pathService.getAssetPath("StartScreenBackground.png");
        Image newImage = new Image(Objects.requireNonNull(getClass().getResourceAsStream(backgroundPath)));
        backgroundImage.setImage(newImage);
    }

}


