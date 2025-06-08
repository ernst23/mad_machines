package mm.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Font;
import mm.model.Item;
import mm.model.ItemType;
import mm.model.Level;
import mm.service.LevelService;
import mm.service.NavigationService;

import java.io.File;

import static mm.config.PhysicsConfig.*;

/**
 * The type Menu view controller.
 */
public class MenuViewController {
    @FXML
    private Button editorBtn;

    @FXML
    private Button exitBtn;

    @FXML
    private TilePane tilePane;

    private NavigationService navigationService;
    private static final String LEVEL_FOLDER = "src/main/resources/level";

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
        //editorBtn.setOnAction(event -> navigationService.showLevelEditor());
        exitBtn.setOnAction(event -> System.exit(0));

        BorderPane editorPane = new BorderPane();
        editorPane.setPrefSize(180, 120);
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
                    try{
                        Level level = levelService.loadLevel(levelName);
                        //Button levelButton = getButton(level, levelName);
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

    private Pane createPane(Level level, String levelName){
        StackPane pane = new StackPane();
        pane.setPrefSize(180, 120);

        // Preview im Hintergrund
        Pane preview = createLevelPreview(level);

        // Text-Container
        VBox textBox = new VBox();
        textBox.setAlignment(javafx.geometry.Pos.CENTER);
        textBox.setSpacing(5);

        // Level-Name
        Label nameLabel = new Label(level.getName());
        nameLabel.setTextFill(Color.WHITE);
        nameLabel.setFont(new Font("Roboto", 24));

        // Lock-Status
        Label lockedLabel = new Label("LOCKED!");
        lockedLabel.setTextFill(Color.RED);
        lockedLabel.setFont(new Font("Roboto", 12));


        textBox.getChildren().addAll(nameLabel, lockedLabel);

        // Komponenten zum StackPane hinzufügen (Reihenfolge wichtig: zuerst Preview, dann Text)
        pane.getChildren().addAll(preview, textBox);

        if(!level.getUnlocked()) {
            lockedLabel.setText("LOCKED!");
        }else{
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
        final int PREVIEW_HEIGHT = 120; // Pixel
        final int GRID_COLS = 18;       // Anzahl der Spalten im Raster
        final int GRID_ROWS = 12;       // Anzahl der Zeilen im Raster
        
        // Größe einer Rasterzelle berechnen
        final double CELL_WIDTH = (double) PREVIEW_WIDTH / GRID_COLS;
        final double CELL_HEIGHT = (double) PREVIEW_HEIGHT / GRID_ROWS;

        Pane pane = new Pane();
        pane.setPrefSize(PREVIEW_WIDTH, PREVIEW_HEIGHT);
        pane.setStyle("-fx-background-color: lightblue;"); // Optional: hellblauer Hintergrund

        for (Item item: level.getFixedItems()) {
            switch (item.getItemType()) {
                case DOMINO:
                case PLANK:
                case BUCKET:
                    double itemWidth = getWidth(item.getItemType()) * CELL_WIDTH;
                    double itemHeight = getHeight(item.getItemType()) * CELL_HEIGHT;
                    double xPos = item.getPositionX() * CELL_WIDTH;
                    double yPos = (GRID_ROWS - item.getPositionY() - getHeight(item.getItemType())) * CELL_HEIGHT;

                    Rectangle rect = new Rectangle(itemWidth, itemHeight);
                    rect.setX(xPos);
                    rect.setY(yPos);


                    switch (item.getItemType()) {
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
                    double itemSize = getHeight(item.getItemType()) * CELL_HEIGHT;
                    double xPos1 = item.getPositionX() * CELL_WIDTH;
                    double yPos1 = (GRID_ROWS - item.getPositionY() - getHeight(item.getItemType())) * CELL_HEIGHT;

                    Rectangle quad = new Rectangle(itemSize, itemSize);
                    quad.setX(xPos1);
                    quad.setY(yPos1);

                    switch (item.getItemType()) {
                        case WIN_ZONE:
                            quad.setFill(Color.TRANSPARENT);
                            quad.setStroke(Color.LIGHTGREEN);
                            break;
                        case NO_PLACE_ZONE:
                            quad.setFill(Color.TRANSPARENT);
                            quad.setStroke(Color.ORANGERED);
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
                    double itemRadius = getSize(item.getItemType()) * CELL_HEIGHT /2;
                    double xPos2 = item.getPositionX() * CELL_WIDTH;
                    double yPos2 = (GRID_ROWS - item.getPositionY()) * CELL_HEIGHT;

                    Circle circle = new Circle(itemRadius);
                    circle.setCenterX(xPos2);
                    circle.setCenterY(yPos2);

                    switch (item.getItemType()) {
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
}