package mm.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.layout.HBox;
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
    private Button levelOneBtn;

    @FXML
    private Button levelTwoBtn;

    @FXML
    private HBox levelAuswahl;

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
                        Button levelButton = new Button(level.getName());
                        levelButton.setOnAction(e -> {
                            System.out.println("Level geladen: " + levelName);
                            navigationService.showLevel(levelName);
                        });
                        levelAuswahl.getChildren().add(levelButton);
                    } catch (Exception e) {
                        System.err.println("Fehler beim Laden des Levels " + levelName + ": " + e.getMessage());
                    }


                }
            }
        } else {
            System.err.println("Ordner 'level' nicht gefunden.");
        }

    }
}