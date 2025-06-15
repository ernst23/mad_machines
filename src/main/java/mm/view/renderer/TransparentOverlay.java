package mm.view.renderer;

import javafx.scene.layout.Pane;
import org.jbox2d.dynamics.Body;

public class TransparentOverlay extends Pane {
    private final Body body;
    
    public TransparentOverlay(Body body, double width, double height) {
        this.body = body;
        this.setPickOnBounds(true); // Nur auf tatsächliche Form reagieren
        this.setMouseTransparent(false);

        // Größe des Overlays setzen
        setPrefSize(width, height);
        
        // Overlay vollständig transparent machen
        //setStyle("-fx-background-color: transparent;");
        
        // Optional: Bei Debugging sichtbar machen
        setStyle("-fx-background-color: rgba(255,0,0,0.2);");
    }
    
    public Body getBody() {
        return body;
    }
}