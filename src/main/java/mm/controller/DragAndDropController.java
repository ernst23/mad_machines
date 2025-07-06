package mm.controller;

import javafx.scene.control.ListCell;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.image.WritableImage;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.Dragboard;
import javafx.scene.input.TransferMode;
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
     * <p>
     * The implementation includes event handlers for drag detection, visual feedback,
     * drag-over, and drag completion. It allows only mutable physics bodies to be made draggable.
     *
     * @param overlay the TransparentOverlay instance to which drag-and-drop functionality is to be added
     * @param body    the physics body associated with the overlay, determining if it is draggable
     */
    public void makeDraggable(TransparentOverlay overlay, Body body) {
        //make only mutable bodies draggable
        if (!PhysicsFactory.isMutable(body)) {
            return;
        }


        overlay.setOnDragDetected(event -> {
            dragStartX = event.getX();
            dragStartY = event.getY();


            Dragboard db = overlay.startDragAndDrop(TransferMode.MOVE);

            // create Snapshot and set DragView
            ItemType itemType = PhysicsFactory.getItemType(body);
            List<Float> size = PhysicsConfig.getItemSize(itemType);
            Image image = TextureService.getImageOrNull(itemType);
            if (!(image == null)) {
                ImageView imageView = new ImageView(image);
                imageView.setFitWidth(size.get(0));
                imageView.setFitHeight(size.get(1));
                WritableImage snapshot = imageView.snapshot(null, null);
                db.setDragView(snapshot, snapshot.getWidth() / 2, snapshot.getHeight() / 2);
            }

            ClipboardContent content = new ClipboardContent();
            content.putString(itemType.toString());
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

        // Drag-Done-Handler für die Quelle
        overlay.setOnDragDone(event -> {
            if (event.getTransferMode() == TransferMode.MOVE) {
                event.consume();
            }
        });
    }

    /**
     * Configures drag detection and handling for a given {@code ListCell} containing items of type {@code ItemType}.
     * <p>
     * This method sets up the behavior such that when a drag operation is initiated on the cell, the associated
     * item is prepared for dragging. It manages the creation of a {@code Dragboard}, populates it with the
     * item's data, and sets a visual representation for the drag operation using the item's dimensions and
     * associated image.
     *
     * @param cell the {@code ListCell} instance on which drag detection is to be set up, containing items of type {@code ItemType}
     */
    public void setupDragDetection(ListCell<ItemType> cell) {
        cell.setOnDragDetected(event -> {
            if (cell.getItem() == null) return;

            Dragboard db = cell.startDragAndDrop(TransferMode.MOVE);
            ClipboardContent content = new ClipboardContent();
            content.putString(cell.getItem().toString());
            db.setContent(content);

            // Erstelle DragView
            ItemType type = cell.getItem();
            List<Float> size = PhysicsConfig.getItemSize(type);
            Image image = TextureService.getImageOrNull(type);
            if (image != null) {
                ImageView imageView = new ImageView(image);
                imageView.setFitWidth(size.get(0));
                imageView.setFitHeight(size.get(1));
                WritableImage snapshot = imageView.snapshot(null, null);
                db.setDragView(snapshot, snapshot.getWidth() / 2, snapshot.getHeight() / 2);
            }

            event.consume();
        });

    }
}