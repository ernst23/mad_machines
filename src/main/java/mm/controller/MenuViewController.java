package mm.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Font;
import mm.model.Item;
import mm.model.ItemType;
import mm.model.Level;
import mm.model.LevelProgress;
import mm.service.LevelService;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import mm.service.NavigationService;
import mm.service.PathService;

import java.io.File;

import static mm.config.PhysicsConfig.*;

/**
 * The {@code MenuViewController} class is responsible for managing the display and interactivity
 * of the main menu view in the application. It serves as the controller for the menu interface,
 * handling initialization, user interactions, and navigation to different sections of the application.
 */
public class MenuViewController {
    @FXML
    private Button exitBtn;

    @FXML
    private TilePane tilePane;

    @FXML
    private ImageView backgroundImage;
    @FXML
    private Button themeButton;

    private NavigationService navigationService;
    private static final String LEVEL_FOLDER = "src/main/resources/level";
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
     * Initializes the UI components and sets up the event handlers for menu functionality.
     *
     * This method is responsible for:
     * - Setting up the action handler for the themeButton to allow switching between texture packs,
     *   updating the UI theme, and displaying the current pack number.
     * - Setting the initial theme based on the current texture pack.
     * - Configuring the exit button to terminate the application when clicked.
     * - Adding a sandbox button that navigates to the level editor when clicked.
     * - Dynamically loading level buttons by scanning for `.json` level files in the specified
     *   LEVEL_FOLDER directory, creating UI nodes for each level, and adding them to the tilePane.
     * - Handling exceptions during level file loading and logging errors for missing or invalid files.
     *
     * This method is annotated with `@FXML` to link it with the corresponding JavaFX UI elements
     * in the FXML file.
     */
    @FXML
    private void initialize() {
        themeButton.setOnAction(event -> {
            pathService.switchToNextPack();
            updateTheme();
            themeButton.setText("₊⊹ " + pathService.getCurrentPackNumber());
        });

        // Initialen Theme-Text setzen
        themeButton.setText("₊⊹ " + pathService.getCurrentPackNumber());
        updateTheme();

        exitBtn.setOnAction(event -> System.exit(0));

        //Oberfläche Sandbox
        BorderPane editorPane = new BorderPane();
        editorPane.setPrefSize(180, 140);
        Label nameLabel = new Label("Sandbox");
        nameLabel.setTextFill(Color.WHITE);
        nameLabel.setFont(new Font("Roboto", 24));
        editorPane.setStyle("-fx-background-color: lightblue;");
        editorPane.setCenter(nameLabel);
        editorPane.setOnMouseClicked(e -> {
            navigationService.showLevelEditor();
        });
        tilePane.getChildren().add(editorPane);

        LevelService levelService = new LevelService();

        //Level Button basierend auf den vorhandenen .json Dateien aus dem Level Ordner laden
        File folder = new File(LEVEL_FOLDER);
        if (folder.exists() && folder.isDirectory()) {
            File[] levelFiles = folder.listFiles((dir, name) -> name.endsWith(".json"));
            if (levelFiles != null) {
                for (File file : levelFiles) {
                    String levelName = file.getName().replace(".json", "");
                    try {
                        Level level = levelService.loadLevel(levelName);
                        Pane pane = createPane(level, levelName);
                        tilePane.getChildren().add(pane);
                    } catch (Exception e) {
                        System.err.println("Fehler beim Laden des Levels " + levelName + ": " + e.getMessage());
                    }


                }
            }
        } else {
            System.err.println("Ordner 'level' nicht gefunden.");
        }
    }

    /**
     * Creates a JavaFX Pane component for representing a level in the menu.
     * The pane includes a level preview, level name, and lock status.
     *
     * @param level the Level object containing the data to be displayed on the Pane
     * @param levelName the name of the level to be displayed
     * @return a configured Pane instance containing visual representation of the level
     */
    private Pane createPane(Level level, String levelName) {
        StackPane pane = new StackPane();
        pane.setPrefSize(180, 140);

        // Preview im Hintergrund
        Pane preview = createLevelPreview(level);

        // Text-Container
        VBox textBox = new VBox();
        textBox.setAlignment(javafx.geometry.Pos.CENTER);
        textBox.setSpacing(5);

        // Level-Name
        Label nameLabel = new Label(level.getLevelName());
        nameLabel.setTextFill(Color.WHITE);
        nameLabel.setFont(new Font("Roboto", 24));

        // Lock-Status
        Label lockedLabel = new Label("LOCKED!");
        lockedLabel.setTextFill(Color.RED);
        lockedLabel.setFont(new Font("Roboto", 12));


        textBox.getChildren().addAll(nameLabel, lockedLabel);

        // Komponenten zum StackPane hinzufügen (Reihenfolge wichtig: zuerst Preview, dann Text)
        pane.getChildren().addAll(preview, textBox);

        LevelProgress levelProgress = LevelProgress.getInstance();

        if (!levelProgress.isLevelUnlocked(level.getLevelId())) {
            lockedLabel.setText("LOCKED!");
        } else {
            lockedLabel.setText("");
            pane.setOnMouseClicked(e -> {
                System.out.println("Level geladen: " + levelName);
                navigationService.showLevel(levelName);
            });
        }
        return pane;
    }

