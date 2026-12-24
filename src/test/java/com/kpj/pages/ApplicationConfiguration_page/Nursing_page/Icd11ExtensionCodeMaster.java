package com.kpj.pages.ApplicationConfiguration_page.Nursing_page;

import com.microsoft.playwright.Page;

/** Application Configuration &gt; Nursing &gt; <b>ICD11 Extension Code Master</b> (menu label "ICD-11 Extension Code Master") in the redesigned nHIS UI. */
public class Icd11ExtensionCodeMaster extends NursingScreen {

    public Icd11ExtensionCodeMaster(Page page) { super(page, "ICD-11 Extension Code Master", "/nursing/config/icd11-extension-code"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("XT", "Very mild");
        type("nc-code", lastCode, "Code");
        type("nc-description", lastRemark, "Description");
        choose("nc-icd11axisid", "Severity", "Axis Type");
        choose("nc-whoreleaseversion", "2024-01", "WHO Release Version");
        return "Extension Code = " + lastCode + ", Axis Type = Severity, WHO Release Version = 2024-01, Description = " + lastRemark;
    }
}
