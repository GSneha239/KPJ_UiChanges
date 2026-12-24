package com.kpj.pages.ApplicationConfiguration_page.MRD_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; MRD &gt; <b>MRD Deficiency CheckList</b> (menu label "MRD Deficiency Check List") in the redesigned nHIS UI. */
public class MRDDeficiencyCheckList extends MasterScreen {

    public MRDDeficiencyCheckList(Page page) { super(page, "MRD Deficiency Check List", "/masters/common/mrd-deficiency-checklist"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("DC", "Referral Letter Attached");
        type("cm-code", lastCode, "Code");
        type("cm-desc", lastRemark, "Description");
        return "Code = " + lastCode + ", Description = " + lastRemark;
    }
}
