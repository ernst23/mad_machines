package mm.view;

import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.image.WritableImage;
import javafx.scene.input.Dragboard;
import mm.config.PhysicsConfig;
import mm.model.ItemType;
import mm.service.TextureService;

import java.util.List;

/**
 * Helper-Klasse für die Erstellung von Drag-Views in Drag-and-Drop-Operationen.
 * Diese Klasse abstrahiert die UI-spezifischen Operationen zur Visualisierung
 * von gezogenen Objekten.
 */
public class DragViewHelper {

    /**
     * Erstellt eine visuelle Darstellung für ein Drag-and-Drop-Objekt.
     *
     * @param db       das Dragboard, auf dem die Drag-View gesetzt werden soll
     * @param itemType der Typ des Elements, für das die Drag-View erstellt werden soll
     */
    public static void createDragView(Dragboard db, ItemType itemType) {
        List<Float> size = PhysicsConfig.getItemSize(itemType);
        Image image = TextureService.getImageOrNull(itemType);

        if (image != null) {
            createImageDragView(db, size, image);
        }
    }

    /**
     * Erstellt eine ImageView-basierte Drag-View mit den angegebenen Dimensionen.
     *
     * @param db    das Dragboard, auf dem die Drag-View gesetzt werden soll
     * @param size  die Größe [Breite, Höhe] für die Drag-View
     * @param image das Bild, das als Drag-View verwendet werden soll
     */
    private static void createImageDragView(Dragboard db, List<Float> size, Image image) {
        ImageView imageView = new ImageView(image);
        imageView.setFitWidth(size.get(0));
        imageView.setFitHeight(size.get(1));

        WritableImage snapshot = imageView.snapshot(null, null);
        db.setDragView(snapshot, snapshot.getWidth() / 2, snapshot.getHeight() / 2);
    }
}