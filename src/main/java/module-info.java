/**
 * The main module of the mm application.
 */
module mm {
    // JavaFX-Module
    requires javafx.controls;
    requires javafx.graphics;
    requires javafx.base;
    requires javafx.fxml;

    // jBox2D
    requires jbox2d.library;
    requires com.fasterxml.jackson.databind;
    requires java.desktop;
    requires java.logging;

    // App exports
    exports mm.app;

    // Model exports
    exports mm.model;
    exports mm.model.physics;

    // View exports
    exports mm.view;
    exports mm.view.renderer;

    // Controller exports
    exports mm.controller;

    // Service exports
    exports mm.service;

    // Config exports
    exports mm.config;

    // FXML öffnungen
    opens mm.controller to javafx.fxml;
    opens mm.app to javafx.graphics, javafx.fxml;
    opens mm.model to javafx.fxml;
}