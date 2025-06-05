package mm.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.TilePane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import mm.model.Level;
import mm.service.LevelService;
import mm.service.NavigationService;

import java.io.File;

/**
 * The type Menu view controller.
 */
public class MenuViewController {
    @FXML
    private Button editorBtn;

    @FXML
    private Button exitBtn;

    @FXML
    private ScrollPane scrollPane;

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
        editorBtn.setOnAction(event -> navigationService.showLevelEditor());
        exitBtn.setOnAction(event -> System.exit(0));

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

    private Button getButton(Level level, String levelName) {
        Button levelButton = new Button();
        if(!level.getUnlocked()) {
            levelButton.setText(level.getName() + " LOCKED!");
        }else{
            levelButton.setText(level.getName());
            levelButton.setOnAction(e -> {
                System.out.println("Level geladen: " + levelName);
                navigationService.showLevel(levelName);
            });
        }
        return levelButton;
    }

    private Pane createPane(Level level, String levelName){
        Pane pane = new Pane();
        pane.setPrefSize(200, 100);

        Rectangle rect = new Rectangle(200, 100, Color.LIGHTBLUE);

        HBox textBox = new HBox();
        textBox.setSpacing(10);
        textBox.setPrefSize(200, 25);
        
        Label nameLabel = new Label(level.getName());
        nameLabel.setTextFill(Color.WHITE);
        nameLabel.setPadding(new javafx.geometry.Insets(10, 10, 10, 10));
        Label lockedLabel = new Label("LOCKED!");
        lockedLabel.setTextFill(Color.RED);
        lockedLabel.setPadding(new javafx.geometry.Insets(10, 10, 10, 10));

        textBox.getChildren().addAll(nameLabel, lockedLabel);
        pane.getChildren().addAll(rect, textBox);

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
}