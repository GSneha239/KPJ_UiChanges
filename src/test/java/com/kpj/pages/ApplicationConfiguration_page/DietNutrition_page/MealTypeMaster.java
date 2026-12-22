package com.kpj.pages.ApplicationConfiguration_page.DietNutrition_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; Diet And Nutrition &gt; <b>Meal Type Master</b> in the redesigned nHIS UI. */
public class MealTypeMaster extends MasterScreen {

    public MealTypeMaster(Page page) { super(page, "Meal Type Master", "/config/app-masters/diet-meal-type"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("MT", "Morning Snack");
        type("am-Code", lastCode, "Code");
        type("am-MealTypeName", lastRemark, "Meal Type");
        type("am-MealOrderStipulatedTime", "10:00", "Meal Order Stipulated Time");
        return "Code = " + lastCode + ", Meal Type = " + lastRemark + ", Meal Order Stipulated Time = 10:00 am";
    }
}
