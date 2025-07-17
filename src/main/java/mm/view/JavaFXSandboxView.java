/*  JavaFXSandboxView.java  */
package mm.view;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.ObjectWriter;
import com.fasterxml.jackson.databind.module.SimpleModule;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.input.DragEvent;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.GridPane;
import javafx.util.Pair;
import javafx.util.StringConverter;
import mm.config.PhysicsConfig;
import mm.controller.SandboxController;
import mm.model.Item;
import mm.model.ItemType;
import mm.model.Level;
import mm.service.LevelDeserializer;

import java.io.IOException;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * JavaFX-Implementierung der Sandbox-View.
 * <p>
 * Diese Klasse ist relativ umfangreich, weil sie zahlreiche FXML-Controls hält,
 * User-Interaktionen entgegennimmt, Dialoge anzeigt und JSON-Import/-Export
 * des aktuellen Levels ermöglicht. PMD-meldepflichtige Breite ist bei FXML-Views
 * üblich; wir unterdrücken daher einige PMD-Regeln (siehe {@link SuppressWarnings}).
 */
@SuppressWarnings({
        "PMD.TooManyMethods",
        "PMD.TooManyFields"
})
public class JavaFXSandboxView extends AbstractJavaFXInventoryView {

    /* ---------- FXML-Controls ---------- */
    @FXML
    private Button saveButton;
    @FXML
    private Button loadButton;
    @FXML
    private Button setTargetButton;
    @FXML
    protected ListView<ItemType> itemTypeList;
    @FXML
    private TextArea jsonEditor;

    private SandboxController sandboxController;
    @FXML
    private TextArea statusLabel; // Für Fehlerausgaben

    private final ObjectMapper mapper = new ObjectMapper();
    private final SimpleModule module = new SimpleModule();
    private Boolean isSyncing = false;
    private Boolean error = false;
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
    private final AtomicReference<ScheduledFuture<?>> futureRef = new AtomicReference<>();

    /**
     * Platzhalter-Text für Fälle ohne ID.
     */
    private final String unbekannt = "unbekannt";

    /* ---------- Init ---------- */

    /**
     * Initialisiert Controller & View-Interaktionen und richtet Listener für den JSON-Editor ein.
     */
    @FXML
    public void initialize() {
        sandboxController = new SandboxController();

        setController(sandboxController);          // Simulation-Teil
        sandboxController.setView(this);           // Sandbox-eigene View
        sandboxController.setInventoryView(this);  // Inventory-Teil

        // erste Version an JSON ausgeben
        updateJsonEditor();

        saveButton.setOnAction(e -> sandboxController.onSaveButtonClicked());
        loadButton.setOnAction(e -> sandboxController.onLoadButtonClicked());
        setTargetButton.setOnAction(e -> sandboxController.onSetTargetButtonClicked());

        jsonEditor.textProperty().addListener((obs, oldText, newText) -> {
            if (isSyncing) return;

            // Cancel previously scheduled update
            ScheduledFuture<?> oldFuture = futureRef.getAndSet(null);
            if (oldFuture != null) oldFuture.cancel(false);

            isSyncing = true;
            // Schedule a new update in 1s
            ScheduledFuture<?> future = scheduler.schedule(() -> {
                Platform.runLater(() -> {
                    try {
                        updateLevel();
                        if (!error) {
                            statusLabel.setText("Level aktualisiert!");
                        }
                    } catch (Exception ex) {
                        statusLabel.setText("Fehler beim Parsen: " + ex.getMessage());
                    } finally {
                        isSyncing = false;
                    }
                });
            }, 1000, TimeUnit.MILLISECONDS);
            futureRef.set(future);
        });

        sandboxController.initialize();
    }

