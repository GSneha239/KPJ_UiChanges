package com.kpj.pages.ApplicationConfiguration_page.Nursing_page;

import com.microsoft.playwright.Page;

/** Application Configuration &gt; Nursing &gt; <b>Intervention Master</b> in the redesigned nHIS UI. */
public class InterventionMaster extends NursingScreen {

    public InterventionMaster(Page page) { super(page, "Intervention Master", "/nursing/config/intervention-master"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("IV", "Turn Patient");
        type("nc-Code", lastCode, "Code");
        type("nc-InterventionDesc", lastRemark, "Intervention Description");
        String linked = pickSuggestion(page.locator("#nc-OutcomeID"), "hydration", "Improved hydration status", "Outcome Description");
        return "Code = " + lastCode + ", Intervention Description = " + lastRemark + ", Outcome Description = " + linked;
    }
}
