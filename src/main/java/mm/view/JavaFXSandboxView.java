package mm.view;

import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.input.DragEvent;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.GridPane;
import javafx.util.Pair;
import javafx.util.StringConverter;
import mm.controller.InventoryController;
import mm.controller.SandboxController;
import mm.model.Item;
import mm.model.ItemType;

import java.util.List;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * JavaFX-spezifische Implementierung der Sandbox-Ansicht.
 * Erweitert die JavaFXSimulationView und fügt Sandbox-spezifische UI-Elemente hinzu.
 */
public class JavaFXSandboxView extends JavaFXSimulationView implements InventoryView {
    /**
     * Represents a button within the view that triggers the save action.
     * This button allows users to save their progress or a specific configuration.
     * It is typically associated with a dialog or handler that processes
     * the saving functionality, such as saving levels or settings.
     */
    @FXML
    private Button saveButton;
    /**
     * A Button in the JavaFXSandboxView for loading levels or data.
     * Represents a UI component associated with actions related to loading
     * specific resources or configurations within the sandbox view.
     * <p>
     * This button is marked with the @FXML annotation, indicating that it is
     * defined in the corresponding FXML file and is injected during scene
     * initialization.
     */
    @FXML
    private Button loadButton;
    /**
     * Represents a ListView component in the JavaFX interface, specifically used to display and interact
     * with a list of {@link ItemType} objects within the sandbox view.
     * <p>
     * The list allows users to view and select different item types, which may include items
     * such as planks, logs, balls, and other game objects defined by the {@link ItemType} enumeration.
     * The exact behavior and customization of the list can be tailored through its parent class functionality.
     */
    @FXML
    private ListView<ItemType> itemTypeList;
    /**
     * Represents the button for setting the target within the JavaFXSandboxView.
     * This button is typically associated with actions that allow the user to
     * specify or modify a target in the sandbox view.
     * <p>
     * The button is bound to the FXML file of the JavaFXSandboxView and initialized
     * during the view's setup process.
     */
    @FXML
    private Button setTargetButton;


    /**
     * The SandboxController responsible for managing the interactions, logic,
     * and functionality related to the sandbox feature in the JavaFXSandboxView.
     * It acts as a bridge between the UI and the underlying logic, handling
     * user interactions and providing necessary functionality for the sandbox environment.
     */
    private SandboxController sandboxController;

    /**
     * Initializes the JavaFX sandbox view by setting up the necessary controllers,
     * injecting dependencies, configuring button actions, and calling the controller's initialization process.
     * <p>
     * This method performs the following steps:
     * 1. Instantiates the SandboxController and links it to the view.
     * 2. Injects the current view into the SandboxController as both the simulation and inventory view.
     * 3. Configures button actions to trigger corresponding event handlers in the SandboxController:
     * - Save button for handling level save operations.
     * - Load button for initiating level loading functionality.
     * - Target button for setting the target condition in the sandbox environment.
     * 4. Initializes the SandboxController to complete the setup process.
     */
    @FXML
    public void initialize() {
        sandboxController = new SandboxController();

        // 1) Simulation-View injizieren
        setController(sandboxController);
        sandboxController.setView(this);

        // 2) Inventory-View injizieren
        sandboxController.setInventoryView(this);


        // 4) Button-Handler
        saveButton.setOnAction(e -> sandboxController.onSaveButtonClicked());
        loadButton.setOnAction(e -> sandboxController.onLoadButtonClicked());
        setTargetButton.setOnAction(e -> sandboxController.onSetTargetButtonClicked());

        // 5) Controller initialisieren
        sandboxController.initialize();
    }


