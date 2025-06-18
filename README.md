# MM - Mad Machines

## Übersicht

Mad Machines ist ein physikbasiertes Puzzle-Spiel und Editor in einem. Spieler können in einem Editor-Modus Objekte (
Planken, Bälle, Kästen, Domino-Steine etc.) platzieren und anschließend in den Spiel-Modus wechseln, um die
Physiksimulation zu starten. Das Ziel jedes Levels ist es, ein bestimmtes Objekt in eine Gewinnzone zu befördern.

## MVP-Zusammenfassung

* **PF1: Physiksimulation & Editiermodus**

    * Wechsel zwischen Platzieren und Simulation (Play/Pause/Reset)
    * Statische (Plank) und dynamische Objekte (Ball, Box, Domino, Log) sowie Spezialobjekte (Ballon, Eimer)
    * Platzieren, Entfernen, Verschieben, Rotieren und Drag & Drop im Editor
    * Undo/Redo-Funktion für alle Aktionen

* **PF2: Level-System**

    * Ebenen als JSON-Dateien unter `resources/level`
    * `LevelService` lädt und speichert Levels, `LevelDeserializer` wandelt um
    * Level-Fortschritt und Freischaltung über `LevelProgress` und `WinConditionChecker`

* **PF3: Einfache Grafik**

    * JavaFX-Canvas mit Raster (`GridRenderer`)
    * Objekte als Formen und einfachen Farben, optional per Textur (`TextureService`)

* **PF4: Puzzle-Modus**

    * Gewinnbedingung: Objekt in `WIN_ZONE` ablegen
    * No-Placement-Zonen verhindern Platzierung an definierten Stellen
    * Inventarsystem mit Begrenzung der Platzier-Anzahl (`allowedItems`)

* **WF1: Menüs**

    * Startbildschirm, Level-Auswahl mit Vorschaubildern (`StartScreenController`, `MenuViewController`)

* **WF4: Erweiterter Editor**

    * Drag & Drop und Rechte-Maustasten-Rotation (`DragAndDropController`)
    * Undo/Redo (`UndoRedoController`)

* **WF5: Textur-Support**

    * Wechselbare Texture-Packs via `PathService` und `TextureService`

## Voraussetzungen

* Java 11 oder neuer
* Maven oder Gradle (optional, bei Verwendung des mitgelieferten Build-Skripts)

## Projektstruktur

```
mm/            # Quellcode-Pakete
  app/         # Einstiegspunkt (MadMachinesApp, Main)
  config/      # Konfiguration (GameConfig, PhysicsConfig)
  controller/  # MVC-Controller
  model/       # Datenmodelle und Deserializer
  model/physics# PhysicsFactory für jBox2D
  service/     # LevelService, NavigationService, TextureService...
  view/renderer# Renderer für Canvas und Overlays
  view/       # FXML-Ladefactory
resources/     # FXML, Level-JSON, TexturePacks, CSS
```

## Ausführen

1. **Klonen**

   ```bash
   git clone <repository-url>
   cd mad-machines
   ```

2. **Builden & Starten**

    * Mit Maven:

      ```bash
      mvn clean javafx:run  # oder mvn clean compile exec:java -Dexec.mainClass="mm.app.MadMachinesApp"
      ```
    * Mit Gradle:

      ```bash
      ./gradlew run
      ```
    * Oder direkt (.jar):

      ```bash
      mvn package
      java -jar target/mad-machines.jar
      ```

3. **Spiel starten**
   Das Hauptfenster öffnet sich mit dem Startbildschirm. Über `Play` gelangt man ins Menü, um Levels auszuwählen oder in
   den Sandbox-Editor zu wechseln.

## Level erstellen und speichern

* Im Sandbox-Editor Objekte platzieren, verschieben oder löschen.
* Über `Save` wird das aktuelle Level als JSON im Ordner `resources/level` abgelegt.

## Weiterentwicklung

* Neue Item-Typen hinzufügen:

    1. `ItemType` erweitern
    2. `PhysicsFactory` und `PhysicsRenderer` um entsprechende Logik ergänzen
    3. Optional Textur im `assets/TexturePack` ablegen

---

© 2025 Mad Machines Team
