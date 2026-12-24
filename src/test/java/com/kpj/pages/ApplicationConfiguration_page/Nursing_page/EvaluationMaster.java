package com.kpj.pages.ApplicationConfiguration_page.Nursing_page;

import com.microsoft.playwright.Page;

/** Application Configuration &gt; Nursing &gt; <b>Evaluation Master</b> in the redesigned nHIS UI. */
public class EvaluationMaster extends NursingScreen {

    public EvaluationMaster(Page page) { super(page, "Evaluation Master", "/nursing/config/evaluation-master"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("EV", "Skin remains intact");
        type("nc-Code", lastCode, "Code");
        type("nc-EvaluationDesc", lastRemark, "Evaluation Description");
        String linked = pickSuggestion(page.locator("#nc-InterventionID"), "intervention", "intervention Test", "Intervention Description");
        return "Code = " + lastCode + ", Evaluation Description = " + lastRemark + ", Intervention Description = " + linked;
    }
}
