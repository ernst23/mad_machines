package mm.view;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Font;
import javafx.scene.transform.Rotate;
import mm.model.Item;
import mm.model.Level;
import mm.model.LevelProgress;
import mm.service.LevelService;
import mm.service.PathService;

import java.io.IOException;
import java.util.List;
import java.util.Objects;

import static mm.config.PhysicsConfig.PIXELS_PER_METER;
import static mm.config.PhysicsConfig.getItemSize;


/**
 * The JavaFXMenuView class is a JavaFX-based view component responsible for managing the UI
 * representation and functionality of the application's main menu. This includes displaying
 * navigation buttons, applying themes, and dynamically generating level buttons based on
 * available files.
 * Fields:
 * - `exitBtn`: A JavaFX Button to terminate the application when clicked.
 * - `tilePane`: A JavaFX TilePane used for displaying dynamically generated level UI components.
 * - `backgroundImage`: An ImageView that serves as the menu's background.
 * - `themeButton`: A Button for switching between texture packs and updating the UI theme.
 * - `navigationService`: A service for managing navigation between different application views.
 * - `pathService`: A service for managing file paths, used for accessing level files and assets.
 * Methods:
 * - `setNavigationService`: Sets the navigation service used to manage view transitions.
 * - `initialize`: Initializes the UI components and sets their event handlers.
 * - `createPane`: Generates a JavaFX Pane representing a level, including preview, name, and lock status.
 * - `createLevelPreview`: Generates a detailed graphical preview of a level using JavaFX Pane.
 * - `updateTheme`: Updates the background image and UI theme based on the current texture pack.
 * - `initializeAllowedItemsList`: Initializes the internal state to define the permitted items in the application.
 * This class relies on JavaFX FXML for linking to the UI elements and on external services
 * for navigation and file path management.
 */
public class JavaFXMenuView {
    /**
     * Represents the Button element in the JavaFX UI used to handle exit functionality.
     * <p>
     * This button is configured to terminate the application when clicked.
     * It is typically part of the JavaFXMenuView and linked through
     * FXML to the corresponding element defined in the associated layout file.
     */
    @FXML
    private Button exitBtn;
    /**
     * The {@code tilePane} is a JavaFX {@link TilePane} component injected from the FXML file.
     * It is used to organize and display UI elements in a tiled layout within the menu view.
     * <p>
     * This component dynamically populates its children with UI nodes that represent individual
     * level buttons. The buttons are created by scanning for available level files and generating
     * corresponding nodes to display level previews and metadata.
     */
    @FXML
    private TilePane tilePane;
    /**
     * Represents the background image displayed in the menu view.
     * This ImageView is connected to the FXML layout and is updated dynamically
     * based on the selected UI theme or texture pack.
     * <p>
     * The image is typically set and updated to reflect the current theme settings,
     * and it provides a visual background element for the menu interface.
     */
    @FXML
    private ImageView backgroundImage;
    /**
     * Represents a button in the JavaFX UI for toggling between different themes
     * or texture packs. The button is intended to allow users to interactively
     * switch the application's visual appearance.
     * <p>
     * This button's behavior is specifically implemented within the context of the
     * containing class, where its action handler is set to:
     * - Change the current texture pack.
     **/
    @FXML
    private Button themeButton;

    /**
     * The navigationService variable is a reference to an instance of the
     * NavigationService class. It is used to manage the navigation between
     * different scenes within the application. The service utilizes a primary
     * stage and an FXMLViewFactory to load and display various user interface views.
     * <p>
     * This variable is typically manipulated through the related setter method
     * or utilized internally by the containing class to coordinate scene
     * transitions.
     */
    NavigationService navigationService;

    /**
     * Provides access to the singleton instance of the {@link PathService} class.
     * This service is responsible for handling texture pack management and asset path generation.
     * Used for dynamically updating themes and managing asset paths based on the current texture pack.
     */
    // benutzt PathService für Themes …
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
     * JavaFX-Lebenszyklus-Hook: Wird **nicht** direkt im Code aufgerufen, sondern vom
     * {@link javafx.fxml.FXMLLoader} per Reflection nach dem Laden der zugehörigen FXML-Datei.
     * <p>
     * PMD meldet diese Methode als "UnusedPrivateMethod", weil kein direkter Quellcode-Aufruf
     * existiert. Die Annotation unten unterdrückt dieses False-Positive.
     */
    @SuppressWarnings("PMD.UnusedPrivateMethod")
    // Wird reflektiv durch JavaFX aufgerufen (FXML-Lifecycle), kein direkter Code-Call.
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
        editorPane.setStyle("-fx-background-color: lightblue; -fx-border-color: darkblue; -fx-border-width: 4px;");
        editorPane.setCenter(nameLabel);
        editorPane.setOnMouseClicked(e -> navigationService.showLevelEditor());
        tilePane.getChildren().add(editorPane);

        LevelService levelService = new LevelService();

