package com.kpj.pages.ApplicationConfiguration_page.Location_page;

import com.microsoft.playwright.Page;

import java.util.List;

/** Application Configuration &gt; Location &gt; <b>Department Schedule</b> in the redesigned nHIS UI. */
public class DepartmentSchedule extends LocationScreen {

    public DepartmentSchedule(Page page) { super(page, "Department Schedule", "/config/location/department-schedules", "Filter Department Name"); }

    /** Reads who already has a schedule, because each one can have only one. */
    @Override
    public boolean clickAdd() {
        readUsed(1);
        return super.clickAdd();
    }

    /** Enters a new record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        // a department can have one schedule; the ones added by the Department test are taken first
        List<String> free = options("sc-dept", "Department");
        free.removeAll(used);
        List<String> added = free.stream().filter(d -> d.startsWith("Day Surgery")).toList();
        if (free.isEmpty()) { problems.add("every department already has a schedule. Please run the Department test first, which adds a new department"); return ""; }
        lastCode = selectExactly("sc-dept", random(added.isEmpty() ? free : added), "Department");
        used.add(lastCode);
        lastRemark = LOCATION;
        return "Department = " + lastCode + ", " + addSlots("sc-start", "sc-end", "Monday", "Tuesday", "Wednesday");
    }
}
