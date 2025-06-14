package mm.service;

//Zum Wechseln der Texturen in der Applikation
public class ThemeService {
    private static ThemeService instance;
    private int currentTexturePackNumber = 1;

    private ThemeService() {}

    public static ThemeService getInstance() {
        if (instance == null) {
            instance = new ThemeService();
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
