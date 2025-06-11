package mm.model;

/**
 * Verwaltet den Fortschritt der freigeschalteten Level während der Programmlaufzeit.
 */
public class LevelProgress {
    private static LevelProgress instance;
    private int highestUnlockedLevel;

    private LevelProgress() {
        this.highestUnlockedLevel = 1;
        System.out.println("DEBUG: LevelProgress initialisiert. Startwert: " + highestUnlockedLevel);
    }

    public static LevelProgress getInstance() {
        if (instance == null) {
            System.out.println("DEBUG: Neue LevelProgress-Instanz wird erstellt");
            instance = new LevelProgress();
        }
        return instance;
    }

    public boolean isLevelUnlocked(int levelNumber) {
        boolean isUnlocked = levelNumber <= highestUnlockedLevel;
        System.out.println("DEBUG: Prüfe Level " + levelNumber + " - Freigeschaltet? " + isUnlocked +
                " (Höchstes Level: " + highestUnlockedLevel + ")");
        return isUnlocked;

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


    public int getHighestUnlockedLevel() {
        return highestUnlockedLevel;
    }
}