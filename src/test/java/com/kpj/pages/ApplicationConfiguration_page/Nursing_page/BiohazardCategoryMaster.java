package com.kpj.pages.ApplicationConfiguration_page.Nursing_page;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; Nursing &gt; <b>Biohazard Category Master</b> in the redesigned nHIS UI. */
public class BiohazardCategoryMaster extends NursingScreen {

    public BiohazardCategoryMaster(Page page) { super(page, "Biohazard Category Master", "/nursing/config/biohazard-category"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("BZ", "Blood borne pathogen");
        typeIn(box("dxs-code", 0), lastCode, "Code");
        typeIn(box("dxs-desc", 0), lastRemark, "Remark");
        try { page.locator("main input[type=radio]").first().check(new Locator.CheckOptions().setTimeout(8000)); }
        catch (Exception e) { problems.add("Patient could not be selected"); }
        choose("dxs-ver", "ICD10", "ICD Version");
        if (!lineListed("Cholera")) { pickSuggestion(box("dxs-code", 1), "A00", "Cholera", "Diagnosis Code"); addLine("Cholera", "the diagnosis"); }
        return "Code = " + lastCode + ", Remark = " + lastRemark + ", Applicability = Patient, ICD Version = ICD10, Diagnosis = A00 Cholera";
    }
}
