package mm.controller;

import javafx.scene.Node;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.DataFormat;
import javafx.scene.input.Dragboard;
import javafx.scene.input.TransferMode;
import mm.model.Item;

public class DragAndDropController {
    
    public void makeDraggable(Node node, Item item) {
        node.setOnDragDetected(event -> {
            Dragboard db = node.startDragAndDrop(TransferMode.MOVE);
            ClipboardContent content = new ClipboardContent();
            // Hier können wir die Item-ID oder andere relevante Daten speichern
            content.put(DataFormat.PLAIN_TEXT, item.getId());
            db.setContent(content);
            event.consume();
        });
        
        node.setOnDragOver(event -> {
            if (event.getGestureSource() != node) {
                event.acceptTransferModes(TransferMode.MOVE);
            }
            event.consume();
        });
        
        node.setOnDragDropped(event -> {
            // Hier die neue Position des Items setzen
            double x = event.getSceneX();
            double y = event.getSceneY();
            item.setX((float) x);
            item.setY((float) y);
            // Node-Position aktualisieren
            node.setLayoutX(x);
            node.setLayoutY(y);
            event.setDropCompleted(true);
            event.consume();
        });
    }
}