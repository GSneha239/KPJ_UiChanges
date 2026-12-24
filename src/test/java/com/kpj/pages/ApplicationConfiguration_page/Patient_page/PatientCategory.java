package com.kpj.pages.ApplicationConfiguration_page.Patient_page;

import com.microsoft.playwright.Page;

/** Application Configuration &gt; Patient &gt; <b>Patient Category</b> in the redesigned nHIS UI. */
public class PatientCategory extends PatientScreen {

    public PatientCategory(Page page) { super(page, "Patient Category", "/config/app-masters/case-category"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("CC", "Corporate");
        type("cc-code", lastCode, "Code");
        type("cc-desc", lastRemark, "Description");
        choose("cc-tariff", "Tariff 99", "Pricing Policy");
        return "Code = " + lastCode + ", Description = " + lastRemark + ", Pricing Policy = Tariff 99";
    }
}
