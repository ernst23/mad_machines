package mm.service;
import javafx.scene.image.Image;
import mm.model.ItemType;
import mm.service.PathService;

import java.io.InputStream;

/**
 * The TextureService class provides utility methods for retrieving images used in
 * the application. It allows loading of textures or images for both predefined
 * item types and custom file names, supporting the dynamic retrieval
 * based on the current texture pack.
 */
public class TextureService {
    /**
     * Retrieves an image associated with the specified item type. The method attempts
     * to load the image from the current texture pack using the item's type name
     * concatenated with the `.png` file extension. If the image is not found,
     * this method returns null.
     *
     * @param itemType the type of the item for which the image is to be retrieved
     * @return the Image object if successfully loaded; otherwise, returns null
     */
    public static Image getImageOrNull(ItemType itemType) {
        // Hole die Bild-Dateiname (z.B. "TENNIS_BALL.png")
        String imageFileName = itemType.name() + ".png";

        // Versuche, den InputStream aus dem aktuellen TexturePack Pfad zu bekommen
        // Hier musst du ggf. den ThemeService nutzen, um den Pfad zum TexturePack zu bekommen
        String texturePath = PathService.getInstance().getAssetPath(imageFileName);

        InputStream stream = TextureService.class.getResourceAsStream(texturePath);

        if (stream != null) {
            return new Image(stream);
        } else {
            // Bild nicht gefunden → null zurückgeben
            return null;
        }
    }

    // Neue Methode – Hintergründe (z.B. "LevelBackground.png")
    // TO-DO Eventuell Startscreen und Levelübersicht auch über diese Methode laufen lassen

    /**
     * Attempts to retrieve an image from the specified file name. The method constructs the
     * file path using the current texture pack, retrieves the file as a stream, and loads
     * it as an Image object. If the file is not found or cannot be loaded, the method
     * returns null.
     *
     * @param fileName the name of the file for which the image is to be retrieved
     * @return the Image object if successfully loaded; otherwise, returns null
     */
    public static Image getImageOrNull(String fileName) {
        String texturePath = PathService.getInstance().getAssetPath(fileName);
        InputStream stream = TextureService.class.getResourceAsStream(texturePath);
        return stream != null ? new Image(stream) : null;
    }
}
