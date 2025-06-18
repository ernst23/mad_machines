package mm.service;

//Regelt die Pfade der Texturen auf Basis der aktuellen Texturenpack-Nummer
public class PathService {
    private static PathService instance;
    private int currentTexturePackNumber = 1;

    private PathService() {}

    public static PathService getInstance() {
        if (instance == null) {
            instance = new PathService();
        }
        return instance;
    }

    public int getCurrentPackNumber() {
        return currentTexturePackNumber;
    }

    public void switchToNextPack() {
        currentTexturePackNumber = (currentTexturePackNumber % 2) + 1;  // Wechselt zwischen 1-2
    }

    public String getAssetPath(String assetName) {
        return String.format("/assets/TexturePack%d/%s", currentTexturePackNumber, assetName);
    }
}
