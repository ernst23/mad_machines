package mm.view.renderer;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.image.Image;
import mm.service.TextureService;

/**
 * The type Grid renderer.
 */
public class GridRenderer {
    private final GraphicsContext gc;
    private static final double GRID_SIZE = 30;

    /**
     * Instantiates a new Grid renderer.
     *
     * @param gc the gc
     */
    public GridRenderer(GraphicsContext gc) {
        this.gc = gc;
    }

    /**
     * Render.
     *
     * @param width  the width
     * @param height the height
     */
    public void render(double width, double height) {
        gc.clearRect(0, 0, width, height);
        drawBackground(width, height);
        drawGrid(width, height);
    }

    public void drawBackground(double width, double height) {
        Image background = TextureService.getImageOrNull("LevelBackground.png");

            if (background != null) {
            gc.drawImage(background, 0, 0, width, height);
        } else {
            gc.setFill(Color.WHITE);
            gc.fillRect(0, 0, width, height);
        }

    }

    private void drawGrid(double width, double height) {
        gc.setStroke(Color.LIGHTGRAY);
        gc.setLineWidth(0.5);

        // Vertikale Linien
        for (double x = 0; x <= width; x += GRID_SIZE) {
            gc.strokeLine(x, 0, x, height);
        }

        // Horizontale Linien
        for (double y = 0; y <= height; y += GRID_SIZE) {
            gc.strokeLine(0, y, width, y);
        }
    }
}