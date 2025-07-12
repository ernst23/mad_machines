package mm.view;

import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.canvas.Canvas;
import javafx.scene.control.*;
import javafx.scene.input.DragEvent;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Pane;
import javafx.util.Pair;
import javafx.util.StringConverter;
import mm.controller.InventoryController;
import mm.controller.SandboxController;
import mm.model.Item;
import mm.model.ItemType;
import mm.service.NavigationService;

import java.util.List;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * JavaFX-spezifische Implementierung der Sandbox-Ansicht.
 * Erweitert die JavaFXSimulationView und fügt Sandbox-spezifische UI-Elemente hinzu.
 */
public class JavaFXSandboxView extends JavaFXSimulationView implements InventoryView {
    @FXML
    private Button saveButton;
    @FXML
    private Button loadButton;
    @FXML
    private ListView<ItemType> itemTypeList;
    @FXML
    private Canvas simulationCanvas;
    @FXML
    private Pane dragLayer;
    @FXML
    private Button simulateButton;
    @FXML
    private Button resetButton;
    @FXML
    private Button backButton;
    @FXML
    private Button undoButton;
    @FXML
    private Button redoButton;
    @FXML
    private ToggleButton deletionModeToggle;
    @FXML
    private Button setTargetButton;


    private SandboxController sandboxController;

    /**
     * Initialisiert die Ansicht und erstellt den SandboxController.
     */
    @FXML
    public void initialize() {
        sandboxController = new SandboxController();

        // 1) Simulation-View injizieren
        setController(sandboxController);
        sandboxController.setView(this);

        // 2) Inventory-View injizieren
        sandboxController.setInventoryView(this);

        // 3) Übergebe die UI-Elemente an den Controller
        sandboxController.setSimulateButton(simulateButton);
        sandboxController.setSimulationCanvas(simulationCanvas);
        sandboxController.setDragLayer(dragLayer);

        // 4) Button-Handler
        saveButton.setOnAction(e -> sandboxController.onSaveButtonClicked());
        loadButton.setOnAction(e -> sandboxController.onLoadButtonClicked());
        setTargetButton.setOnAction(e -> sandboxController.onSetTargetButtonClicked());

        // 5) Controller initialisieren
        sandboxController.initialize();
    }


    /**
     * Setzt den NavigationService für diese View.
     *
     * @param navigationService Der zu verwendende NavigationService
     */
    public void setNavigationService(NavigationService navigationService) {
        if (sandboxController != null) {
            sandboxController.setNavigationService(navigationService);
        }
    }

    /**
     * Dialog zum Speichern eines Levels mit Name und Beschreibung.
     */
    public void showSaveLevelDialog(BiConsumer<String, String> callback) {
        Dialog<Pair<String, String>> dialog = new Dialog<>();
        dialog.setTitle("Level speichern");
        dialog.setHeaderText("Geben Sie Name und Beschreibung für das Level ein:");

        ButtonType saveType = new ButtonType("Speichern", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveType, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20, 150, 10, 10));

        TextField nameField = new TextField();
        nameField.setPromptText("Name");
        TextArea descArea = new TextArea();
        descArea.setPromptText("Beschreibung");
        descArea.setPrefRowCount(3);

        grid.add(new Label("Name:"), 0, 0);
        grid.add(nameField, 1, 0);
        grid.add(new Label("Beschreibung:"), 0, 1);
        grid.add(descArea, 1, 1);

        dialog.getDialogPane().setContent(grid);

        // "Speichern"-Button nur aktiv, wenn Name nicht leer ist
        Node saveBtn = dialog.getDialogPane().lookupButton(saveType);
        saveBtn.setDisable(true);
        nameField.textProperty().addListener((obs, old, neu) ->
                saveBtn.setDisable(neu.trim().isEmpty())
        );

        dialog.setResultConverter(bt -> {
            if (bt == saveType) {
                return new Pair<>(nameField.getText().trim(), descArea.getText().trim());
            }
            return null;
        });

