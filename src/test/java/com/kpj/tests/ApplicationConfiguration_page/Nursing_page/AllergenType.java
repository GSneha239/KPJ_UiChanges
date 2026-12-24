package com.kpj.tests.ApplicationConfiguration_page.Nursing_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Nursing &gt; <b>Allergen Type</b>: the menu entry opened another screen when the script was written,
 * so it only checks which screen the menu opens now.
 */
public class AllergenType extends MasterSaveFlow {

    public AllergenType() { super("ApplicationConfig_Nursing_AllergenType"); }

    public static void main(String[] args) {
        AllergenType t = new AllergenType();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Nursing - Allergen Type", "Application Configuration > Nursing > Allergen Type",
                "Open Allergen Type from the menu.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Nursing_page.NursingMenuEntry screen =
                new com.kpj.pages.ApplicationConfiguration_page.Nursing_page.NursingMenuEntry(page, "Allergen Type");
        String opened = screen.openFromMenu();
        boolean on = opened.toLowerCase().contains("allergen");
        step(page, "Open Allergen Type screen", "Click Application Configuration -> Nursing -> Allergen Type", "The Allergen Type screen is shown",
                on ? "Opened " + screen.currentScreen()
                   : screen.accessDenied() ? "The login " + USER + " does not have access to this screen. Please ask the administrator to grant the right in User Details."
                   : opened.isEmpty() ? "Allergen Type is not in the menu for the login " + USER + ". Please check with the development team whether the screen is available in the new site"
                   : "The menu entry Allergen Type opens the \"" + opened + "\" screen instead. Please report this to the development team", on ? "PASS" : "FAIL");
        if (!on) { addSummary("Result", "FAILED — Allergen Type could not be opened from the menu"); return; }
        step(page, "Save a record and verify it is stored", "Enter a new record, save it, and search it in the table", "The saved record is listed",
                "The screen now opens, but these steps still need to be written because the form was not available before", "MANUAL");
        addSummary("Result", "Screen opens — the save steps still need to be written");
    }
}
