package com.kpj.pages.ApplicationConfiguration_page.Nursing_page;

import com.microsoft.playwright.Page;

/** Application Configuration &gt; Nursing &gt; <b>Medication Time Master</b> in the redesigned nHIS UI. */
public class MedicationTimeMaster extends NursingScreen {

    public MedicationTimeMaster(Page page) { super(page, "Medication Time Master", "/nursing/config/medication-time"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("MD", "Evening Round");
        type("nc-code", lastCode, "Code");
        type("nc-description", lastRemark, "Description");
        type("nc-shortdesc", "Evening", "Short Description");
        type("nc-baxter", "EVE", "Baxter");
        return "Code = " + lastCode + ", Description = " + lastRemark + ", Short Description = Evening, Baxter = EVE";
    }
}
