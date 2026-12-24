package com.kpj.pages.ApplicationConfiguration_page.Location_page;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.SelectOption;

import java.time.DayOfWeek;
import java.time.temporal.TemporalAdjusters;

/** Application Configuration &gt; Location &gt; <b>Payable Roster</b> in the redesigned nHIS UI. */
public class PayableRoster extends LocationScreen {

    private String station = "";

    public PayableRoster(Page page) { super(page, "Payable Roster", "/config/location/payable-roster", ""); }

    private Locator inRow(String label) { return page.locator("main tbody [aria-label^='" + label + "']").first(); }

    /** Searches the staff on duty on a Monday: the Staff Schedule test gives its staff a Monday slot. */
    public String search() {
        problems.clear();
        lastRemark = pickDate("pr-date", randomDayAhead(350).with(TemporalAdjusters.next(DayOfWeek.MONDAY)), "Date");
        selectExactly("pr-loc", LOCATION, "Location");
        String department = selectExactly("pr-dept", "ACCIDENT & EMERGENCY", "Department");
        clickSearch();
        int people = page.locator("main tbody input[aria-label^='Select ']").count();
        if (ok() && people == 0) problems.add("nobody is on duty in " + department + " on " + lastRemark + ". Please run the Staff Schedule test first, which adds a Monday schedule");
        return "Date = " + lastRemark + " (Monday), Location = " + LOCATION + ", Department = " + department + ": " + people + " on duty";
    }

    private void clickSearch() {
        try {
            button("Search").click(new Locator.ClickOptions().setTimeout(8000));
            page.waitForTimeout(3000);
        } catch (Exception e) { problems.add("the Search button could not be clicked"); }
    }

    public String fillDetails() {
        problems.clear();
        try {
            lastCode = inRow("Select ").getAttribute("aria-label").substring("Select ".length()).replaceAll("\\s+", " ").trim();
            inRow("Select ").check(new Locator.CheckOptions().setTimeout(8000));
            inRow("On call:").check(new Locator.CheckOptions().setTimeout(8000));
            inRow("Nursing station for").selectOption(new SelectOption().setIndex(1), new Locator.SelectOptionOptions().setTimeout(8000));
            station = selectedStation();
        } catch (Exception e) { problems.add("the record could not be selected in the roster"); }
        return "Selected " + lastCode + ", On Call, Nursing Station = " + station;
    }

    private String selectedStation() { return String.valueOf(inRow("Nursing station for").evaluate("s => s.selectedOptions[0].text.trim()")); }

    /** Searches the same date again and reads the saved line back. */
    @Override
    public String findSavedRow() {
        clickSearch();
        try {
            boolean saved = inRow("Select ").isChecked() && inRow("On call:").isChecked() && station.equals(selectedStation());
            return saved ? lastCode + " | " + lastRemark + " | On Call | " + station : "";
        } catch (Exception e) { return ""; }
    }
}
