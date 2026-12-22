package com.kpj.pages.ApplicationConfiguration_page.CSSD_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; CSSD Configuration &gt; <b>Sterilization Type</b> in the redesigned nHIS UI. */
public class SterilizationType extends MasterScreen {

    public SterilizationType(Page page) { super(page, "Sterilization Type", "/masters/common/sterilization-type"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("ST", "Vaporized Peroxide Cycle");
        type("cm-code", lastCode, "Code");
        type("cm-desc", lastRemark, "Sterilization Type");
        type("cm-tat", "60", "Standard TAT (Mins)");
        type("cm-th", "80", "Alert Threshold (%)");
        return "Code = " + lastCode + ", Sterilization Type = " + lastRemark + ", Standard TAT (Mins) = 60, Alert Threshold (%) = 80";
    }
}
