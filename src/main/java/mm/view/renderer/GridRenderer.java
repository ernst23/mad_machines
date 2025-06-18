package mm.view.renderer;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.image.Image;
import mm.service.TextureService;

/**
 * The GridRenderer class is responsible for rendering a visual grid on a graphics context.
 * It supports drawing a background image or solid color and superimposing a grid
 * pattern over a specified canvas area. The grid spacing, colors, and background
 * content are pre-configured within the class.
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

    /**
     * Draws the background for the canvas. If a background image is available, it is drawn
     * to fit the specified width and height. Otherwise, the background is filled with a solid white color.
     *
     * @param width  the width of the area to draw the background
     * @param height the height of the area to draw the background
     */
    public void drawBackground(double width, double height) {
        Image background = TextureService.getImageOrNull("LevelBackground.png");

            if (background != null) {
            gc.drawImage(background, 0, 0, width, height);
        } else {
            gc.setFill(Color.WHITE);
            gc.fillRect(0, 0, width, height);
        }

    }

    /**
     * Draws a grid on the canvas using the configured graphics context. The grid consists
     * of vertical and horizontal lines spaced evenly based on the predefined grid size.
     *
     * @param width  the width of the canvas where the grid will be drawn
     * @param height the height of the canvas where the grid will be drawn
     */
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