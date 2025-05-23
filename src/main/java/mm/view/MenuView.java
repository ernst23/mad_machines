package mm.view;

import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.AnchorPane;
import javafx.stage.Stage;

public class MenuView {
    private final AnchorPane root;
    private final Scene scene;
    private final Button playBtn;
    private final Button exitBtn;

    public MenuView() {
        // 1) Levelauswahl-Hintergrund (nicht mehr startbildschirm.png)
        Image selectImg = new Image(getClass()
                .getResource("/assets/levelauswahl.png")
                .toExternalForm());
        ImageView selectView = new ImageView(selectImg);
        selectView.setFitWidth(900);
        selectView.setFitHeight(600);

        // 2) Buttons
        playBtn = new Button("Select Level");
        playBtn.setPrefSize(290, 80);
        playBtn.setStyle(
                "-fx-background-color: #d9d9d9; " +
                        "-fx-border-width:12; " +
                        "-fx-border-color: #5e8ab5;" +
                        "-fx-background-radius:25;" +
                        "-fx-border-radius:15;"
        );
        playBtn.setLayoutX(325);
        playBtn.setLayoutY(450);

        exitBtn = new Button("End Game!");
        exitBtn.setPrefSize(150, 50);
        exitBtn.setStyle(
                "-fx-background-color: #d9d9d9; " +
                        "-fx-border-width:12; " +
                        "-fx-border-color: #5e8ab5;" +
                        "-fx-background-radius:25;" +
                        "-fx-border-radius:15;"
        );
        exitBtn.setLayoutX(700);
        exitBtn.setLayoutY(525);

        // 3) Root und Scene
        root = new AnchorPane(selectView, playBtn, exitBtn);
        scene = new Scene(root, 900, 600);
    }

    /**
     * Setzt diese Menu-Scene in die übergebene Stage und zeigt sie.
     */
    public void render(Stage stage) {
        stage.setScene(scene);
    }

    public Button getPlayButton() {
        return playBtn;
    }

    public Button getExitButton() {
        return exitBtn;
    }
}
