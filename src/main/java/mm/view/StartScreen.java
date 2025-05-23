package mm.view;

import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.AnchorPane;

public class StartScreen {
    private final AnchorPane root;
    private final Scene scene;
    private final Button playButton;

    public StartScreen() {
        // Hintergrundbild
        Image startImg = new Image(getClass()
                .getResource("/assets/startbildschirm.png")
                .toExternalForm());
        ImageView startView = new ImageView(startImg);
        startView.setFitWidth(900);
        startView.setFitHeight(600);

        // Play-Button
        playButton = new Button("Play Game!");
        playButton.setPrefSize(290, 80);
        playButton.setStyle(
                "-fx-background-color: #d9d9d9; " +
                        "-fx-border-width:12; " +
                        "-fx-border-color: #5e8ab5;" +
                        "-fx-background-radius:25;" +
                        "-fx-border-radius:15;"
        );
        playButton.setLayoutX(325);
        playButton.setLayoutY(450);

        // Root + Scene
        root = new AnchorPane(startView, playButton);
        scene = new Scene(root, 900, 600);
    }

    public Scene getScene() {
        return scene;
    }

    public Button getPlayButton() {
        return playButton;
    }
}