    /**
     * Creates a JavaFX Pane that provides a visual preview of the specified level.
     * The preview includes graphical representations of items and zones in the level,
     * displayed with appropriate scaling and styling.
     *
     * @param level the Level object containing data about the items and zones to be visualized
     * @return a JavaFX Pane displaying the level preview
     */
    public Pane createLevelPreview(Level level) {
        // Feste Größen für die Preview definieren
        final int PREVIEW_WIDTH = 180;  // Pixel
        final int PREVIEW_HEIGHT = 140; // Pixel
        final int GRID_COLS = 18;       // Anzahl der Spalten im Raster
        final int GRID_ROWS = 14;       // Anzahl der Zeilen im Raster
        // Skalierungsfaktor basierend auf PIXELS_PER_METER
        final double SCALE = PREVIEW_WIDTH / (GRID_COLS * PIXELS_PER_METER);


        // Größe einer Rasterzelle berechnen
        final double CELL_WIDTH = (double) PREVIEW_WIDTH / GRID_COLS;
        final double CELL_HEIGHT = (double) PREVIEW_HEIGHT / GRID_ROWS;

        Pane pane = new Pane();
        pane.setPrefSize(PREVIEW_WIDTH, PREVIEW_HEIGHT);
        pane.setStyle("-fx-background-color: lightblue;"); // Optional: hellblauer Hintergrund

        for (Item item : level.getItems()) {
            //Mittelpunkt der Zellen
            double centerX = (item.getX() + 0.5) * CELL_WIDTH;
            double centerY = (GRID_ROWS - item.getY() - 0.5) * CELL_HEIGHT;

            switch (item.getType()) {
                case DOMINO:
                case PLANK:
                case BUCKET:
                    double itemWidth = getWidth(item.getType()) * PIXELS_PER_METER * SCALE;
                    double itemHeight = getHeight(item.getType()) * PIXELS_PER_METER * SCALE;

                    Rectangle rect = new Rectangle(itemWidth, itemHeight);
                    // Positioniere vom Zentrum aus
                    rect.setX(centerX - itemWidth / 2);
                    rect.setY(centerY - itemHeight / 2);


                    switch (item.getType()) {
                        case PLANK:
                            rect.setFill(Color.FIREBRICK);
                            break;
                        case DOMINO:
                            rect.setFill(Color.BLACK);
                            break;
                        case BUCKET:
                            rect.setFill(Color.GREY);
                            break;
                        default:
                            rect.setFill(Color.WHITE);
                    }
                    pane.getChildren().add(rect);
                    break;
                case BOX:
                case WIN_ZONE:
                case NO_PLACE_ZONE:
                    double itemSize = getSize(item.getType()) * PIXELS_PER_METER * SCALE;

                    Rectangle quad = new Rectangle(itemSize, itemSize);
                    quad.setX(centerX - itemSize / 2);
                    quad.setY(centerY - itemSize / 2);


                    switch (item.getType()) {
                        case WIN_ZONE:
                            //Position anpassen, da Zonen doppelt so groß wie Zelle
                            quad.setX(quad.getX());
                            quad.setY(quad.getY());

                            quad.setFill(Color.LIGHTGREEN);
                            quad.setOpacity(0.5);
                            break;
                        case NO_PLACE_ZONE:
                            quad.setX(quad.getX());
                            quad.setY(quad.getY());
                            quad.setFill(Color.RED);
                            quad.setOpacity(0.3);
                            break;
                        case BOX:
                            quad.setFill(Color.ORANGE);
                            break;
                        default:
                            quad.setFill(Color.WHITE);
                    }
                    pane.getChildren().add(quad);
                    break;
                case SOCCER_BALL:
                case TENNIS_BALL:
                case BALLOON:
                case LOG:
                case BOWLING_BALL:
                    double itemRadius = getSize(item.getType()) * PIXELS_PER_METER * SCALE;
                    double xPos2 = item.getX() * CELL_WIDTH;
                    double yPos2 = PREVIEW_HEIGHT - (item.getY() * CELL_HEIGHT) - (itemRadius * 2);

                    Circle circle = new Circle(itemRadius);
                    circle.setCenterX(centerX);
                    circle.setCenterY(centerY);

                    switch (item.getType()) {
                        case SOCCER_BALL:
                            circle.setFill(Color.BLUE);
                            break;
                        case TENNIS_BALL:
                            circle.setFill(Color.YELLOWGREEN);
                            break;
                        case BALLOON:
                            circle.setFill(Color.LIGHTGRAY);
                            break;
                        case LOG:
                            circle.setFill(Color.BROWN);
                            break;
                        case BOWLING_BALL:
                            circle.setFill(Color.VIOLET);
                            break;
                        default:
                            circle.setFill(Color.WHITE);
                    }
                    pane.getChildren().add(circle);
                    break;
            }
        }


        return pane;
    }

