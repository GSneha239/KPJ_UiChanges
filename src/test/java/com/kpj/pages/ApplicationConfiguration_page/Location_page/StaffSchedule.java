package com.kpj.pages.ApplicationConfiguration_page.Location_page;

import com.microsoft.playwright.Page;

/** Application Configuration &gt; Location &gt; <b>Staff Schedule</b> in the redesigned nHIS UI. */
public class StaffSchedule extends LocationScreen {

    public StaffSchedule(Page page) { super(page, "Staff Schedule", "/config/location/staff-schedules", "Filter Staff Name"); }

    /** Reads who already has a schedule, because each one can have only one. */
    @Override
    public boolean clickAdd() {
        try { filterBox("Filter Department Name").fill("ACCIDENT & EMERGENCY"); page.waitForTimeout(1200); }
        catch (Exception e) { System.out.println("StaffSchedule.clickAdd: " + e.getMessage()); }
        readUsed(2);
        return super.clickAdd();
    }

    /** Enters a new record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        lastRemark = selectExactly("sc-dept", "ACCIDENT & EMERGENCY", "Department");
        page.waitForTimeout(800);
        lastCode = selectUnused("sc-owner", "Staff");
        String room = selectExactly("sc-cabin", "A-L4-23", "Consultation Room");
        String station = select("sc-ns", "Audiology", "Nursing Station");
        String slots = addSlots("sc-start", "sc-end", "Monday");
        return "Department = " + lastRemark + ", Staff = " + lastCode + ", Consultation Room = " + room + ", Nursing Station = " + station + ", " + slots;
    }
}
