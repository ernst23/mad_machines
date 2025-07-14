package mm.service;

/**
 * The PathService class is a singleton that provides utility functions related to
 * texture pack management and asset path generation in an application.
 */
public class PathService {
    private static PathService instance;
    private int currentTexturePackNumber = 1;

    private PathService() {
    }

    /**
     * Provides the singleton instance of the PathService class.
     * If the instance is not already created, it initializes the instance.
     *
     * @return the single instance of PathService
     */
    public static PathService getInstance() {
        if (instance == null) {
            instance = new PathService();
        }
        return instance;
    }

    /**
     * Retrieves the current texture pack number being used by the application.
     *
     * @return the current texture pack number as an integer
     */
    public int getCurrentPackNumber() {
        return currentTexturePackNumber;
    }

    /**
     * Switches the current texture pack to the next available texture pack.
     * This method toggles between two predefined texture packs by incrementing
     * the current texture pack number and wrapping it around between 1 and 2.
     * After calling this method, the texture pack number will alternate
     * between 1 and 2 based on its previous state.
     */
    public void switchToNextPack() {
        currentTexturePackNumber = (currentTexturePackNumber % 2) + 1;  // Wechselt zwischen 1-2
    }

    /**
     * Generates the file path for a given asset based on the current texture pack number.
     * The asset path is formatted to include the texture pack number and the asset name.
     *
     * @param assetName the name of the asset for which the file path is to be generated
     * @return the full file path of the asset including the texture pack directory
     */
    public String getAssetPath(String assetName) {
        return String.format("/assets/TexturePack%d/%s", currentTexturePackNumber, assetName);
    }

    /**
     * Resets the current texture pack number to its initial default value.
     * This method restores the state of the `currentTexturePackNumber` field to `1`.
     * It is useful for reinitializing the texture pack settings to their default configuration.
     */
    public void reset() {
        currentTexturePackNumber = 1; // Initialwert zurücksetzen
    }

}
