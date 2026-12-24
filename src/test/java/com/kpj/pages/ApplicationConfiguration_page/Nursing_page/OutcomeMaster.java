package com.kpj.pages.ApplicationConfiguration_page.Nursing_page;

import com.microsoft.playwright.Page;

/** Application Configuration &gt; Nursing &gt; <b>Outcome Master</b> in the redesigned nHIS UI. */
public class OutcomeMaster extends NursingScreen {

    public OutcomeMaster(Page page) { super(page, "Outcome Master", "/nursing/config/outcome-master"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("OM", "Better Sleep");
        type("nc-Code", lastCode, "Code");
        type("nc-OutcomeDesc", lastRemark, "Outcome Description");
        String linked = pickSuggestion(page.locator("#nc-DiagnosisID"), "pain", "Acute Pain", "Diagnosis Description");
        return "Code = " + lastCode + ", Outcome Description = " + lastRemark + ", Diagnosis Description = " + linked;
    }
}
