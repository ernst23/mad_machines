package mm.service;
import javafx.scene.image.Image;
import mm.model.ItemType;
import mm.service.PathService;

import java.io.InputStream;

public class TextureService {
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
    public static Image getImageOrNull(String fileName) {
        String texturePath = PathService.getInstance().getAssetPath(fileName);
        InputStream stream = TextureService.class.getResourceAsStream(texturePath);
        return stream != null ? new Image(stream) : null;
    }
}
