package com.kpj.pages.ApplicationConfiguration_page.BloodBank_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; Blood Bank &gt; <b>Blood Discard Reason</b> in the redesigned nHIS UI. */
public class BloodDiscardReason extends MasterScreen {

    public BloodDiscardReason(Page page) { super(page, "Blood Discard Reason", "/masters/common/blood-discard-reason"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("BDR", "Clotted Bag");
        type("cm-code", lastCode, "Code");
        type("cm-desc", lastRemark, "Remark");
        return "Code = " + lastCode + ", Remark = " + lastRemark;
    }
}
