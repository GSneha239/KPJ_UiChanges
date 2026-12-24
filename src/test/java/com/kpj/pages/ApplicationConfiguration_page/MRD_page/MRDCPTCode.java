package com.kpj.pages.ApplicationConfiguration_page.MRD_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; MRD &gt; <b>MRD CPT Code</b> in the redesigned nHIS UI. */
public class MRDCPTCode extends MasterScreen {

    public MRDCPTCode(Page page) { super(page, "MRD CPT Code", "/masters/common/mrd-cpt-code"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("", "Office Procedure");
        // CPT codes are five digits long
        lastCode = String.valueOf(java.util.concurrent.ThreadLocalRandom.current().nextInt(10000, 100000));
        type("cm-code", lastCode, "Code");
        type("cm-desc", lastRemark, "Description");
        return "Code = " + lastCode + ", Description = " + lastRemark;
    }
}
