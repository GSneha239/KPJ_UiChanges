package com.kpj.pages.ApplicationConfiguration_page.Location_page;

import com.microsoft.playwright.Page;

import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.Locale;

/** Application Configuration &gt; Location &gt; <b>Sub Department Schedule</b> in the redesigned nHIS UI. */
public class SubDepartmentSchedule extends LocationScreen {

    public SubDepartmentSchedule(Page page) { super(page, "Sub Department Schedule", "/config/location/subdepartment-schedules", "Filter From Date"); }

    /** Enters a new record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        selectExactly("sds-dept", "ALLIED HEALTH", "Department");
        lastRemark = selectExactly("sds-sub", "AHealth", "Sub Department");
        page.waitForTimeout(800);
        String payable = selectUnused("sds-pay", "Payable");
        // a new date on every run
        LocalDate date = randomDayAhead(360);
        lastCode = pickDate("sds-from", date, "From Date");
        pickDate("sds-to", date, "To Date");
        String day = date.getDayOfWeek().getDisplayName(TextStyle.FULL, Locale.ENGLISH);
        return "Department = ALLIED HEALTH, Sub Department = " + lastRemark + ", Payable = " + payable + ", From Date and To Date = " + lastCode + ", " + addSlots("sds-st", "sds-et", day);
    }
}
