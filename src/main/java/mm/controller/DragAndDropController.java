package mm.controller;

import javafx.scene.Node;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.image.WritableImage;
import javafx.scene.input.*;
import mm.config.PhysicsConfig;
import mm.model.ItemType;
import mm.model.physics.PhysicsFactory;
import mm.service.TextureService;
import mm.view.renderer.TransparentOverlay;
import org.jbox2d.dynamics.Body;

import java.util.List;

/**
 * The DragAndDropController class provides functionality to enable drag-and-drop
 * interactions for movable objects within a simulation environment. It configures
 * various drag-and-drop event handlers, such as detection, over, and completion,
 * to facilitate object movement and visual feedback during interactions.
 */
public class DragAndDropController {
    private double dragStartX;
    private double dragStartY;

    /**
     * Enables a drag-and-drop mechanism for the specified {@code TransparentOverlay} object,
     * allowing it to handle draggable interactions for the associated {@code Body}.
     *
     * The implementation includes event handlers for drag detection, visual feedback,
     * drag-over, and drag completion. It allows only mutable physics bodies to be made draggable.
     *
     * @param overlay the TransparentOverlay instance to which drag-and-drop functionality is to be added
     * @param body the physics body associated with the overlay, determining if it is draggable
     */
    public void makeDraggable(TransparentOverlay overlay, Body body) {
        if (!PhysicsFactory.isMutable(body)) {
            return; // Nur veränderbare Bodies können verschoben werden
        }


        overlay.setOnDragDetected(event -> {
            dragStartX = event.getX();
            dragStartY = event.getY();


            Dragboard db = overlay.startDragAndDrop(TransferMode.MOVE);

            // Snapshot erstellen und als DragView setzen
            ItemType itemType = PhysicsFactory.getItemType(body);
            List<Float> size = getSize(itemType);
            Image image = TextureService.getImageOrNull(itemType);
            if (!(image == null)) {
                ImageView imageView = new ImageView(image);
                imageView.setFitWidth(size.get(0));  // Breite in Pixeln
                imageView.setFitHeight(size.get(1));
                WritableImage snapshot = imageView.snapshot(null, null);
                db.setDragView(snapshot, snapshot.getWidth()/2, snapshot.getHeight()/2);
            }

            ClipboardContent content = new ClipboardContent();
            content.putString("dragging");
            db.setContent(content);
            
            event.consume();
        });

        // Drag-Over-Handler für das Ziel
        overlay.setOnDragOver(event -> {
            if (event.getGestureSource() instanceof TransparentOverlay) {
                event.acceptTransferModes(TransferMode.MOVE);
            }
            event.consume();
        });

        // Drag-Entered für visuelles Feedback
        overlay.setOnDragEntered(event -> {
            if (event.getGestureSource() instanceof TransparentOverlay) {
                overlay.setStyle("-fx-border-color: #00ff00; -fx-border-width: 2; -fx-background-color: rgba(0, 255, 0, 0.1);");
            }
        });

        // Drag-Exited für visuelles Feedback zurücksetzen
        overlay.setOnDragExited(event -> {
            overlay.setStyle("-fx-background-color: rgba(0, 255, 0, 0.1);");
        });

        // Drag-Done-Handler für die Quelle
        overlay.setOnDragDone(event -> {
            if (event.getTransferMode() == TransferMode.MOVE) {
                event.consume();
            }
        });
    }

    /**
     * Retrieves the size dimensions (width and height) of a specified item type.
     *
     * The size is calculated based on the physical characteristics of the item
     * type and is converted to pixel units using the game's configuration settings.
     *
     * @param type the {@code ItemType} for which the size is to be determined
     * @return a {@code List<Float>} containing the width and height of the item, in pixels
     */
    private List getSize(ItemType type){
        float width = 0;
        float height = 0;

        switch (type) {
            case PLANK:
                width = PhysicsConfig.PLANK_WIDTH * PhysicsConfig.PIXELS_PER_METER;
                height = PhysicsConfig.PLANK_HEIGHT * PhysicsConfig.PIXELS_PER_METER;
                break;
            case LOG:
                width = height = PhysicsConfig.LOG_RADIUS * 2 * PhysicsConfig.PIXELS_PER_METER;
                break;
            case SOCCER_BALL:
                width = height = PhysicsConfig.SOCCER_BALL_RADIUS * 2 * PhysicsConfig.PIXELS_PER_METER;
                break;
            case BOWLING_BALL:
                width = height = PhysicsConfig.BOWLING_BALL_RADIUS * 2 * PhysicsConfig.PIXELS_PER_METER;
                break;
            case TENNIS_BALL:
                width = height = PhysicsConfig.TENNIS_BALL_RADIUS * 2 * PhysicsConfig.PIXELS_PER_METER;
                break;
            case BOX:
                width = height = PhysicsConfig.BOX_SIZE * PhysicsConfig.PIXELS_PER_METER;
                break;
            case DOMINO:
                width = PhysicsConfig.DOMINO_WIDTH * PhysicsConfig.PIXELS_PER_METER;
                height = PhysicsConfig.DOMINO_HEIGHT * PhysicsConfig.PIXELS_PER_METER;
                break;
            case BALLOON:
                width = height = PhysicsConfig.BALLOON_RADIUS * 2 * PhysicsConfig.PIXELS_PER_METER;
                break;
            case BUCKET:
                width = PhysicsConfig.BUCKET_WIDTH * PhysicsConfig.PIXELS_PER_METER;
                height = PhysicsConfig.BUCKET_HEIGHT * PhysicsConfig.PIXELS_PER_METER;
                break;
            case WIN_ZONE:
            case NO_PLACE_ZONE:
                width = height = PhysicsConfig.ZONE_SIZE * PhysicsConfig.PIXELS_PER_METER;
                break;
        }

        List<Float> size = new java.util.ArrayList<>();
        size.add(width);
        size.add(height);

        return size;
    }
}