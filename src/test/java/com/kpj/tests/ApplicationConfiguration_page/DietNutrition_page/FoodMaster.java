package com.kpj.tests.ApplicationConfiguration_page.DietNutrition_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Diet And Nutrition &gt; <b>Food Master</b>: Add, enter the food, nutritional, other and diet linking details,
 * Submit, verify the success toast, then search the Code in the table. Saves a real record on every run.
 */
public class FoodMaster extends MasterSaveFlow {

    public FoodMaster() { super("ApplicationConfig_DietNutrition_FoodMaster"); }

    public static void main(String[] args) {
        FoodMaster t = new FoodMaster();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Diet And Nutrition - Food Master", "Application Configuration > Diet And Nutrition > Food Master",
                "Enter the food, nutritional, other and diet linking details, Submit, verify the success message and the saved record in the table.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.DietNutrition_page.FoodMaster screen =
                new com.kpj.pages.ApplicationConfiguration_page.DietNutrition_page.FoodMaster(page);
        if (!open(screen, "Diet And Nutrition", "Food Master")) return;
        if (!add(screen)) return;
        if (!fillAndSubmit(screen, "the food, nutritional, other and diet linking details", screen::fillDetails)) return;
        verifyStored(screen);
    }
}
