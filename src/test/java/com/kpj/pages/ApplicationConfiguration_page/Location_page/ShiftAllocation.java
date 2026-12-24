package com.kpj.pages.ApplicationConfiguration_page.Location_page;

import com.microsoft.playwright.Page;

import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;

/** Application Configuration &gt; Location &gt; <b>Shift Allocation</b> (menu label "Employee Shift Allocation") in the redesigned nHIS UI. */
public class ShiftAllocation extends LocationScreen {

    public ShiftAllocation(Page page) { super(page, "Employee Shift Allocation", "/config/location/shift-allocation", "Filter Opening Balance"); }

    /** Enters a new record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        selectExactly("sa-loc", LOCATION, "Location");
        page.waitForTimeout(600);
        String shift = selectExactly("sa-shift", random(List.of("Morning Shift", "Afternoon Shift", "Night Shift")), "Shift");
        lastCode = String.valueOf(ThreadLocalRandom.current().nextInt(1001, 99999));
        type("sa-bal", lastCode, "Opening Balance");
        LocalDate date = randomDayAhead(360);
        String day = pickDate("sa-from", date, "From Date");
        pickDate("sa-to", date, "To Date");
        lastRemark = date.getDayOfWeek().getDisplayName(TextStyle.FULL, Locale.ENGLISH);
        selectDays(lastRemark);
        return "Location = " + LOCATION + ", Shift = " + shift + ", Opening Balance = " + lastCode + ", From Date and To Date = " + day + ", Day = " + lastRemark;
    }
}
