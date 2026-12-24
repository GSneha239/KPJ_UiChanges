package com.kpj.tests.ApplicationConfiguration_page.Inventory_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/** Application Configuration &gt; Inventory &gt; <b>Supplier Master</b>: checks that the menu offers the screen. It does not yet,
 * so the save and stored-data steps cannot be written for the new UI. */
public class SupplierMaster extends MasterSaveFlow {

    public SupplierMaster() { super("ApplicationConfiguration_Inventory_SupplierMaster"); }

    public static void main(String[] args) {
        SupplierMaster t = new SupplierMaster();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Inventory - Supplier Master", "Application Configuration > Inventory > Supplier Master",
                "Open Supplier Master from the menu.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Inventory_page.SupplierMaster screen =
                new com.kpj.pages.ApplicationConfiguration_page.Inventory_page.SupplierMaster(page);
        boolean on = screen.openFromMenu();
        step(page, "Open Supplier Master screen", "Search \"Supplier\" in the menu and open Supplier Master", "The Supplier Master screen is shown",
                on ? "Opened " + screen.currentScreen()
                   : screen.accessDenied() ? "The login " + USER + " does not have access to this screen. Please ask the administrator to grant the right in User Details."
                   : "Supplier Master is not in the menu for the login " + USER + ". Please check with the administrator or the development team whether the screen is available", on ? "PASS" : "FAIL");
        if (!on) { addSummary("Result", "FAILED — Supplier Master could not be opened from the menu"); return; }
        step(page, "Save a supplier and verify it is stored", "Enter a new supplier, Submit, and search its Code in the table", "The saved record is listed",
                "The screen now opens, but these steps still need to be written because the form was not available before", "MANUAL");
        addSummary("Result", "Screen opens — the save steps still need to be written");
    }
}
