package mm.view.renderer;

import javafx.scene.layout.Pane;
import mm.controller.SimulationController;
import org.jbox2d.dynamics.Body;

/**
 * The TransparentOverlay class represents a custom JavaFX Pane with specific characteristics
 * for interaction and visualization. It is designed to be transparent with drag-and-drop
 * functionality, making it suitable for visual overlays in simulations or graphical environments.
 *
 * This class allows click event handling through a simulation controller, and it
 * encapsulates a Body object to represent its associated entity in the simulation.
 *
 * Key Features:
 * - Fixed size with customizable width and height.
 * - Transparent background with RGBA configuration.
 * - Handles mouse click events and delegates them to a controller.
 */
public class TransparentOverlay extends Pane {
    private final Body body;
    private SimulationController controller;

    /**
     * Constructs a new TransparentOverlay object with the specified Body, width, and height.
     * This enhancement to the JavaFX Pane includes fixed dimensions, a partially transparent
     * background, and mouse interaction capabilities configured to handle click events.
     *
     * @param body  the Body object associated with this overlay, representing its entity
     *              within the simulation or graphical environment.
     * @param width the width of the overlay in pixels.
     * @param height the height of the overlay in pixels.
     */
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
        setStyle("-fx-background-color: rgba(0, 0, 0, 0);");

        this.setOnMouseClicked(event -> {
            controller.handleCanvasClick(event);
            event.consume();
        });

    }

    /**
     * Sets the SimulationController for this TransparentOverlay, enabling it to handle
     * mouse click events and other interactions delegated to the specified controller.
     *
     * @param controller the SimulationController that will handle interactions and events
     *                   for this TransparentOverlay.
     */
    public void setController(SimulationController controller) {
        this.controller = controller;
    }

    /**
     * Returns the Body object associated with this TransparentOverlay instance.
     * The Body represents the related entity or object within the simulation
     * or graphical environment.
     *
     * @return the Body object associated with this TransparentOverlay.
     */
    public Body getBody() {
        return body;
    }
}