    /**
     * Sets the navigation service for the current view. If a sandbox controller
     * is present, it delegates the navigation service injection to the sandbox controller.
     *
     * @param navigationService the NavigationService instance responsible for
     *                          managing navigation between different views.
     */
    public void setNavigationService(NavigationService navigationService) {
        if (sandboxController != null) {
            sandboxController.setNavigationService(navigationService);
        }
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

    /**
     * Displays a dialog allowing the user to select a level to load from a list of available levels.
     * If the list of available levels is empty, an error message is displayed instead.
     *
     * @param availableLevels a list of level names that can be selected to load
     * @param callback        a callback function to handle the selected level name; invoked only if a level is selected
     */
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
        targetComboBox.setConverter(new StringConverter<>() {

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

    /**
     * Displays an error message in a dialog box using an Alert of type ERROR.
     *
     * @param message the error message to be displayed in the dialog box
     */
    public void showErrorMessage(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Fehler");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }


    /**
     * Handles mouse click events on the canvas. Delegates the event handling
     * to the sandbox controller if it is not null.
     *
     * @param e the MouseEvent representing the mouse click, containing
     *          information about the button pressed and the location of the click
     */
    @Override
    public void handleCanvasClick(MouseEvent e) {
        if (sandboxController != null) {
            sandboxController.handleCanvasClick(e);
        }
    }

    /**
     * Handles the drag-over event for the sandbox view. This method delegates
     * the handling of the drag-over event to the sandbox controller if it is
     * initialized. The drag-over event determines whether a drag-and-drop
     * operation is allowed to proceed over a specific target area in the sandbox
     * view.
     *
     * @param event The DragEvent containing details about the drag action,
     *              such as the cursor position and the data being transferred.
     */
    @Override
    public void handleDragOver(DragEvent event) {
        if (sandboxController != null) {
            sandboxController.handleDragOver(event);
        }
    }

    /**
     * Handles the drag-and-drop event when an item is dropped within the view.
     * If the sandbox controller is available, the event is delegated to the controller
     * for further processing of the drop action.
     *
     * @param event the DragEvent triggered upon completing the drag-and-drop operation,
     *              containing details about the drop target and the transfer data.
     */
    @Override
    public void handleDragDropped(DragEvent event) {
        if (sandboxController != null) {
            sandboxController.handleDragDropped(event);
        }
    }

    /**
     * Updates the amount of a specific item type in the inventory and refreshes the display to reflect the change.
     *
     * @param itemType the type of the item whose amount is to be updated
     * @param amount   the new amount to set for the specified item type
     */
    @Override
    public void updateItemAmount(ItemType itemType, int amount) {
        // Aktualisiere die Anzeige für das Item im itemTypeList
        itemTypeList.refresh();
    }

    /**
     * Sets the editable state for the amount in the sandbox view. In sandbox mode,
     * the amount is always editable, regardless of the provided parameter value.
     *
     * @param editable a boolean indicating whether the amount should be editable or not
     */
    @Override
    public void setAmountEditable(boolean editable) {
        // Im Sandbox-Modus immer editierbar
        // Hier könnten wir eine Flag setzen, die bei der Cell-Factory verwendet wird
    }

    /**
     * Clears all items from the itemTypeList in the sandbox view.
     * <p>
     * This method removes all currently displayed item types from the
     * inventory list, effectively resetting the list to an empty state.
     */
    @Override
    public void clearItems() {
        itemTypeList.getItems().clear();
    }

    /**
     * Adds a new item of the specified type to the item list in the sandbox view.
     *
     * @param itemType the type of the item to be added to the item list
     */
    @Override
    public void addItem(ItemType itemType) {
        itemTypeList.getItems().add(itemType);
    }

    /**
     * Sets the cell factory for the item type list view.
     * The cell factory is responsible for customizing the rendering
     * and behavior of each cell within the list.
     *
     * @param cellFactory the ItemTypeCellFactory instance to be set as the cell factory
     *                    responsible for creating and managing the list cell representations
     */
    @Override
    public void setCellFactory(ItemTypeCellFactory cellFactory) {
        itemTypeList.setCellFactory(cellFactory);
    }

    /**
     * Refreshes the display of the item type list to reflect the most recent state or changes.
     * <p>
     * This method triggers an update of the visual representation of item types
     * within the sandbox view by refreshing the associated list view, ensuring
     * that any modifications to item data are properly displayed to the user.
     */
    @Override
    public void refreshDisplay() {
        itemTypeList.refresh();
    }

    /**
     * Retrieves the currently selected item type from the itemTypeList's selection model.
     *
     * @return the {@link ItemType} currently selected in the itemTypeList, or null if no item is selected
     */
    @Override
    public ItemType getSelectedItemType() {
        return itemTypeList.getSelectionModel().getSelectedItem();
    }

    /**
     * Sets the listener to be notified when the selection of an item type in the
     * inventory changes. The listener's {@code onSelectionChanged} method will
     * be called whenever the selection changes, providing the newly selected item.
     *
     * @param listener the {@link InventoryController.OnSelectionChangedListener}
     *                 instance to be notified of selection changes, or {@code null}
     *                 if no notification is required
     */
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

    @Override
    public void initializeAllowedItemsList(List<Item> items) {
        
    }

    /**
     * Displays a success message in an information dialog box.
     * The message provides feedback to the user regarding a successfully completed action.
     *
     * @param message the success message to be displayed in the dialog box
     */
    public void showSuccessMessage(String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Erfolgreich");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

}