    private void updateLevel() throws Exception {
        error = false;
        String jsonText = jsonEditor.getText();

        // 1) JSON parsen
        Level parsed = parseJsonToLevel(jsonText);
        if (parsed == null) {
            statusLabel.setText("Fehler beim Parsen des JSON");
            return;
        }

        // 2) Metadaten übernehmen
        Level curr = sandboxController.getCurrentLevel();
        curr.setLevelName(parsed.getLevelName());
        curr.setLevelDescription(parsed.getLevelDescription());
        curr.setLevelId(parsed.getLevelId());

        // 3) Alte Items aus dem Level-Model entfernen
        curr.getItems().clear();

        // 4) Welt zurücksetzen (Physics & Overlays)
        sandboxController.resetSimulation();

        // 5) Items aus dem JSON in die Physics-Welt + ins Level-Model packen
        double worldW = getSimulationCanvas().getWidth() / PhysicsConfig.PIXELS_PER_METER;
        double worldH = getSimulationCanvas().getHeight() / PhysicsConfig.PIXELS_PER_METER;
        for (Item it : parsed.getItems()) {
            if (!isInsideCanvasWorld(it.getX(), it.getY())) {
                statusLabel.setText(
                        "❌ Ungültige Koordinate im JSON: "
                                + (it.getId() != null ? it.getId() : "ohne ID")
                                + " (x=" + it.getX() + ", y=" + it.getY() + ").\n"
                                + "Erlaubt: 0 ≤ x ≤ " + String.format("%.2f", worldW)
                                + " | 0 ≤ y ≤ " + String.format("%.2f", worldH)
                                + "  (Einheit: Welt-Meter; y=0 ist unten)."
                );
                error = true;
                return;
            }
        }

        sandboxController.resetSimulation();  // nach Validation

        for (Item item : parsed.getItems()) {
            sandboxController.redoPhysicsItem(
                    item.getX(),     // Welt-Meter
                    item.getY(),     // Welt-Meter
                    item.getAngle(),
                    item.getType(),
                    item.getId(),
                    true
            );
            curr.addItem(item);
        }

        if (error) return;

        // 6) Inventory‑Mengen übernehmen
        curr.getAllowedItems().clear();
        for (Item inv : parsed.getAllowedItems()) {
            inv.setIsMutable(true);      // Sandbox‑Mode
            curr.getAllowedItems().add(inv);
            sandboxController.updateAllowedItemAmount(inv.getType(), inv.getAmount());
        }

        statusLabel.setText("Level aktualisiert!");
    }

    @Override
    public void updateJsonEditor() {
        if (isSyncing) return;

        isSyncing = true;
        Platform.runLater(() -> {
            try {
                jsonEditor.setText(formatJson(parseLevelToJson()));
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
            isSyncing = false;
        });
    }

    /**
     * Forces an immediate refresh of the JSON editor contents from the current level model,
     * bypassing the debounced update used in {@link #updateJsonEditor()}.
     * Any serialization error is reported in {@link #statusLabel}.
     */
    public void forceUpdateJsonEditor() {
        Platform.runLater(() -> {
            try {
                jsonEditor.setText(formatJson(parseLevelToJson()));
                statusLabel.setText("Level aktualisiert!");
            } catch (Exception e) {
                statusLabel.setText("Fehler bei der JSON-Konvertierung: " + e.getMessage());
            } finally {
                isSyncing = false;
            }
        });
    }

    /**
     * Pretty‑formats the given raw JSON string using Jackson's default pretty printer.
     *
     * @param rawJson raw JSON text
     * @return formatted (indented) JSON
     * @throws Exception if the JSON cannot be parsed
     */
    public String formatJson(String rawJson) throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        JsonNode tree = mapper.readTree(rawJson);
        ObjectWriter writer = mapper.writerWithDefaultPrettyPrinter();
        return writer.writeValueAsString(tree);
    }

    /**
     * Serializes the current game level into a JSON-formatted string.
     * <p>
     * This method creates a copy of the current level, preserving properties such as
     * the level name, description, and ID. It uses a Jackson object mapper to convert
     * the copied level into a JSON string with pretty formatting. If the JSON
     * serialization process encounters an error, an error message is logged and
     * displayed in the status label. The method returns a fallback empty JSON object
     * ("{}") in case of errors.
     *
     * @return a JSON-formatted string representing the current game level. Returns an empty JSON object ("{}") if a serialization error occurs.
     */
    private String parseLevelToJson() {
        try {
            Level orig = sandboxController.getCurrentLevel();
            Level levelToSave = sandboxController.createCurrentLevel(orig.getLevelName());
            levelToSave.setLevelDescription(orig.getLevelDescription());
            levelToSave.setLevelId(orig.getLevelId());

            return mapper.writerWithDefaultPrettyPrinter()
                    .writeValueAsString(levelToSave);
        } catch (JsonProcessingException e) {
            e.printStackTrace();
            statusLabel.setText("Fehler bei der JSON-Konvertierung: " + e.getMessage());
            return "{}";
        }
    }

    /**
     * Parses the given JSON text into a {@code Level} object. If necessary, registers
     * a custom deserializer for the {@code Level} class before performing the conversion.
     *
     * @param jsonText the JSON string representing a {@code Level} object
     * @return the parsed {@code Level} object
     * @throws IOException if an error occurs while reading or parsing the JSON
     */
    private Level parseJsonToLevel(String jsonText) throws IOException {
        if (!mapper.getRegisteredModuleIds().contains(module.getModuleName())) {
            module.addDeserializer(Level.class, new LevelDeserializer());
            mapper.registerModule(module);
        }
        return mapper.readValue(jsonText, Level.class);
    }

