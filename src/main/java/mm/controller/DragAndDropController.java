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

public class DragAndDropController {
    private double dragStartX;
    private double dragStartY;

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