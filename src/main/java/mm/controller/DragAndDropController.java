package mm.controller;

import javafx.scene.Node;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.DataFormat;
import javafx.scene.input.Dragboard;
import javafx.scene.input.TransferMode;
import mm.config.PhysicsConfig;
import mm.model.ItemType;
import mm.model.physics.PhysicsFactory;
import org.jbox2d.dynamics.Body;
import org.jbox2d.common.Vec2;


public class DragAndDropController {
    
    public void makeDraggable(Node node, Body body) {
        if (!PhysicsFactory.isMutable(body)) {
            return; // Nur veränderbare Bodies können verschoben werden
        }


        node.setOnDragDetected(event -> {
            Dragboard db = node.startDragAndDrop(TransferMode.MOVE);
            ClipboardContent content = new ClipboardContent();
            Vec2 position = body.getPosition();
            content.put(DataFormat.PLAIN_TEXT, position.x + "," + position.y);
            db.setContent(content);
            event.consume();
        });

        node.setOnDragOver(event -> {
            event.acceptTransferModes(TransferMode.MOVE);
            event.consume();
        });


        node.setOnDragDropped(event -> {
            float worldX = convertToWorldX(event.getSceneX());
            float worldY = convertToWorldY(event.getSceneY());

            body.setTransform(new Vec2(worldX, worldY), body.getAngle());
            body.setLinearVelocity(new Vec2(0, 0));
            body.setAngularVelocity(0);

            event.setDropCompleted(true);
            event.consume();

        });
    }

    private float convertToWorldX(double screenX) {
        return (float) screenX / PhysicsConfig.PIXELS_PER_METER;
    }

    private float convertToWorldY(double screenY) {
        // Beachten Sie, dass Y-Koordinaten in Box2D von unten nach oben gehen
        return (float) (PhysicsConfig.CANVAS_HEIGHT - screenY) / PhysicsConfig.PIXELS_PER_METER;
    }

}