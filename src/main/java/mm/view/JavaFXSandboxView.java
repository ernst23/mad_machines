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
 * The JavaFXSandboxView class extends {@code AbstractJavaFXInventoryView} and provides a sandbox
 * environment where users can interact with various game components, manage item types,
 * and perform actions such as saving, loading, and configuring levels. This class incorporates
 * functionality for displaying dialogs, handling drag-and-drop operations, and managing a list
 * of item types available in the sandbox inventory. It acts as the primary user interface for
 * sandbox-related actions.
 */
public class JavaFXSandboxView extends AbstractJavaFXInventoryView {
    /* ---------- FXML-Controls ---------- */
    /**
     * Represents the "Save" button in the JavaFX sandbox view.
     * This button is used to trigger the save operation, typically
     * to save a level or state. Its functionality and behavior
     * are defined in the associated event handlers within the sandbox view.
     */
    @FXML
    private Button saveButton;
    /**
     * Represents the "Load" button in the JavaFX sandbox view.
     * This button is intended to trigger actions related to loading levels or data
     * within the context of the sandbox view.
     * Typically, it is associated with event handling logic defined in the containing class.
     */
    @FXML
    private Button loadButton;
    /**
     * A button in the JavaFX sandbox view that allows the user to
     * set a target during specific operations or workflows.
     * This button may trigger a dialog or action related to selecting
     * or assigning a target object within the application.
     * The button is typically used to establish relationships or define
     * target parameters as part of sandbox functionality.
     */
    @FXML
    private Button setTargetButton;
    @FXML
    protected ListView<ItemType> itemTypeList;
    @FXML
    private TextArea jsonEditor;

    /**
     * Manages the logic and interactions related to the sandbox operations
     * within the sandbox view. This controller serves as the primary handler
     * for communication and coordination of sandbox functionalities, including
     * item management, events, and customizable sandbox behavior.
     * The sandboxController is responsible for bridging the view and the underlying
     * sandbox model, enabling actions such as saving and loading levels, managing
     * item types, and handling user interactions within the sandbox context.
     */
    private SandboxController sandboxController;
    @FXML
    private TextArea statusLabel;
    ; // Für Fehlerausgaben

    private ObjectMapper mapper = new ObjectMapper();
    private SimpleModule module = new SimpleModule();
    private Boolean isSyncing = false;
    private Boolean error = false;
    ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
    AtomicReference<ScheduledFuture<?>> futureRef = new AtomicReference<>();

    /**
     * A constant that represents an unknown or undefined value.
     * Used in instances where an unspecified value is needed
     * or employed as a placeholder for missing data.
     */
    private final String unbekannt = "unbekannt";
    /* ---------- Init ---------- */

