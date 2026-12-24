package com.kpj.pages.ApplicationConfiguration_page.Patient_page;

import com.microsoft.playwright.Page;

/** Application Configuration &gt; Patient &gt; <b>Patient Type</b> in the redesigned nHIS UI. */
public class PatientType extends PatientScreen {

    public PatientType(Page page) { super(page, "Patient Type", "/config/app-masters/patient-source"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("PS", "Clinic Referral");
        type("am-Code", lastCode, "Code");
        type("am-Description", lastRemark, "Description");
        String template = chooseFirst("am-ConcessionTemplateID", "Concession Template");
        return "Code = " + lastCode + ", Description = " + lastRemark + ", Concession Template = " + template;
    }
}
