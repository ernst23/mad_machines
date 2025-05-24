/**
 * The main module of the mm application.
 */
module mm {
    // JavaFX-Module
    requires javafx.controls;
    requires javafx.graphics;
    requires javafx.base;

    // jBox2D
    requires jbox2d.library;
    requires javafx.fxml;

    // Exports for later testing
    exports mm.app;
    exports mm.model;
    exports mm.controller;
    exports mm.service;

    opens mm.controller to javafx.fxml;
    opens mm.app to javafx.graphics, javafx.fxml;

}
