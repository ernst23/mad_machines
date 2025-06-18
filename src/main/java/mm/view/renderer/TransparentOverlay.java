package mm.view.renderer;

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
            controller.handleCanvasClick(event);
            event.consume();
        });

    }

    public void setController(SimulationController controller) {
        this.controller = controller;
    }

    public Body getBody() {
        return body;
    }
}