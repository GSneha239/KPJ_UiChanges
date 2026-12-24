package com.kpj.pages.ApplicationConfiguration_page.Nursing_page;

import com.microsoft.playwright.Page;

/** Application Configuration &gt; Nursing &gt; <b>Patient Vital</b> (menu label "Patient Vital Master") in the redesigned nHIS UI. */
public class PatientVital extends NursingScreen {

    public PatientVital(Page page) { super(page, "Patient Vital Master", "/nursing/config/patient-vital-master"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("PV", "Resting Pulse");
        type("pv-code", lastCode, "Code");
        type("pv-desc", lastRemark, "Remark");
        type("pv-def", "72", "Default Value");
        type("pv-min", "60", "Min Value");
        type("pv-max", "100", "Max Value");
        return "Code = " + lastCode + ", Remark = " + lastRemark + ", Default Value = 72, Min Value = 60, Max Value = 100";
    }
}
