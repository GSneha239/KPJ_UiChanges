package com.kpj.pages.ApplicationConfiguration_page.Nursing_page;

import com.microsoft.playwright.Page;

/** Application Configuration &gt; Nursing &gt; <b>Vaccination Schedule</b> (menu label "Vaccine Schedule Master") in the redesigned nHIS UI. */
public class VaccineScheduleMaster extends NursingScreen {

    public VaccineScheduleMaster(Page page) { super(page, "Vaccine Schedule Master", "/nursing/config/vaccine-schedule"); }

    /** Enters a new, unique record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("", "Travel Vaccines");
        lastCode = lastRemark;
        lastRemark = "Hepatitis A";
        type("vs-name", lastCode, "Schedule Name");
        type("vs-age", "30", "Age (In Days)");
        type("vs-vac", lastRemark, "Vaccination Name");
        addLine("Hepatitis A", "the vaccine");
        return "Schedule Name = " + lastCode + ", Age = 30 days, Vaccination Name = " + lastRemark;
    }
}
