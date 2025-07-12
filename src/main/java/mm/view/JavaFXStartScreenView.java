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
    /**
     * Represents the "Play" button on the start screen of the application.
     * <p>
     * This button is used to navigate to the menu screen when clicked. It is
     * initialized and configured during the `initialize()` method of the
     * `JavaFXStartScreenView` class, where its behavior is linked to the
     * application's navigation logic.
     * <p>
     * Key Characteristics:
     * - The button triggers the method `navigationService.showMenu()` for transitioning
     * to the menu screen.
     * - It is styled and positioned within the start screen's layout as defined in the
     * associated FXML file.
     * - Utilizes JavaFX's `@FXML` annotation for linkage between the FXML file
     * and the JavaFX controller.
     */
    @FXML
    private Button playButton;
    /**
     * Represents a button within the start screen interface that allows the user to change
     * the visual theme of the application.
     * <p>
     * Responsibilities:
     * - Allows cycling through available themes when clicked.
     * - Dynamically updates its text and style based on the current theme during initialization.
     * - Triggers theme-related updates in the application when activated.
     * <p>
     * Interaction:
     * - Calls services such as `PathService` to switch to the next theme pack.
     * - Works in conjunction with the `updateTheme()` method to modify the user interface
     * and enhance the visual appearance according to the selected theme.
     * <p>
     * Notes:
     * - Defined as an FXML component and initialized by the JavaFX framework.
     * - Relies on correct setup and binding to the FXML structure.
     */
    @FXML
    private Button themeButton;
    /**
     * The root pane for the JavaFX start screen view.
     * <p>
     * Serves as the primary container for all UI elements displayed within the start screen,
     * including buttons, images, and other components. It provides the base layout and acts as
     * the focal element for user interactions within this section of the application.
     * <p>
     * Key Responsibilities:
     * - Hosts child nodes representing the start screen's UI components, such as buttons and background images.
     * - Listens for key press events to enable special actions, such as unlocking all levels.
     * <p>
     * Notes:
     * - Focus is explicitly set to this pane during initialization to allow it to properly handle key events.
     */
    @FXML
    private AnchorPane rootPane;
    /**
     * Represents the background image displayed in the start screen view.
     * <p>
     * This `ImageView` component is used to render the visual background
     * of the start screen, dynamically updated based on the current theme
     * or texture pack settings. The background image enhances the visual
     * appeal and provides users with a consistent and immersive experience.
     * <p>
     * Key Characteristics:
     * - Dynamically updated whenever the active texture pack is changed.
     * - Tightly integrated with the `pathService` to retrieve and load the
     * appropriate image asset.
     * - Typically initialized and updated during the `initialize()` and
     * `updateTheme()` methods of the containing class.
     * <p>
     * Dependencies:
     * - Relies on the `pathService` to provide the file path of the background
     * image based on the active theme.
     * - Must be properly initialized via FXML loading to be functional.
     */
    @FXML
    private ImageView backgroundImage;

    /**
     * Represents a service responsible for managing scene navigation within the application.
     * <p>
     * This variable holds an instance of the NavigationService class, which is utilized
     * to facilitate transitions between different views or screens, such as the start screen,
     * menu screen, level editor, or specific game levels. The NavigationService is typically
     * called by various UI components or controller methods to handle user-directed
     * navigational requests within the application.
     * <p>
     * Responsibilities:
     * - Provides methods to display standard screens like start and menu screens.
     * - Navigates to the level editor for creating or editing custom levels.
     * - Loads and displays specific levels, ensuring proper configuration and resource loading.
     * <p>
     * Dependencies:
     * - Relies on instances of `Stage` and `FXMLViewFactory` for managing scenes.
     * - Interoperates with other services such as the level service for loading and managing game levels.
     * <p>
     * Usage Context:
     * - Commonly injected and invoked within controllers or UI components to handle the
     * application's navigational requirements.
     */
    private NavigationService navigationService;
    /**
     * An instance of PathService used to manage texture pack-related operations
     * and asset path generation for the application.
     * <p>
     * This variable holds the singleton instance of the PathService class to provide
     * consistent access to texture pack utilities, including switching texture packs
     * and retrieving asset paths. The service plays an essential role in updating
     * the application's visual theme and associated resources.
     * <p>
     * Key Responsibilities:
     * - Provides the current texture pack number.
     * - Switches between available texture packs.
     * - Generates file paths for assets based on the current texture pack.
     */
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


