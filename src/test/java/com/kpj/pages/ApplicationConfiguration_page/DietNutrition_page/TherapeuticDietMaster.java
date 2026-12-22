package com.kpj.pages.ApplicationConfiguration_page.DietNutrition_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; Diet And Nutrition &gt; <b>Therapeutic Diet Master</b> in the redesigned nHIS UI. */
public class TherapeuticDietMaster extends MasterScreen {

    public TherapeuticDietMaster(Page page) { super(page, "Therapeutic Diet Master", "/config/app-masters/diet-therapeutic"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("TD", "Low Sodium Cardiac Diet");
        type("am-Code", lastCode, "Code");
        type("am-Remark", lastRemark, "Description");
        return "Code = " + lastCode + ", Description = " + lastRemark;
    }
}
