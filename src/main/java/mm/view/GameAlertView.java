package mm.view;

import javafx.scene.control.Alert;
import mm.model.Level;
import mm.model.LevelProgress;
import mm.service.NavigationService;

/**
 * Eine View-Komponente zur Anzeige von spielbezogenen Dialogen und Alerts.
 * Diese Klasse kapselt die Erstellung und Anzeige von verschiedenen Alert-Dialogen,
 * die während des Spiels auftreten können.
 */
public class GameAlertView {

    private NavigationService navigationService;

    /**
     * Erstellt eine neue GameAlertView.
     */
    public GameAlertView() {
    }

    /**
     * Setzt den NavigationService, der für die Navigation nach Schließen
     * bestimmter Dialoge verwendet wird.
     *
     * @param navigationService der zu verwendende NavigationService
     */
    public void setNavigationService(NavigationService navigationService) {
        this.navigationService = navigationService;
    }

    /**
     * Zeigt einen Glückwunsch-Dialog an, wenn ein Level erfolgreich abgeschlossen wurde.
     * Schaltet das nächste Level frei und navigiert zum Menü, wenn der Dialog geschlossen wird.
     *
     * @param currentLevel das aktuelle Level, das abgeschlossen wurde
     */
    public void showWinDialog(Level currentLevel) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Level geschafft!");
        alert.setHeaderText("Glückwunsch!");
        alert.setContentText("Du hast das Level erfolgreich abgeschlossen!");
        LevelProgress.getInstance().unlockNextLevel(currentLevel.getLevelId());
        alert.setOnHidden(event -> {
            if (navigationService != null) {
                navigationService.showMenu();
            }
        });
        alert.showAndWait();
    }

    /**
     * Zeigt einen Dialog an, wenn die Zeit abgelaufen ist.
     */
    public void showTimeoutDialog() {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Zeit abgelaufen");
        alert.setHeaderText("Leider nicht geschafft");
        alert.setContentText("Die Zeit ist abgelaufen. Versuche es noch einmal!");
        alert.showAndWait();
    }

    /**
     * Zeigt einen Dialog an, wenn das Level nicht erfolgreich abgeschlossen wurde.
     */
    public void showFailureDialog() {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Nicht geschafft");
        alert.setHeaderText("Leider nicht gewonnen");
        alert.setContentText("Versuch es noch einmal!");
        alert.showAndWait();
    }
}