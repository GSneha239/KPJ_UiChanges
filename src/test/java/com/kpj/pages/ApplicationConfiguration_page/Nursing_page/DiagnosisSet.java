package com.kpj.pages.ApplicationConfiguration_page.Nursing_page;

import com.microsoft.playwright.Page;

/** Application Configuration &gt; Nursing &gt; <b>Diagnosis Set</b> in the redesigned nHIS UI. */
public class DiagnosisSet extends NursingScreen {

    public DiagnosisSet(Page page) { super(page, "Diagnosis Set", "/nursing/config/diagnosis-set"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("DS", "Bowel Infection Set");
        typeIn(box("dxs-code", 0), lastCode, "Diagnosis Set Code");
        typeIn(box("dxs-desc", 0), lastRemark, "Diagnosis Set Description");
        if (!lineListed("Cholera")) { pickSuggestion(box("dxs-code", 1), "A00", "Cholera", "Diagnosis Code"); addLine("Cholera", "the diagnosis"); }
        return "Diagnosis Set Code = " + lastCode + ", Description = " + lastRemark + ", Diagnosis = A00 Cholera";
    }
}
