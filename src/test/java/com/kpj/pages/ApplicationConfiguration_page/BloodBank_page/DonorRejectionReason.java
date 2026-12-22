package com.kpj.pages.ApplicationConfiguration_page.BloodBank_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; Blood Bank &gt; <b>Donor Rejection Reason</b> in the redesigned nHIS UI. */
public class DonorRejectionReason extends MasterScreen {

    public DonorRejectionReason(Page page) { super(page, "Donor Rejection Reason", "/masters/common/donor-rejection-reason"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("DRR", "Low Haemoglobin");
        type("cm-code", lastCode, "Code");
        type("cm-desc", lastRemark, "Remark");
        return "Code = " + lastCode + ", Remark = " + lastRemark;
    }
}
