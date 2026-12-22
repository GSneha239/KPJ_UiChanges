package com.kpj.tests.ApplicationConfiguration_page.DietNutrition_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Diet And Nutrition &gt; <b>Diet Type Master</b>: checks that the menu opens the
 * right screen. It opens "Day Specific Menu" instead, so the save and stored-data steps cannot be written yet.
 */
public class DietTypeMaster extends MasterSaveFlow {

    public DietTypeMaster() { super("ApplicationConfig_DietNutrition_DietTypeMaster"); }

    public static void main(String[] args) {
        DietTypeMaster t = new DietTypeMaster();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Diet And Nutrition - Diet Type Master", "Application Configuration > Diet And Nutrition > Diet Type Master",
                "Open Diet Type Master from the menu and check that the right screen is shown.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.DietNutrition_page.DietTypeMaster screen =
                new com.kpj.pages.ApplicationConfiguration_page.DietNutrition_page.DietTypeMaster(page);
        boolean on = screen.navigateViaMenu();
        step(page, "Open Diet Type Master screen", "Click Application Configuration -> Diet And Nutrition -> Diet Type Master", "The Diet Type Master screen is shown",
                on ? "The Diet Type Master screen opened"
                   : !screen.ok() ? "The screen did not open — " + screen.problems
                   : "The menu opened the wrong screen: \"" + screen.heading() + "\" is shown instead of Diet Type Master. Please report this to the development team.", on ? "PASS" : "FAIL");
        if (!on) { addSummary("Result", "FAILED — the Diet Type Master menu does not open its own screen"); return; }
        step(page, "Save a Diet Type and verify it is stored", "Enter a new Diet Type, Submit, and search its Code in the table", "The saved record is listed",
                "The screen now opens, but these steps still need to be written because the form was not available before", "MANUAL");
        addSummary("Result", "Screen opens — the save steps still need to be written");
    }
}