    /**
     * Determines and returns the width of a given item type.
     * This method provides a predefined width for specific item types such as
     * DOMINO, PLANK, and BUCKET. For unsupported item types, a default width of 0.5 is returned.
     *
     * @param type the type of the item for which the width is to be determined
     * @return the width of the specified item type, or a default width if the type is not explicitly supported
     */
    private double getWidth(ItemType type) {
        switch (type) {
            case DOMINO:
                return DOMINO_WIDTH;
            case PLANK:
                return PLANK_WIDTH;
            case BUCKET:
                return BUCKET_WIDTH;
            default:
                return 0.5;

        }
    }

    /**
     * Determines and returns the height of a given item type.
     * This method provides a predefined height for specific item types such as
     * DOMINO, PLANK, and BUCKET. For unsupported item types, a default height of 0.5 is returned.
     *
     * @param type the type of the item for which the height is to be determined
     * @return the height of the specified item type, or a default height if the type is not explicitly supported
     */
    private double getHeight(ItemType type) {
        switch (type) {
            case DOMINO:
                return DOMINO_HEIGHT;
            case PLANK:
                return PLANK_HEIGHT;
            case BUCKET:
                return BUCKET_HEIGHT;
            default:
                return 0.5;
        }
    }

    /**
     * Determines and returns the size of a given item type.
     * This method uses predefined sizes for specific item types, such as ZONE_SIZE for zones,
     * BOX_SIZE for boxes, and individual radii values for balls and similar items.
     * For unsupported or unhandled types, a default size of 0.5 is returned.
     *
     * @param type the type of the item for which the size is to be determined
     * @return the size of the specified item type, or a default size if the type is not explicitly supported
     */
    private double getSize(ItemType type) {
        switch (type) {
            case WIN_ZONE:
            case NO_PLACE_ZONE:
                return ZONE_SIZE;
            case BOX:
                return BOX_SIZE;
            case SOCCER_BALL:
                return SOCCER_BALL_RADIUS;
            case TENNIS_BALL:
                return TENNIS_BALL_RADIUS;
            case BOWLING_BALL:
                return BOWLING_BALL_RADIUS;
            case LOG:
                return LOG_RADIUS;
            case BALLOON:
                return BALLOON_RADIUS;
            default:
                return 0.5;
        }
    }

    /**
     * Updates the UI theme based on the current texture pack and applies a new background image
     * and theme button style accordingly.
     *
     * This method performs the following:
     * 1. Retrieves the path to the background image asset for the menu based on the current texture pack.
     * 2. Loads an image from the retrieved path and updates the menu's background image.
     * 3. Adjusts the text color of the theme button based on the current texture pack:
     *    - Sets the text color to grey for texture pack 1.
     *    - Sets the text color to white for all other texture packs.
     */
    private void updateTheme() {
        String backgroundPath = pathService.getAssetPath("MenuBackground.png");
        Image newImage = new Image(getClass().getResourceAsStream(backgroundPath));
        backgroundImage.setImage(newImage);

        if (pathService.getCurrentPackNumber() == 1) {
            themeButton.setStyle("-fx-text-fill: grey;"); // Beispiel: Rot für Pack 1
        } else {
            themeButton.setStyle("-fx-text-fill: white;");
        }
    }

}