package mm.gui;

import javafx.animation.AnimationTimer;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.TextField;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;

public class Gui extends Application {

    @Override
    public void start(Stage primaryStage) {
        primaryStage.setTitle("Mad Machines!");

        //Bild Startbildschirm importieren
        Image start = new Image(getClass().getResource("/assets/startbildschirm.png").toExternalForm());
        ImageView startview = new ImageView(start);
        //Groeße vom Bild definieren
        startview.setFitHeight(600);
        startview.setFitWidth(900);

        //Button auf Startbildschirm
        Button btn = new Button("Play Game!");
        btn.setPrefSize(290, 80);
        btn.setStyle("-fx-background-color: #d9d9d9; -fx-border-width:12; -fx-border-color: #5e8ab5;-fx-background-radius: 25;-fx-border-radius:15");
        //Textfeld Levelauswahl
        TextField tf = new TextField("Willkommen in der Levelauswahl!");
        tf.setPrefSize(300, 50);
        //Button um Spiel zu beenden
        Button gameEndBtn = new Button("End Game!");
        gameEndBtn.setPrefSize(290, 80);


        //Startbildschirm Layout
        AnchorPane ap = new AnchorPane(startview);
        Scene startScene = new Scene(ap, 900, 600);
        ap.getChildren().addAll(btn);
        //Größe Button "Play Game!"
        btn.setLayoutX(325);
        btn.setLayoutY(450);
        //Hauptmenu stage, die sich beim Start des Spiels öffnet
        primaryStage.setScene(startScene);
        primaryStage.setResizable(false); //sorgt dafuer, dass sich die Fenstergröße nicht mehr verändern lässt
        primaryStage.show();

        //Level menu
        AnchorPane ap2 = new AnchorPane();
        Scene menuScene = new Scene(ap2, 900, 600);
        ap2.getChildren().addAll(tf, gameEndBtn);
        tf.setLayoutX(375);
        tf.setLayoutY(100);

        //wenn der Button mit "Play Game!" gedrückt wird, soll die Szene zu Menuauswahl gewechselt werden
        btn.setOnAction(event -> {primaryStage.setScene(menuScene);});
            }

    public static void main(String[] args) {
        launch(args);
    }
}
