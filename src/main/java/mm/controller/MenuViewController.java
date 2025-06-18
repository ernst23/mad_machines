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
 * The type Menu view controller.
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

    //Bei allen Types für die es nur eine Größe gibt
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