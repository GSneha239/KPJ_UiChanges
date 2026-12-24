package com.kpj.pages.AncillaryServices_page.MRD_page;

import com.kpj.pages.ModuleScreen;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

/** Ancillary Services &gt; MRD &gt; ICD Entry. */
public class ICDEntry extends ModuleScreen {

    /** Column of the visit table that holds the primary diagnosis. */
    private static final int PRIMARY_ICD = 7;

    /** The discharge dates of the last search. */
    public String lastDates = "";

    public ICDEntry(Page page) { super(page, "Ancillary Services", "MRD", "ICD Entry", "/ancillary/icd-entry"); }

    private Locator visit() { return page.locator("main tbody tr").filter(new Locator.FilterOptions().setHas(page.locator("input[type=checkbox]"))).first(); }

    private Locator primary() { return visit().locator("td").nth(PRIMARY_ICD); }

    public boolean searchVisits(String mrn) {
        problems.clear();
        click(press("All").first(), "All");
        selectDate(page.locator("#icd-sd"));
        lastDates = enterLastYear("icd-from", "icd-to");
        type("icd-mrn", mrn, "MRN");
        click(press("Search").last(), "Search");
        try { visit().waitFor(new Locator.WaitForOptions().setTimeout(20000)); page.waitForTimeout(1000); }
        catch (Exception e) { problems.add("no visit is listed for MRN " + mrn); }
        return ok();
    }

    public String visitNumber() { return visit().locator("td").nth(2).innerText().trim(); }

    public String primaryDiagnosis() { return primary().innerText().replaceAll("\\s+", " ").replace("×", "").trim(); }

    /** Replaces the primary diagnosis of the first visit with another one and returns the entry selected. */
    public String changePrimaryDiagnosis() {
        problems.clear();
        String now = primaryDiagnosis().toLowerCase(), wanted = now.contains("asthma") ? "Cholera" : now.contains("cholera") ? "Dengue" : "Asthma";
        try {
            Locator tick = visit().locator("input[type=checkbox]").first();
            if (!tick.isChecked()) tick.check(new Locator.CheckOptions().setTimeout(8000));
            for (int i = 0; i < 5 && primary().locator("button.rm").count() > 0; i++) { primary().locator("button.rm").first().click(); page.waitForTimeout(400); }
            primary().locator("input.launch").first().click(new Locator.ClickOptions().setTimeout(8000));
            page.locator("#icdPickerSearch").fill(wanted, new Locator.FillOptions().setTimeout(10000));
            Locator entry = page.locator("[role=dialog] .pk-item").filter(new Locator.FilterOptions().setHasText(java.util.regex.Pattern.compile(wanted, java.util.regex.Pattern.CASE_INSENSITIVE))).first();
            entry.waitFor(new Locator.WaitForOptions().setTimeout(20000));
            entry.click();
            page.waitForTimeout(800);
            if (page.locator("[role=dialog]:visible").count() > 0) dialogButton("OK|Select|Done|Close").click(new Locator.ClickOptions().setTimeout(5000));
        } catch (Exception e) { System.out.println("ICDEntry: " + e.getMessage()); problems.add("the diagnosis \"" + wanted + "\" could not be selected"); }
        String chosen = primaryDiagnosis();
        if (ok() && !chosen.toLowerCase().contains(wanted.toLowerCase())) problems.add("the Primary ICD shows \"" + chosen + "\"");
        return chosen;
    }

    public String saveVisits() { return save(press("Save").last(), "Save"); }

    public void clear() { click(press("Clear").last(), "Clear"); page.waitForTimeout(1000); }
}
