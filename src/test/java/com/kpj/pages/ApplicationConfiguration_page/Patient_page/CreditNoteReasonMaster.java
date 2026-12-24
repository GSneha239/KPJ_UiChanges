package com.kpj.pages.ApplicationConfiguration_page.Patient_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; Patient &gt; <b>CreditNoteReasonMaster</b> in the redesigned nHIS UI. */
public class CreditNoteReasonMaster extends MasterScreen {

    public CreditNoteReasonMaster(Page page) { super(page, "CreditNoteReasonMaster", "/masters/common/credit-note-reason"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("CN", "Billing Correction");
        type("cm-code", lastCode, "Code");
        type("cm-desc", lastRemark, "Description");
        return "Code = " + lastCode + ", Description = " + lastRemark;
    }
}
