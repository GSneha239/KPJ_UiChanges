package com.kpj.pages.ApplicationConfiguration_page.BloodBank_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Page;

/** Application Configuration &gt; Blood Bank &gt; <b>Adverse Reaction Master</b> in the redesigned nHIS UI. */
public class AdverseReactionMaster extends MasterScreen {

    public AdverseReactionMaster(Page page) { super(page, "Adverse Reaction Master", "/config/app-masters/blood-bank-adverse-reaction"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("AR", "Fever after transfusion");
        type("am-Code", lastCode, "Code");
        type("am-Description", lastRemark, "Remark");
        type("am-Comment", "Monitor the patient", "Comment");
        return "Code = " + lastCode + ", Remark = " + lastRemark + ", Comment = Monitor the patient";
    }
}
