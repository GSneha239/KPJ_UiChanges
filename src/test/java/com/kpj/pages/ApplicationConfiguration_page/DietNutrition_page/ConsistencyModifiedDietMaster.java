package com.kpj.pages.ApplicationConfiguration_page.DietNutrition_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; Diet And Nutrition &gt; <b>Consistency Modified Diet Master</b> (menu label "Consistency & Texture Modified Diet Master") in the redesigned nHIS UI. */
public class ConsistencyModifiedDietMaster extends MasterScreen {

    public ConsistencyModifiedDietMaster(Page page) { super(page, "Consistency", "/config/app-masters/diet-consistency-texture"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("CD", "Minced and Moist Diet");
        type("am-Code", lastCode, "Code");
        type("am-Remark", lastRemark, "Description");
        return "Code = " + lastCode + ", Description = " + lastRemark;
    }
}
