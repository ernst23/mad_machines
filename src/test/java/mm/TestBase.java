package mm;

import javafx.embed.swing.JFXPanel;
import org.junit.jupiter.api.BeforeAll;

public abstract class TestBase {
    @BeforeAll
    public static void initJfxToolkit() {
        // JFXPanel bringt das JavaFX‐Toolkit in Gang, ohne Fenster zu öffnen
        new JFXPanel();
    }
}