    /* ---------- Navigation ---------- */

    /**
     * Sets the {@link NavigationService} instance for this view.
     * Delegates the activation of the navigation service to the
     * {@code sandboxController} if it is not null.
     *
     * @param navigationService the instance of {@code NavigationService} to be set
     */
    public void setNavigationService(NavigationService navigationService) {
        if (sandboxController != null) {
            sandboxController.setNavigationService(navigationService);
        }
    }

    /**
     * Delegates the handling of a canvas click event to the associated
     * sandbox controller, if available.
     *
     * @param e the MouseEvent representing the canvas click, including
     *          its location and the button used
     */
    @Override
    public void handleCanvasClick(MouseEvent e) {
        if (sandboxController != null) sandboxController.handleCanvasClick(e);
    }

    /**
     * Handles the drag-over event within the application view. Delegates the event
     * handling to the {@code sandboxController}, if it is available.
     *
     * @param event the DragEvent containing information about the drag action,
     *              such as the position of the cursor and any available transfer modes
     */
    @Override
    public void handleDragOver(DragEvent event) {
        if (sandboxController != null) sandboxController.handleDragOver(event);
    }

    /**
     * Handles the drag-and-drop event when an object is dropped within the view.
     * Delegates the handling of the event to the sandboxController, if it is available.
     *
     * @param event the DragEvent representing the drop action, including its source,
     *              target, and associated data.
     */
    @Override
    public void handleDragDropped(DragEvent event) {
        if (sandboxController != null) sandboxController.handleDragDropped(event);
    }

    /**
     * Sets the editability status for the amount field in the view. In sandbox mode,
     * the field will always remain editable regardless of the provided parameter.
     * This setting may trigger further updates in the cell factory if applicable.
     *
     * @param editable a boolean value indicating whether the amount field should be editable
     */
    /* ---------- Überschreibungen ---------- */
    @Override
    public void setAmountEditable(boolean editable) {
        // Im Sandbox-Modus immer editierbar – ggf. an CellFactory weiterleiten
    }

    /**
     * Displays a dialog to save the current level with a name and description.
     * This method opens a GUI dialog where the user can provide a name and description
     * for the level. The provided inputs are passed to the specified callback function
     * upon confirmation.
     *
     * @param callback a BiConsumer function that accepts two strings:
     *                 the level name and the level description, provided by the user.
     */
    @Override
    public void showSaveLevelDialog(BiConsumer<String, String> callback) {
        Level curr = sandboxController.getCurrentLevel();
        String defaultName = curr != null ? curr.getLevelName() : "";
        String defaultDesc = curr != null ? curr.getLevelDescription() : "";

        Dialog<Pair<String, String>> dialog = new Dialog<>();
        dialog.setTitle("Level speichern");
        dialog.setHeaderText("Geben Sie Name und Beschreibung für das Level ein:");

        ButtonType saveType = new ButtonType("Speichern", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveType, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20, 150, 10, 10));

        TextField nameField = new TextField(defaultName);
        nameField.setPromptText("Name");
        TextArea descArea = new TextArea(defaultDesc);
        descArea.setPromptText("Beschreibung");
        descArea.setPrefRowCount(3);

        grid.add(new Label("Name:"), 0, 0);
        grid.add(nameField, 1, 0);
        grid.add(new Label("Beschreibung:"), 0, 1);
        grid.add(descArea, 1, 1);

        dialog.getDialogPane().setContent(grid);

        Node saveBtn = dialog.getDialogPane().lookupButton(saveType);
        saveBtn.setDisable(nameField.getText().trim().isEmpty());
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

