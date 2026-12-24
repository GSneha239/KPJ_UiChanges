package com.kpj.pages.ApplicationConfiguration_page.Location_page;

import com.microsoft.playwright.Page;

/** Application Configuration &gt; Location &gt; <b>Payable Schedule</b> (menu label "Department Schedule") in the redesigned nHIS UI. */
public class PayableScheduleMaster extends LocationScreen {

    public PayableScheduleMaster(Page page) { super(page, "Department Schedule", "/config/location/payable-schedules", "Filter Payable Name"); }

    /** Reads who already has a schedule, because each one can have only one. */
    @Override
    public boolean clickAdd() {
        try { filterBox("Filter Department Name").fill("ACCIDENT & EMERGENCY"); page.waitForTimeout(1200); }
        catch (Exception e) { System.out.println("PayableScheduleMaster.clickAdd: " + e.getMessage()); }
        readUsed(2);
        return super.clickAdd();
    }

    /** Enters a new record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        lastRemark = selectExactly("sc-dept", "ACCIDENT & EMERGENCY", "Department");
        page.waitForTimeout(800);
        lastCode = selectUnused("sc-owner", "Payable");
        String room = selectExactly("sc-cabin", "A-L4-23", "Consultation Room");
        String slots = addSlots("sc-start", "sc-end", "Monday", "Tuesday", "Wednesday");
        return "Department = " + lastRemark + ", Payable = " + lastCode + ", Consultation Room = " + room + ", " + slots;
    }
}
