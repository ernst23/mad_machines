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

    // Exports for later testing
    exports mm.app;
    exports mm.model;
    exports mm.controller;
    exports mm.view;
    exports mm.factory;

    opens mm.app to javafx.graphics;
    }
