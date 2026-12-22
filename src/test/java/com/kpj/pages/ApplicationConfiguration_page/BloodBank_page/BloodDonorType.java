package com.kpj.pages.ApplicationConfiguration_page.BloodBank_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; Blood Bank &gt; <b>Blood Donor Type</b> in the redesigned nHIS UI. */
public class BloodDonorType extends MasterScreen {

    public BloodDonorType(Page page) { super(page, "Blood Donor Type", "/masters/common/blood-donor-type"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("BDT", "Autologous Donor");
        type("cm-code", lastCode, "Code");
        type("cm-desc", lastRemark, "Remark");
        return "Code = " + lastCode + ", Remark = " + lastRemark;
    }
}
