package mm.controller;

import javafx.scene.Node;
import javafx.scene.input.*;
import mm.model.physics.PhysicsFactory;
import mm.view.renderer.TransparentOverlay;
import org.jbox2d.dynamics.Body;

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
}