    /**
     * Displays a dialog that allows the user to select a level to load from a list of available levels.
     * If the level is selected, its name is passed to the provided callback function.
     * If no levels are available, an error message is displayed and the dialog will not open.
     *
     * @param availableLevels a list of level names available for selection. It must not be empty.
     * @param callback        a callback function to be executed after a level is selected.
     *                        The selected level name is passed as an argument to this function.
     */
    @Override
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
        result.ifPresent(callback::accept);
    }

    /**
     * Kurze Fassade: validiert Eingaben, zeigt den Dialog (intern) und ruft bei Erfolg den Callback.
     * (PMD-NCSS-optimiert; Großteil des Codes in private Hilfsmethoden ausgelagert.)
     */
    @Override
    public void showTargetSelectionDialog(List<Item> winZones,
                                          List<Item> potentialTargets,
                                          BiConsumer<String, String> callback) {
        if (winZones == null || winZones.isEmpty()) {
            showErrorMessage("Keine WIN_ZONEs gefunden. Platzieren Sie zuerst eine WIN_ZONE.");
            return;
        }
        if (potentialTargets == null || potentialTargets.isEmpty()) {
            showErrorMessage("Keine möglichen Ziele gefunden. Platzieren Sie zuerst Objekte, die als Ziel dienen können.");
            return;
        }

        TargetSelection sel = showTargetSelectionDialogInternal(winZones, potentialTargets);
        if (sel != null) {
            callback.accept(sel.winZoneId, sel.targetId);
        }
    }

    // ---------------------------------------------------------------------
    // Dialog-Helfer: Ziel für WIN_ZONE setzen (aus PMD-größerer Methode ausgelagert)
    // ---------------------------------------------------------------------

    /**
     * Represents a selection of a "Win Zone" and a target within the context
     * of operations executed in the {@code JavaFXSandboxView}.
     * <p>
     * This class is a static nested class used internally to encapsulate
     * the selected "Win Zone" ID and target ID when performing target selection
     * processes. Both IDs are immutable once the instance is created.
     * <p>
     * Instances of this class are created as a result of user interactions
     * with selection dialogs or other UI controls in the view.
     * <p>
     * Fields:
     * - winZoneId: The unique identifier of the selected "Win Zone".
     * - targetId: The unique identifier of the selected target.
     * <p>
     * Usage:
     * Provides a structured response for methods that allow selecting
     * a "Win Zone" and target pair, ensuring the selected IDs are managed
     * together as a single object.
     */
    private static final class TargetSelection {
        final String winZoneId;
        final String targetId;

        TargetSelection(String winZoneId, String targetId) {
            this.winZoneId = winZoneId;
            this.targetId = targetId;
        }
    }

    /**
     * Displays a dialog allowing the user to select a "Win Zone" and a target object,
     * and returns the selected combination if confirmed. If the operation is canceled
     * or invalid, null will be returned. This internal method is used to manage the
     * dialog logic and presentation.
     *
     * @param winZones         a list of possible "Win Zone" items for the user to choose from
     * @param potentialTargets a list of potential target items to be linked to a "Win Zone"
     * @return a {@code TargetSelection} containing the selected "Win Zone" ID and target ID,
     * or {@code null} if the operation was canceled or no valid selection was made
     */
    @SuppressWarnings("PMD.NcssCount") // lässt sich kaum sinnvoll aufteilen
    private TargetSelection showTargetSelectionDialogInternal(List<Item> winZones,
                                                              List<Item> potentialTargets) {

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("WIN_ZONE Target setzen");
        dialog.setHeaderText("Wählen Sie eine WIN_ZONE und ein Zielobjekt aus:");

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20, 150, 10, 10));

        ComboBox<Item> winZoneCombo = createWinZoneCombo(winZones);
        ComboBox<Item> targetCombo = createTargetCombo(potentialTargets);

        grid.add(new Label("WIN_ZONE:"), 0, 0);
        grid.add(winZoneCombo, 1, 0);
        grid.add(new Label("Zielobjekt:"), 0, 1);
        grid.add(targetCombo, 1, 1);

        Label infoLabel = new Label("Es ist gewonnen, wenn das Objekt am Ende der Simulation in der Ziel-WIN_ZONE liegt.");
        infoLabel.setStyle("-fx-font-size: 10px; -fx-text-fill: gray;");
        grid.add(infoLabel, 0, 2, 2, 1);

        dialog.getDialogPane().setContent(grid);

        ButtonType okType = new ButtonType("Setzen", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelType = new ButtonType("Abbrechen", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().addAll(okType, cancelType);

        Node okBtn = dialog.getDialogPane().lookupButton(okType);
        okBtn.setDisable(true);

        Runnable validate = () -> {
            boolean hasWinZone = winZoneCombo.getSelectionModel().getSelectedItem() != null;
            boolean hasTarget = targetCombo.getSelectionModel().getSelectedItem() != null;
            okBtn.setDisable(!(hasWinZone && hasTarget));
        };
        winZoneCombo.getSelectionModel().selectedItemProperty().addListener((o, ov, nv) -> validate.run());
        targetCombo.getSelectionModel().selectedItemProperty().addListener((o, ov, nv) -> validate.run());
        validate.run();

        ButtonType res = dialog.showAndWait().orElse(cancelType);
        if (res != okType) {
            return null;
        }

        Item selectedWin = winZoneCombo.getSelectionModel().getSelectedItem();
        Item selectedTgt = targetCombo.getSelectionModel().getSelectedItem();
        if (selectedWin == null || selectedTgt == null) {
            return null;
        }

        Alert confirmation = new Alert(Alert.AlertType.INFORMATION);
        confirmation.setTitle("Target gesetzt");
        confirmation.setHeaderText("WIN_ZONE Target erfolgreich gesetzt!");
        confirmation.setContentText(String.format(
                "WIN_ZONE %s ist jetzt mit %s %s verknüpft.",
                selectedWin.getId() != null ? selectedWin.getId() : unbekannt,
                selectedTgt.getType(),
                selectedTgt.getId() != null ? selectedTgt.getId() : unbekannt
        ));
        confirmation.showAndWait();

        return new TargetSelection(selectedWin.getId(), selectedTgt.getId());
    }

    /**
     * Creates a ComboBox component for selecting a "Win Zone" from a list of available options.
     * The ComboBox is populated with the given list of items and includes a custom string converter
     * for formatting the displayed representation of each item.
     *
     * @param winZones the list of "Win Zone" items to populate the ComboBox
     * @return a ComboBox populated with the provided "Win Zone" items
     */
    private ComboBox<Item> createWinZoneCombo(List<Item> winZones) {
        ComboBox<Item> cb = new ComboBox<>();
        cb.getItems().addAll(winZones);
        cb.setConverter(new StringConverter<>() {
            @Override
            public String toString(Item item) {
                if (item == null) return "";
                return String.format("WIN_ZONE (%.1f, %.1f) - ID: %s",
                        item.getX(), item.getY(),
                        item.getId() != null ? item.getId() : unbekannt);
            }

            @Override
            public Item fromString(String string) {
                return null;
            }
        });
        cb.getSelectionModel().selectFirst();
        return cb;
    }

    /**
     * Creates a ComboBox component for selecting a target from a given list of potential
     * targets. The ComboBox includes a custom string converter for formatting the displayed
     * representation of each item and selects the first item by default.
     *
     * @param potentialTargets the list of potential target items to populate the ComboBox
     * @return a ComboBox populated with the provided potential target items
     */
    private ComboBox<Item> createTargetCombo(List<Item> potentialTargets) {
        ComboBox<Item> cb = new ComboBox<>();
        cb.getItems().addAll(potentialTargets);
        cb.setConverter(new StringConverter<>() {
            @Override
            public String toString(Item item) {
                if (item == null) return "";
                return String.format("%s (%.1f, %.1f) - ID: %s",
                        item.getType(),
                        item.getX(), item.getY(),
                        item.getId() != null ? item.getId() : unbekannt);
            }

            @Override
            public Item fromString(String string) {
                return null;
            }
        });
        cb.getSelectionModel().selectFirst();
        return cb;
    }

    /**
     * Displays an error message to the user in a modal dialog box.
     * The dialog has an "Error" alert type and remains modal until confirmed.
     *
     * @param message the error message to be displayed in the dialog
     */
    @Override
    public void showErrorMessage(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Fehler");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    /**
     * Initializes the allowed items list with the given list of items.
     *
     * @param items the list of {@code Item} objects to be set as the allowed items
     */
    @Override
    public void initializeAllowedItemsList(List<Item> items) {
        // Sandbox: Inventory-Liste wird im Controller verwaltet; FXML-Binding optional.
    }

    /**
     * Displays a success message in a dialog box to the user.
     * The dialog has an "Information" alert type and remains modal until confirmed.
     *
     * @param message the success message to be displayed in the dialog
     */
    @Override
    public void showSuccessMessage(String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Erfolgreich");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    /**
     * Checks if the given world coordinates (wx, wy) are inside the bounds of the canvas world.
     * The dimensions of the canvas world are determined either by predefined configuration
     * values or by the dimensions of a dynamically set simulation canvas.
     *
     * @param wx the x-coordinate in world space to check
     * @param wy the y-coordinate in world space to check
     * @return true if the given coordinates are inside the canvas world boundaries, false otherwise
     */
    private boolean isInsideCanvasWorld(double wx, double wy) {
        if (simulationCanvas == null) {
            double worldW = PhysicsConfig.CANVAS_WIDTH / PhysicsConfig.PIXELS_PER_METER;
            double worldH = PhysicsConfig.CANVAS_HEIGHT / PhysicsConfig.PIXELS_PER_METER;
            return wx >= 0 && wx <= worldW && wy >= 0 && wy <= worldH;
        }
        double worldW = simulationCanvas.getWidth() / PhysicsConfig.PIXELS_PER_METER;
        double worldH = simulationCanvas.getHeight() / PhysicsConfig.PIXELS_PER_METER;
        return wx >= 0 && wx <= worldW && wy >= 0 && wy <= worldH;
    }
}
