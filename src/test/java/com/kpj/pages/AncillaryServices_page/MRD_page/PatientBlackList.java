package com.kpj.pages.AncillaryServices_page.MRD_page;

import com.kpj.pages.ModuleScreen;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

import java.util.List;

/** Ancillary Services &gt; MRD &gt; Patient Black List. */
public class PatientBlackList extends ModuleScreen {

    /** The date range of the last search. */
    public String lastDates = "";

    public PatientBlackList(Page page) { super(page, "Ancillary Services", "MRD", "Patient Black List", "/ancillary/patient-black-list"); }

    /** The reasons and the records arrive a moment after the form. */
    @Override
    public boolean navigateViaMenu() {
        if (!super.navigateViaMenu()) return false;
        for (int i = 0; i < 80 && (page.locator("#blReason option").count() < 2 || tableRows().isEmpty()); i++) page.waitForTimeout(250);
        return true;
    }

    private Locator blacklisted() { return page.locator("main label").filter(new Locator.FilterOptions().setHasText("Patient Blacklist")).locator("input[type=checkbox]").first(); }

    public String fill(String mrn, String remark) {
        problems.clear();
        type("blMrn", mrn, "MRN");
        click(press("Find Patient").first(), "Find Patient");
        for (int i = 0; i < 40 && page.locator("#blName").inputValue().isBlank(); i++) page.waitForTimeout(250);
        if (page.locator("#blName").inputValue().isBlank()) problems.add("patient " + mrn + " was not found");
        page.waitForTimeout(800);
        // the screen refuses a patient registered without an identity number
        if (page.locator("#blNric").inputValue().replaceAll("[^A-Za-z0-9]", "").isEmpty()) type("blNric", "900101006370", "NRIC / Passport");
        String dates = enterLastYear("blFrom", "blTo");
        choose("blReason", "Disruptive Behavior", "Blacklist Reason");
        choose("blLoc", "KPJ DAMANSARA SPECIALIST HOSPITAL", "Location");
        try { blacklisted().check(new Locator.CheckOptions().setTimeout(8000)); } catch (Exception e) { problems.add("Patient Blacklist could not be selected"); }
        type("blRemark", remark, "Blacklist Remark");
        return dates + " (1 year), MRN " + mrn + ", Reason Disruptive Behavior, Location KPJ DAMANSARA SPECIALIST HOSPITAL, Patient Blacklist selected, Remark " + remark;
    }

    public String submit() { return save(press("Submit").first(), "Submit"); }

    /** Opens the screen again, so the list is read fresh from the server. */
    public boolean reopen() {
        try { com.kpj.pages.SidebarMenu.open(page, module, group, "/ancillary/icd-entry"); page.waitForTimeout(2000); } catch (Exception e) { return false; }
        return navigateViaMenu();
    }

    /** Searches with the screen's own Search button: the last 1 year and the MRN. Returns the row found, or "". */
    public String searchLastYear(String mrn) {
        begin();
        lastDates = enterLastYear("blFrom", "blTo");
        type("blMrn", mrn, "MRN");
        if (!ok() || !click(press("Search").last(), "Search")) return "";
        page.waitForTimeout(2500);
        for (int i = 0; i < 20; i++) {
            List<String> rows = tableRows();
            if (!rows.isEmpty() && rows.stream().allMatch(r -> r.contains(mrn))) return rows.get(0);
            page.waitForTimeout(500);
        }
        problems.add(tableRows().isEmpty() ? "no record is listed" : "the list also shows other patients");
        return "";
    }

    /** What the Blacklisted column shows for this MRN ("" when the patient is not listed). */
    public String blacklistedColumn(String mrn) {
        if (find(mrn).isEmpty()) return "";
        List<String> values = column("Blacklisted");
        return values.isEmpty() ? "" : values.get(0);
    }

    /** The row of the table for this MRN, or "". */
    public String find(String mrn) {
        for (int i = 0; i < 4; i++) {
            for (String row : searchInTable(mrn)) if (row.contains(mrn)) return row;
            page.waitForTimeout(700);
        }
        return "";
    }

    /** Opens the listed record and returns the remark it holds. */
    public String editAndReadRemark() {
        problems.clear();
        click(press("Edit").first(), "Edit");
        for (int i = 0; i < 20 && page.locator("#blRemark").inputValue().isBlank(); i++) page.waitForTimeout(250);
        return page.locator("#blRemark").inputValue();
    }

    public String unblock(String reason) {
        try { blacklisted().uncheck(new Locator.UncheckOptions().setTimeout(8000)); } catch (Exception e) { problems.add("Patient Blacklist could not be cleared"); }
        type("blUnblock", reason, "Unblocked Reason");
        return submit();
    }
}
