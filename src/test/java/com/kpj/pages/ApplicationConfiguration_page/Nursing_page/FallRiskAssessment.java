package com.kpj.pages.ApplicationConfiguration_page.Nursing_page;

import com.microsoft.playwright.Page;

/** Application Configuration &gt; Nursing &gt; <b>Assessment</b> in the redesigned nHIS UI. */
public class FallRiskAssessment extends NursingScreen {

    public FallRiskAssessment(Page page) { super(page, "Assessment", "/nursing/config/fall-risk-assessment"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("FR", "Mobility");
        type("fr-code", lastCode, "Code");
        type("fr-desc", lastRemark, "Remark");
        choose("fr-type", "Morse Fall Scale (Adult)", "Assessment Type");
        if (!lineListed("Uses walking aid")) {
            type("fr-hist", "Uses walking aid", "Assessment Parameter");
            type("fr-val", "15", "Value");
            addLine("Uses walking aid", "the assessment parameter");
        }
        return "Code = " + lastCode + ", Remark = " + lastRemark + ", Assessment Type = Morse Fall Scale (Adult), Assessment Parameter = Uses walking aid (15)";
    }
}
