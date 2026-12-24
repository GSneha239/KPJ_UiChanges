package com.kpj.pages.ApplicationConfiguration_page.MRD_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; MRD &gt; <b>MRD Patient Type</b> in the redesigned nHIS UI. */
public class MRDPatientType extends MasterScreen {

    public MRDPatientType(Page page) { super(page, "MRD Patient Type", "/masters/common/mrd-patient-type"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("PT", "Visiting Patient");
        type("cm-code", lastCode, "Code");
        type("cm-desc", lastRemark, "Description");
        return "Code = " + lastCode + ", Description = " + lastRemark;
    }
}
