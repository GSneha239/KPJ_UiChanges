package com.kpj.pages.ApplicationConfiguration_page.Location_page;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.SelectOption;

import java.time.LocalDate;
import java.util.List;

/** Application Configuration &gt; Location &gt; <b>Unavailable Schedule</b> in the redesigned nHIS UI. */
public class UnavailableSchedule extends LocationScreen {

    public UnavailableSchedule(Page page) { super(page, "Unavailable Schedule", "/config/location/unavailable-schedules", "Filter Department"); }

    /** The table stays empty until its own Schedule Type is selected. */
    private void listDepartments() {
        try {
            page.locator("main select#un-type").selectOption(new SelectOption().setLabel("Department"), new Locator.SelectOptionOptions().setTimeout(10000));
            page.waitForTimeout(2500);
        } catch (Exception e) { problems.add("Schedule Type Department could not be selected above the table"); }
    }

    @Override
    public boolean clickAdd() {
        listDepartments();
        readUsed(1);
        return super.clickAdd();
    }

    @Override
    public String findSavedRow() {
        for (int i = 0; i < 40 && !onScreen(); i++) page.waitForTimeout(250);
        page.waitForTimeout(1000);
        listDepartments();
        return super.findSavedRow();
    }

    /** Enters a new record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        selectExactly("un-type", "Department", "Schedule Type");
        lastCode = selectUnused("un-dept", "Department");
        lastRemark = "KPJ Damansara Specialist Hospital";
        LocalDate date = randomDayAhead(360);
        String day = pickDate("un-from", date, "From Date");
        pickDate("un-to", date, "To Date");
        type("un-st", "09:00", "Start Time");
        type("un-et", "17:00", "End Time");
        if (tableRows().stream().noneMatch(r -> r.contains("09:00 AM"))) clickAddLine("the unavailable date");
        if (ok() && tableRows().stream().noneMatch(r -> r.contains("09:00 AM"))) problems.add("the date is not listed after clicking Add");
        return "Schedule Type = Department, Department = " + lastCode + ", From Date and To Date = " + day + ", Time = 09:00 AM to 05:00 PM";
    }
}
