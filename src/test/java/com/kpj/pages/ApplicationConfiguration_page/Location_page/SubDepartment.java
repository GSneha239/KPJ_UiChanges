package com.kpj.pages.ApplicationConfiguration_page.Location_page;

import com.microsoft.playwright.Page;

/** Application Configuration &gt; Location &gt; <b>Sub Department</b> in the redesigned nHIS UI. */
public class SubDepartment extends LocationScreen {

    public SubDepartment(Page page) { super(page, "Sub Department", "/config/location/sub-departments", "Filter Sub Department Code"); }

    /** Enters a new record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("SD", "Day Care Unit");
        type("sd-code", lastCode, "Code");
        type("sd-name", lastRemark, "Sub Department");
        String department = selectExactly("sd-dept", "ACCIDENT & EMERGENCY", "Department");
        String hod = selectExactly("sd-hod", "Doctor 1", "Default HOD");
        type("sd-slot", "15", "Time Slot(Min)");
        return "Code = " + lastCode + ", Sub Department = " + lastRemark + ", Department = " + department + ", Default HOD = " + hod + ", Time Slot = 15 minutes";
    }
}
