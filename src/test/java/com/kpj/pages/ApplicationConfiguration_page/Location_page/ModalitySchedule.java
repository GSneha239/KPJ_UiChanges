package com.kpj.pages.ApplicationConfiguration_page.Location_page;

import com.microsoft.playwright.Page;

import java.util.List;

/** Application Configuration &gt; Location &gt; <b>Modality Schedule</b> in the redesigned nHIS UI. */
public class ModalitySchedule extends LocationScreen {

    public ModalitySchedule(Page page) { super(page, "Modality Schedule", "/config/location/modality-schedules", "Filter Modality Name"); }

    /** Reads who already has a schedule, because each one can have only one. */
    @Override
    public boolean clickAdd() {
        try { filterBox("Filter Department Name").fill("CLINICAL RADIOLOGY"); page.waitForTimeout(1200); }
        catch (Exception e) { System.out.println("ModalitySchedule.clickAdd: " + e.getMessage()); }
        readUsed(2);
        return super.clickAdd();
    }

    /** Enters a new record; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        lastRemark = selectExactly("sc-dept", "CLINICAL RADIOLOGY", "Department");
        page.waitForTimeout(800);
        List<String> free = options("sc-owner", "Modality");
        free.removeAll(used);
        if (free.isEmpty()) { problems.add("every modality of CLINICAL RADIOLOGY already has a schedule. Please run the Modality test (Investigation) first, which adds a new modality"); return ""; }
        lastCode = selectExactly("sc-owner", random(free), "Modality");
        used.add(lastCode);
        return "Department = " + lastRemark + ", Modality = " + lastCode + ", " + addSlots("sc-start", "sc-end", "Monday", "Tuesday");
    }
}