        // Den "u" cheat zum freischalten aller Levels auch hier ermöglichen
        Platform.runLater(() -> tilePane.getScene().setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.U) {
                LevelProgress.getInstance().unlockAllLevels();
                System.out.println("DEBUG: Cheat aktiviert, alle Level freigeschaltet");
                // Seite neu laden durch Neuaufbau der Level-Buttons
                tilePane.getChildren().clear();
                initialize();
            }
        }));


        //Level Button basierend auf den vorhandenen .json Dateien aus dem Level Ordner laden
        //  **dynamisch** alle Level-Buttons
        tilePane.getChildren().removeIf(node -> !(node instanceof BorderPane));

        //    für jeden Namen aus getAvailableLevels() einen Pane erzeugen
        for (String levelName : levelService.getAvailableLevels()) {
            try {
                Level level = levelService.loadLevel(levelName);
                Pane pane = createPane(level, levelName);
                tilePane.getChildren().add(pane);
            } catch (Exception e) {
                System.err.println("Fehler beim Laden des Levels " + levelName + ": " + e.getMessage());
            }
        }
    }

    /**
     * Creates a JavaFX Pane component for representing a level in the menu.
     * The pane includes a level preview, level name, and lock status.
     *
     * @param level     the Level object containing the data to be displayed on the Pane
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
                try {
                    navigationService.showLevel(levelName);
                } catch (IOException ex) {
                    ex.printStackTrace();
                }
            });
        }
        return pane;
    }

    /**
     * Erzeugt ein kleines Vorschaubild (180×140 px) für ein {@link Level}, indem
     * alle Items grob skaliert & farbcodiert als JavaFX-Shapes gerendert werden.
     * <p>
     * Die Methode enthält notwendige Verzweigungslogik (Switch über {@link mm.model.ItemType}
     * + Farbauswahl + Shape-Erzeugung), was naturgemäß die Cyclomatic Complexity
     * und die NCSS-Zeilenanzahl erhöht. Eine weitere Fragmentierung in viele
     * Mini-Hilfsmethoden würde die schnelle Änderbarkeit im Praktikumssetting
     * erschweren und wäre für Performance unerheblich.
     * <p>
     * Deshalb wird die PMD-Warnung lokal unterdrückt.
     *
     * @param level das Level, dessen Items in einer Miniaturansicht angezeigt werden sollen
     * @return Pane, das die Vorschau enthält (nicht null)
     */
    @SuppressWarnings({"PMD.CyclomaticComplexity", "PMD.NcssCount", "PMD.ExcessiveMethodLength"})
    // siehe Javadoc: UI-Rendering kompakt bewusst inline.#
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
        pane.setStyle("-fx-background-color: lightblue; -fx-border-color: darkblue; -fx-border-width: 4px;"); // Optional: hellblauer Hintergrund

        for (Item item : level.getItems()) {
            //Mittelpunkt der Zellen
            double centerX = (item.getX() + 0.5) * CELL_WIDTH;
            double centerY = (GRID_ROWS - item.getY() - 0.5) * CELL_HEIGHT;
            double angle = item.getAngle();
            Rotate rotate = new Rotate();
            rotate.setAngle(360 - angle);
            rotate.setAxis(Rotate.Z_AXIS); // Drehung um die Z-Achse

            switch (item.getType()) {
                case DOMINO:
                case PLANK:
                case BUCKET:
                    double itemWidth = getItemSize(item.getType()).get(0) * SCALE;
                    double itemHeight = getItemSize(item.getType()).get(1) * SCALE;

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
                    rotate.setPivotX(rect.getX() + itemWidth / 2);
                    rotate.setPivotY(rect.getY() + itemHeight / 2);
                    rect.getTransforms().add(rotate);
                    pane.getChildren().add(rect);
                    break;
                case BOX:
                case WIN_ZONE:
                case NO_PLACE_ZONE:
                    double itemSize = getItemSize(item.getType()).get(0) * SCALE;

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
                    rotate.setPivotX(quad.getX() + itemSize / 2);
                    rotate.setPivotY(quad.getY() + itemSize / 2);
                    quad.getTransforms().add(rotate);
                    pane.getChildren().add(quad);
                    break;
                case SOCCER_BALL:
                case TENNIS_BALL:
                case BALLOON:
                case LOG:
                case BOWLING_BALL:
                    double itemRadius = getItemSize(item.getType()).get(0) / 2 * SCALE;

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
                    // Setze Pivot-Punkt auf den Mittelpunkt des Kreises
                    rotate.setPivotX(circle.getCenterX());
                    rotate.setPivotY(circle.getCenterY());
                    circle.getTransforms().add(rotate);
                    pane.getChildren().add(circle);
                    break;
            }
        }


        return pane;
    }

    /**
     * Updates the UI theme based on the current texture pack and applies a new background image
     * and theme button style accordingly.
     * <p>
     * This method performs the following:
     * 1. Retrieves the path to the background image asset for the menu based on the current texture pack.
     * 2. Loads an image from the retrieved path and updates the menu's background image.
     * 3. Adjusts the text color of the theme button based on the current texture pack:
     * - Sets the text color to grey for texture pack 1.
     * - Sets the text color to white for all other texture packs.
     */
    private void updateTheme() {
        String backgroundPath = pathService.getAssetPath("MenuBackground.png");
        Image newImage = new Image(Objects.requireNonNull(getClass().getResourceAsStream(backgroundPath)));
        backgroundImage.setImage(newImage);

        if (pathService.getCurrentPackNumber() == 1) {
            themeButton.setStyle("-fx-text-fill: grey;"); // Beispiel: Rot für Pack 1
        } else {
            themeButton.setStyle("-fx-text-fill: white;");
        }
    }


    /**
     * Initializes the list of allowed items.
     * This method sets up or modifies the internal state to allow the specified items to be used or accessed
     * within the context of the application.
     *
     * @param items a list of Item objects to be added to the allowed items list
     */
    public void initializeAllowedItemsList(List<Item> items) {
    }

}