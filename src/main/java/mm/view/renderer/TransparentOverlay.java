package mm.view.renderer;

import javafx.scene.input.MouseButton;
import javafx.scene.layout.Pane;
import mm.controller.SimulationController;
import org.jbox2d.dynamics.Body;

public class TransparentOverlay extends Pane {
    private final Body body;
    private SimulationController controller;

    public TransparentOverlay(Body body, double width, double height) {
        this.body = body;
        
        // Wichtige Eigenschaften für Drag & Drop
        this.setPickOnBounds(true);
        this.setMouseTransparent(false);

        // Größe setzen
        setPrefSize(width, height);
        setMinSize(width, height);
        setMaxSize(width, height);

        // Grundstil
        setStyle("-fx-background-color: rgba(0, 255, 0, 0.1);");

        this.setOnMouseClicked(event -> {
            if (event.getButton() == MouseButton.PRIMARY) {
                System.out.println("Linke Maustaste wurde geklickt.");
                double absolutX = event.getX() + this.getTranslateX();
                double absolutY = event.getY() + this.getTranslateY();

                controller.handlePrimaryClick(event,absolutX, absolutY);
            } else if (event.getButton() == MouseButton.SECONDARY) {
                System.out.println("Rechte Maustaste wurde geklickt.");
                double absolutX = event.getX() + this.getTranslateX();
                double absolutY = event.getY() + this.getTranslateY();

                controller.handleRightClick(event,absolutX, absolutY);
            } else if (event.getButton() == MouseButton.MIDDLE) {
                System.out.println("Mittlere Maustaste wurde geklickt.");
            }
        });

    }
    public void setController(SimulationController controller){
        this.controller = controller;
    }

    public Body getBody() {
        return body;
    }
}