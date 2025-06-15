package mm.view.renderer;

import javafx.scene.layout.Pane;
import org.jbox2d.dynamics.Body;

public class TransparentOverlay extends Pane {
    private final Body body;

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
    }

    public Body getBody() {
        return body;
    }
}