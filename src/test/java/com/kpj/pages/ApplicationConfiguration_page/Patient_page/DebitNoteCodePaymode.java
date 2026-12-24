package com.kpj.pages.ApplicationConfiguration_page.Patient_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; Patient &gt; <b>Debit Note Code Paymode</b> in the redesigned nHIS UI. */
public class DebitNoteCodePaymode extends MasterScreen {

    public DebitNoteCodePaymode(Page page) { super(page, "Debit Note Code Paymode", "/masters/common/debit-note-code-paymode"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("DM", "Extra Charges");
        type("cm-code", lastCode, "Code");
        type("cm-desc", lastRemark, "Description");
        return "Code = " + lastCode + ", Description = " + lastRemark;
    }
}
