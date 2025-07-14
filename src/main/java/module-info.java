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

    // jackson
    requires com.fasterxml.jackson.databind;
    requires com.fasterxml.jackson.annotation;
    requires java.desktop;
    requires java.logging;

    // Exports
    exports mm.app;
    exports mm.model;
    exports mm.controller;
    exports mm.service;
    exports mm.view;
    exports mm.view.renderer;

    // FXML öffnungen
    opens mm.model to com.fasterxml.jackson.databind;
    opens mm.controller to javafx.fxml;
    opens mm.app to javafx.graphics, javafx.fxml;
    opens mm;
    opens mm.view to com.fasterxml.jackson.databind, javafx.fxml;
    opens mm.service to com.fasterxml.jackson.databind, javafx.fxml;
}