    /**
     * Initializes the {@code JavaFXSandboxView} by setting up its controller, establishing view-controller
     * relationships, and configuring UI event handlers.
     * This method:
     * - Creates and assigns a new instance of {@link SandboxController}.
     * - Sets the controller for simulation and inventory views.
     * - Connects the relevant UI elements to controller logic via action listeners.
     * - Delegates the initialization process to the {@code sandboxController}.
     * This method ensures that the view and its controller are properly linked and ready for user interaction.
     */
    @FXML
    public void initialize() {
        sandboxController = new SandboxController();

        setController(sandboxController);          // Simulation-Teil
        sandboxController.setView(this);           // Sandbox-eigene View
        sandboxController.setInventoryView(this);  // Inventory-Teil
        //erste Version an json ausgeben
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
            // Schedule a new update in 500ms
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
                        isSyncing = false; // <<< HIER korrekt beenden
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

        /* ----- 5a: Alle Items vorab validieren (Meter vs Canvas) ----- */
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
                return; // --> Abbruch: NICHTS wird übernommen
            }
        }

        /* ----- 5b: Alles gültig → Welt resetten & Items anlegen ----- */
        sandboxController.resetSimulation();  // (vorher stand das weiter oben – jetzt hier NACH der Validation)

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

        isSyncing = true; // Synchronisierung beginnt
        Platform.runLater(() -> {
            try {
                jsonEditor.setText(formatJson(parseLevelToJson()));
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
            isSyncing = false; // Synchronisierung abgeschlossen
        });
    }

    public void forceUpdateJsonEditor() {
        Platform.runLater(() -> {
            try {
                jsonEditor.setText(formatJson(parseLevelToJson()));
                statusLabel.setText("Level aktualisiert!");
            } catch (Exception e) {
                statusLabel.setText("Fehler bei der JSON-Konvertierung: " + e.getMessage());
            } finally {
                isSyncing = false; // wir erzwingen Sync-Ende
            }
        });
    }


    public String formatJson(String rawJson) throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        JsonNode tree = mapper.readTree(rawJson); // wandelt in strukturierte Form um
        ObjectWriter writer = mapper.writerWithDefaultPrettyPrinter();
        return writer.writeValueAsString(tree); // schön formatiert
    }

    private String parseLevelToJson() {
        try {
            // 1) aktuellen Level kopieren – Name, Description, Id, alle Items & allowedItems>0
            Level orig = sandboxController.getCurrentLevel();
            // hier der Trick: gib ihm exakt den richtigen Namen mit
            Level levelToSave = sandboxController.createCurrentLevel(orig.getLevelName());
            levelToSave.setLevelDescription(orig.getLevelDescription());
            levelToSave.setLevelId(orig.getLevelId());

            // 2) pretty‐print
            return mapper.writerWithDefaultPrettyPrinter()
                    .writeValueAsString(levelToSave);
        } catch (JsonProcessingException e) {
            e.printStackTrace();
            statusLabel.setText("Fehler bei der JSON-Konvertierung: " + e.getMessage());
            return "{}";
        }
    }


    private Level parseJsonToLevel(String jsonText) throws IOException {
        // Deserializer nur einmal registrieren (nicht bei jedem Aufruf)
        if (!mapper.getRegisteredModuleIds().contains(module.getModuleName())) {
            module.addDeserializer(Level.class, new LevelDeserializer());
            mapper.registerModule(module);
        }
        // Jackson wirft bei ungültigem JSON hier eine JsonParseException
        return mapper.readValue(jsonText, Level.class);
    }

    /* ---------- Navigation ---------- */

    /**
     * Sets the navigation service for the sandbox view. The navigation service is passed
     * to the {@code sandboxController} if it is initialized. This method helps delegate
     * navigation-related functionality to the appropriate controller.
     *
     * @param navigationService the {@link NavigationService} instance to be set, enabling
     *                          navigation capabilities within the sandbox view
     */
    public void setNavigationService(NavigationService navigationService) {
        if (sandboxController != null) {
            sandboxController.setNavigationService(navigationService);
        }
    }

    /**
     * Handles mouse click events on the canvas within the sandbox view.
     * This method delegates the handling of the click event to the
     * {@code sandboxController} if it is available.
     *
     * @param e the {@link MouseEvent} representing the mouse click, containing
     *          details such as the button pressed and the location of the click
     */
    @Override
    public void handleCanvasClick(MouseEvent e) {
        if (sandboxController != null) sandboxController.handleCanvasClick(e);
    }

    /**
     * Handles the drag-over event during a drag-and-drop operation in the sandbox view.
     * Delegates the handling of the event to the sandboxController if it is available.
     *
     * @param event the DragEvent that contains details about the drag operation,
     *              such as the current cursor position and the transfer modes offered.
     */
    @Override
    public void handleDragOver(DragEvent event) {
        if (sandboxController != null) sandboxController.handleDragOver(event);
    }

    /**
     * Handles the event when a drag-and-drop operation is completed within the sandbox view.
     * This method delegates the processing of the drop event to the sandboxController if it is available.
     *
     * @param event the {@link DragEvent} that triggers the drop action, containing details
     *              about the source and target of the drag-and-drop operation
     */
    @Override
    public void handleDragDropped(DragEvent event) {
        if (sandboxController != null) sandboxController.handleDragDropped(event);
    }

    /* ---------- Überschreibungen ---------- */
    @Override
    public void setAmountEditable(boolean editable) {
        // Im Sandbox-Modus immer editierbar – ggf. an CellFactory weiterleiten
    }

    /**
     * Displays a dialog to save a level, where the user can provide a name and a description.
     * The dialog contains input fields for the name and description, and the "Save" button
     * will only be enabled when a name is entered. After the user confirms, the provided
     * name and description are passed to the given callback.
     *
     * @param callback a {@link BiConsumer} to handle the name and description entered by the user.
     *                 The first parameter is the level name, and the second parameter is the level description.
     */
    @Override
    public void showSaveLevelDialog(BiConsumer<String, String> callback) {
        // --- HIER VORBELEGUNG HOLEN ---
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

        // TextFields mit Vorbelegung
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

        // "Speichern"-Button nur aktiv, wenn Name nicht leer ist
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
     * Displays a dialog allowing the user to select a level to load from a list of available levels.
     * If the list of available levels is empty, an error message is displayed instead.
     *
     * @param availableLevels a list of level names that can be selected to load
     * @param callback        a callback function to handle the selected level name; invoked only if a level is selected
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
     * Displays a dialog for selecting a WIN_ZONE and a target object from the provided lists.
     * The user must select one WIN_ZONE and one target object to establish a relationship between them.
     * The selected values are passed to the provided callback function upon confirmation.
     * If either the WIN_ZONE list or the potential targets list is empty, an appropriate error message is displayed.
     *
     * @param winZones         a list of WIN_ZONE items available for selection
     * @param potentialTargets a list of potential target items available for selection
     * @param callback         a BiConsumer to handle the selected WIN_ZONE ID and target object ID;
     *                         the first parameter corresponds to the WIN_ZONE ID,
     *                         and the second parameter corresponds to the target's ID
     */
    @Override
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
        winZoneComboBox.setConverter(new StringConverter<>() {

            /**
             * Converts the given Item object into its string representation.
             *
             * @param item the Item object to be converted; if null, an empty string is returned
             * @return a formatted string representing the WIN_ZONE, including its coordinates and ID;
             *         if the ID is null, "unbekannt" will be displayed instead
             */
            @Override
            public String toString(Item item) {
                if (item == null) return "";
                return String.format("WIN_ZONE (%.1f, %.1f) - ID: %s",
                        item.getX(), item.getY(),
                        item.getId() != null ? item.getId() : unbekannt);
            }

            /**
             * Converts the given string representation into an Item object.
             *
             * @param string the string to be converted into an Item object
             * @return the Item object represented by the given string, or null if the string cannot be converted
             */
            @Override
            public Item fromString(String string) {
                return null;
            }
        });
        winZoneComboBox.getSelectionModel().selectFirst();

        // ComboBox für Zielobjekte
        ComboBox<Item> targetComboBox = new ComboBox<>();
        targetComboBox.getItems().addAll(potentialTargets);
        targetComboBox.setConverter(new StringConverter<>() {

            /**
             * Converts the given Item object into its string representation.
             *
             * @param item the Item object to be converted; if null, an empty string is returned
             * @return a string formatted to represent the Item's type, coordinates, and ID;
             *         if the ID is null, "unbekannt" is returned as the placeholder for the ID
             */
            @Override
            public String toString(Item item) {
                if (item == null) return "";
                return String.format("%s (%.1f, %.1f) - ID: %s",
                        item.getType().toString(), item.getX(), item.getY(),
                        item.getId() != null ? item.getId() : unbekannt);
            }

            /**
             * Converts the given string representation into an Item object.
             *
             * @param string the string to be converted into an Item object
             * @return the Item object represented by the given string, or null if the string cannot be converted
             */
            @Override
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
                        winZoneId != null ? winZoneId : unbekannt,
                        selectedTarget.getType().toString(),
                        targetId != null ? targetId : unbekannt
                ));
                confirmation.showAndWait();

                // Callback aufrufen
                callback.accept(winZoneId, targetId);
            }
        }
    }

    /**
     * Displays an error message in a dialog box using an Alert of type ERROR.
     *
     * @param message the error message to be displayed in the dialog box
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
     * Initializes the list of allowed items in the sandbox view.
     * This method configures the items that can be displayed or interacted with
     * in the sandbox view's inventory list.
     *
     * @param items the list of {@link Item} instances to be set as the allowed items
     *              available for manipulation or display in the inventory
     */
    @Override
    public void initializeAllowedItemsList(List<Item> items) {

    }

    /**
     * Displays a success message in an information dialog box.
     * The message provides feedback to the user regarding a successfully completed action.
     *
     * @param message the success message to be displayed in the dialog box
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
     * Determines if the given coordinates are within the bounds of the canvas world.
     * The method checks whether the given world coordinates (wx, wy) fall inside
     * the dimensions of the canvas world, taking into account either the dimensions
     * provided by the `simulationCanvas` or fallback values from the `PhysicsConfig`.
     *
     * @param wx the x-coordinate in the world space to be checked
     * @param wy the y-coordinate in the world space to be checked
     * @return true if the coordinates are inside the canvas world; false otherwise
     */
    private boolean isInsideCanvasWorld(double wx, double wy) {
        if (simulationCanvas == null) {  // Fallback: nutze PhysicsConfig-Zahlen
            double worldW = PhysicsConfig.CANVAS_WIDTH / PhysicsConfig.PIXELS_PER_METER;
            double worldH = PhysicsConfig.CANVAS_HEIGHT / PhysicsConfig.PIXELS_PER_METER;
            return wx >= 0 && wx <= worldW && wy >= 0 && wy <= worldH;
        }
        double worldW = simulationCanvas.getWidth() / PhysicsConfig.PIXELS_PER_METER;
        double worldH = simulationCanvas.getHeight() / PhysicsConfig.PIXELS_PER_METER;
        return wx >= 0 && wx <= worldW && wy >= 0 && wy <= worldH;
    }
}
