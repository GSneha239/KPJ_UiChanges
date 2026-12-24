package com.kpj.pages;

import com.microsoft.playwright.Page;

import java.util.List;

/** The patient lists with a From/To date, MRN and department filter (Queue Management, Occupancy List). */
public class VisitListScreen extends ModuleScreen {

    protected final String prefix;

    /** @param prefix the start of the ids of the filter boxes, e.g. "oq" for "oq-from" */
    public VisitListScreen(Page page, String module, String group, String name, String path, String prefix) {
        super(page, module, group, name, path);
        this.prefix = prefix;
    }

    @Override
    public byte[] picture() { return tallPicture(); }

    /** The dates the filter holds now, "24/12/2025 to 24/12/2026". */
    public String datesShown() { return page.locator("#" + prefix + "-from").inputValue() + " to " + page.locator("#" + prefix + "-to").inputValue(); }

    public String enterDates() {
        problems.clear();
        String dates = enterLastYear(prefix + "-from", prefix + "-to");
        // the list opens for one department only
        choose(prefix + "-dep", "--Select--", "Department");
        return dates + " (1 year) entered, for all departments";
    }

    public List<String> search() {
        problems.clear();
        if (!click(press("Search").last(), "Search")) return List.of();
        page.waitForTimeout(2500);
        List<String> rows = awaitRows(20000);
        if (rows.isEmpty() && click(press("Search").last(), "Search")) rows = awaitRows(20000); // the page refreshes itself and can replace the result
        return rows;
    }

    public List<String> searchByMrn(String mrn) {
        problems.clear();
        type(prefix + "-mrn", mrn, "MRN");
        return ok() ? search() : List.of();
    }

    public void clearTableSearch() { searchInTable(""); }
}