        dialog.showAndWait().ifPresent(pair ->
                callback.accept(pair.getKey(), pair.getValue())
        );
    }

    public void showLoadLevelDialog(List<String> availableLevels, Consumer<String> callback) {
        if (availableLevels.isEmpty()) {
            showErrorMessage("Keine Level zum Laden verfügbar.");
            return;
        }

        ChoiceDialog<String> dialog = new ChoiceDialog<>(availableLevels.get(0), availableLevels);
        dialog.setTitle("Level laden");
        dialog.setHeaderText("Wählen Sie ein Level zum Laden:");
        dialog.setContentText("Level:");

        Optional<String> result = dialog.showAndWait();
        if (result.isPresent()) {
            callback.accept(result.get());
        }
    }

    public void showTargetSelectionDialog(List<Item> winZones, List<Item> potentialTargets, BiConsumer<String, String> callback) {
        if (winZones.isEmpty()) {
            showErrorMessage("Keine WIN_ZONEs gefunden. Platzieren Sie zuerst eine WIN_ZONE.");
            return;
        }

        if (potentialTargets.isEmpty()) {
            showErrorMessage("Keine möglichen Ziele gefunden. Platzieren Sie zuerst Objekte, die als Ziel dienen können.");
            return;
        }

        // Erstelle einen benutzerdefinierten Dialog
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("WIN_ZONE Target setzen");
        dialog.setHeaderText("Wählen Sie eine WIN_ZONE und ein Zielobjekt aus:");

        // Erstelle das Layout
        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20, 150, 10, 10));

        // ComboBox für WIN_ZONEs
        ComboBox<Item> winZoneComboBox = new ComboBox<>();
        winZoneComboBox.getItems().addAll(winZones);
        winZoneComboBox.setConverter(new StringConverter<Item>() {

            public String toString(Item item) {
                if (item == null) return "";
                return String.format("WIN_ZONE (%.1f, %.1f) - ID: %s",
                        item.getX(), item.getY(),
                        item.getId() != null ? item.getId() : "unbekannt");
            }


            public Item fromString(String string) {
                return null;
            }
        });
        winZoneComboBox.getSelectionModel().selectFirst();

        // ComboBox für Zielobjekte
        ComboBox<Item> targetComboBox = new ComboBox<>();
        targetComboBox.getItems().addAll(potentialTargets);
        targetComboBox.setConverter(new StringConverter<Item>() {

            public String toString(Item item) {
                if (item == null) return "";
                return String.format("%s (%.1f, %.1f) - ID: %s",
                        item.getType().toString(), item.getX(), item.getY(),
                        item.getId() != null ? item.getId() : "unbekannt");
            }


            public Item fromString(String string) {
                return null;
            }
        });
        targetComboBox.getSelectionModel().selectFirst();

        // Labels und Controls zum Grid hinzufügen
        grid.add(new Label("WIN_ZONE:"), 0, 0);
        grid.add(winZoneComboBox, 1, 0);
        grid.add(new Label("Zielobjekt:"), 0, 1);
        grid.add(targetComboBox, 1, 1);

        // Info-Label
        Label infoLabel = new Label("Es ist gewonnen, wenn das Objekt am Ende der Simulation in der Ziel-WIN_ZONE liegt. .");
        infoLabel.setStyle("-fx-font-size: 10px; -fx-text-fill: gray;");
        grid.add(infoLabel, 0, 2, 2, 1);

        dialog.getDialogPane().setContent(grid);

        // Buttons
        ButtonType okButton = new ButtonType("Setzen", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelButton = new ButtonType("Abbrechen", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().addAll(okButton, cancelButton);

        // Validierung
        Node okButtonNode = dialog.getDialogPane().lookupButton(okButton);
        okButtonNode.setDisable(true);

        // Enable/Disable OK button basierend auf Auswahl
        Runnable validation = () -> {
            boolean hasWinZone = winZoneComboBox.getSelectionModel().getSelectedItem() != null;
            boolean hasTarget = targetComboBox.getSelectionModel().getSelectedItem() != null;
            okButtonNode.setDisable(!(hasWinZone && hasTarget));
        };

        winZoneComboBox.getSelectionModel().selectedItemProperty().addListener((obs, old, newVal) -> validation.run());
        targetComboBox.getSelectionModel().selectedItemProperty().addListener((obs, old, newVal) -> validation.run());

        // Initial validation
        validation.run();

        // Dialog anzeigen und Ergebnis verarbeiten
        Optional<ButtonType> result = dialog.showAndWait();
        if (result.isPresent() && result.get() == okButton) {
            Item selectedWinZone = winZoneComboBox.getSelectionModel().getSelectedItem();
            Item selectedTarget = targetComboBox.getSelectionModel().getSelectedItem();

            if (selectedWinZone != null && selectedTarget != null) {
                String winZoneId = selectedWinZone.getId();
                String targetId = selectedTarget.getId();

                // Bestätigungsnachricht
                Alert confirmation = new Alert(Alert.AlertType.INFORMATION);
                confirmation.setTitle("Target gesetzt");
                confirmation.setHeaderText("WIN_ZONE Target erfolgreich gesetzt!");
                confirmation.setContentText(String.format(
                        "WIN_ZONE %s ist jetzt mit %s %s verknüpft.",
                        winZoneId != null ? winZoneId : "unbekannt",
                        selectedTarget.getType().toString(),
                        targetId != null ? targetId : "unbekannt"
                ));
                confirmation.showAndWait();

                // Callback aufrufen
                callback.accept(winZoneId, targetId);
            }
        }
    }

    public void showErrorMessage(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Fehler");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }


    @Override
    public void handleCanvasClick(MouseEvent e) {
        if (sandboxController != null) {
            sandboxController.handleCanvasClick(e);
        }
    }

    @Override
    public void handleDragOver(DragEvent event) {
        if (sandboxController != null) {
            sandboxController.handleDragOver(event);
        }
    }

    @Override
    public void handleDragDropped(DragEvent event) {
        if (sandboxController != null) {
            sandboxController.handleDragDropped(event);
        }
    }

    @Override
    public void updateItemAmount(ItemType itemType, int amount) {
        // Aktualisiere die Anzeige für das Item im itemTypeList
        itemTypeList.refresh();
    }

    @Override
    public void setAmountEditable(boolean editable) {
        // Im Sandbox-Modus immer editierbar
        // Hier könnten wir eine Flag setzen, die bei der Cell-Factory verwendet wird
    }

    @Override
    public void clearItems() {
        itemTypeList.getItems().clear();
    }

    @Override
    public void addItem(ItemType itemType) {
        itemTypeList.getItems().add(itemType);
    }

    @Override
    public void setCellFactory(ItemTypeCellFactory cellFactory) {
        itemTypeList.setCellFactory(cellFactory);
    }

    @Override
    public void refreshDisplay() {
        itemTypeList.refresh();
    }

    @Override
    public ItemType getSelectedItemType() {
        return itemTypeList.getSelectionModel().getSelectedItem();
    }

    @Override
    public void setOnSelectionChangedListener(InventoryController.OnSelectionChangedListener listener) {
        itemTypeList.getSelectionModel().selectedItemProperty().addListener(
                (observable, oldValue, newValue) -> {
                    if (listener != null) {
                        listener.onSelectionChanged(newValue);
                    }
                }
        );
    }

    public void showSuccessMessage(String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Erfolgreich");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

}
