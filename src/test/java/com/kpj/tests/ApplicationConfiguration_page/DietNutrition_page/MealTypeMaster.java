package com.kpj.tests.ApplicationConfiguration_page.DietNutrition_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Diet And Nutrition &gt; <b>Meal Type Master</b>: Add, enter Code, Meal Type and Meal Order Stipulated Time,
 * Submit, verify the success toast, then search the Code in the table. Saves a real record on every run.
 */
public class MealTypeMaster extends MasterSaveFlow {

    public MealTypeMaster() { super("ApplicationConfig_DietNutrition_MealTypeMaster"); }

    public static void main(String[] args) {
        MealTypeMaster t = new MealTypeMaster();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Diet And Nutrition - Meal Type Master", "Application Configuration > Diet And Nutrition > Meal Type Master",
                "Enter Code, Meal Type and Meal Order Stipulated Time, Submit, verify the success message and the saved record in the table.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.DietNutrition_page.MealTypeMaster screen =
                new com.kpj.pages.ApplicationConfiguration_page.DietNutrition_page.MealTypeMaster(page);
        if (!open(screen, "Diet And Nutrition", "Meal Type Master")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "Code, Meal Type and Meal Order Stipulated Time", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
