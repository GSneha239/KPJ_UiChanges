package com.kpj.pages.ApplicationConfiguration_page.DietNutrition_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; Diet And Nutrition &gt; <b>Food Master</b> in the redesigned nHIS UI. */
public class FoodMaster extends MasterScreen {

    public FoodMaster(Page page) { super(page, "Food Master", "/config/app-masters/diet-food"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("FD", "Vegetable Porridge");
        type("fd-code", lastCode, "Code");
        type("fd-name", lastRemark, "Food/Beverage Name");
        choose("fd-svc", SERVICE, "Service Name");
        type("fd-Calories", "120", "Calories");
        type("fd-Protein", "10", "Protein");
        type("fd-Carbohydrates", "25", "Carbohydrates");
        type("fd-Fat", "5", "Fats");
        selectBox("Veg");
        selectBox("Normal");
        return "Code = " + lastCode + ", Food/Beverage Name = " + lastRemark + ", Service Name = " + SERVICE
                + ", Calories = 120, Protein = 10, Carbohydrates = 25, Fats = 5, Veg, Diet Type = Normal";
    }

    private static final String SERVICE = "DIET1004 - Consultation (Medical Nutrition Therapy)-Simple";

    private void selectBox(String label) {
        try {
            Locator box = page.locator("main label").filter(new Locator.FilterOptions().setHasText(java.util.regex.Pattern.compile("^\\s*" + label + "\\s*$"))).locator("input[type=checkbox]").first();
            box.check(new Locator.CheckOptions().setForce(true).setTimeout(8000));
        } catch (Exception e) { problems.add(label + " could not be selected"); }
    }
}
