package com.kpj.pages.ApplicationConfiguration_page.Patient_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; Patient &gt; <b>CreditNoteCodePaymodeMaster</b> in the redesigned nHIS UI. */
public class CreditNoteCodePaymode extends MasterScreen {

    public CreditNoteCodePaymode(Page page) { super(page, "CreditNoteCodePaymodeMaster", "/masters/common/credit-note-code-paymode"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("CM", "Cheque Refund");
        type("cm-code", lastCode, "Code");
        type("cm-desc", lastRemark, "Description");
        return "Code = " + lastCode + ", Description = " + lastRemark;
    }
}
