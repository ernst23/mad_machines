package mm.model;

/**
 * The LevelProgress class is a singleton that manages the player's progression
 * through levels in a game. It tracks the currently highest unlocked level
 * and provides methods for unlocking new levels, checking level status, and
 * cheating to unlock all levels.
 */
public class LevelProgress {
    private static LevelProgress instance;
    private int highestUnlockedLevel;
    private static final int MAX_LEVEL = 100;
    private static final int INITIAL_LEVEL = 1;

    /**
     * Constructor for the LevelProgress class.
     * This is a private constructor used to initialize the singleton instance of the class.
     * Sets the highest unlocked level to the initial value of 1.
     * Logs initialization details for debugging purposes.
     */
    private LevelProgress() {
        this.highestUnlockedLevel = INITIAL_LEVEL;
        System.out.println("DEBUG: LevelProgress initialisiert. Startwert: " + highestUnlockedLevel);
    }

    /**
     * Retrieves the singleton instance of the LevelProgress class. If no instance
     * exists, a new one will be created and initialized.
     *
     * @return the singleton instance of LevelProgress
     */
    public static LevelProgress getInstance() {
        if (instance == null) {
            System.out.println("DEBUG: Neue LevelProgress-Instanz wird erstellt");
            instance = new LevelProgress();
        }
        return instance;
    }


    /**
     * Schaltet das nächste Level frei, nur wenn das aktuelle Level
     * direkt unter dem höchsten freigeschalteten Level liegt.
     *
     * @param currentLevel Das gerade gewonnene Level
     * @return true wenn ein neues Level freigeschaltet wurde, false wenn nicht
     */
    public boolean unlockNextLevel(int currentLevel) {
        System.out.println("DEBUG: Versuche Level freizuschalten - Aktuelles Level: " + currentLevel +
                ", Höchstes Level: " + highestUnlockedLevel);

        if (currentLevel == highestUnlockedLevel) {
            highestUnlockedLevel++;
            System.out.println("DEBUG: Neues Level freigeschaltet! Neues höchstes Level: " + highestUnlockedLevel);
            return true;
        } else {
            System.out.println("DEBUG: Level nicht freigeschaltet - Aktuelles Level ist nicht das höchste Level");
            return false;
        }
    }

    /**
     * Schaltet alle Level frei (Cheat-Funktion)
     */
    public void unlockAllLevels() {
        System.out.println("DEBUG: Schalte alle Level frei (Cheat aktiviert)");
        this.highestUnlockedLevel = MAX_LEVEL; // Ein sehr hoher Wert, der alle Level freischaltet
    }

    /**
     * Checks if a specific level is unlocked for the player based on the current
     * highest unlocked level.
     *
     * @param levelNumber the level number that needs to be checked
     * @return true if the specified level is unlocked, false otherwise
     */
    public boolean isLevelUnlocked(int levelNumber) {
        boolean isUnlocked = levelNumber <= highestUnlockedLevel;
        System.out.println("DEBUG: Prüfe Level " + levelNumber + " - Freigeschaltet? " + isUnlocked +
                " (Höchstes Level: " + highestUnlockedLevel + ")");
        return isUnlocked;

    }

    /**
     * Retrieves the highest level unlocked by the player.
     *
     * @return the highest unlocked level as an integer
     */
    public int getHighestUnlockedLevel() {
        return highestUnlockedLevel;
    }
}