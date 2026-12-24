package com.kpj.pages.Report_page;

import com.kpj.pages.ModuleScreen;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

import java.time.LocalDate;
import java.util.List;

/** Patient Data Extraction; the redesigned menu lists it under Ancillary Services, CRM as "CRM Patient Analysis Report". */
public class PatientDataExtraction extends ModuleScreen {

    public PatientDataExtraction(Page page) { super(page, "Ancillary Services", "CRM", "CRM Patient Analysis Report", "/reports/crm-patient-analysis"); }

    public String enterVisitDates(LocalDate from, LocalDate to) {
        problems.clear();
        try { page.locator("main label").filter(new Locator.FilterOptions().setHasText("Visit Date")).locator("input[type=checkbox]").first().check(new Locator.CheckOptions().setTimeout(8000)); }
        catch (Exception e) { problems.add("Visit Date could not be selected"); }
        page.waitForTimeout(400);
        return "Visit Date selected, From " + pickDate("pa-vf", from, "From") + " To " + pickDate("pa-vt", to, "To");
    }

    public List<String> search() {
        problems.clear();
        if (!click(press("Search").last(), "Search")) return List.of();
        page.waitForTimeout(2000);
        return awaitRows(60000);
    }

    /** The MRNs of the patients on this page. */
    @SuppressWarnings("unchecked")
    public List<String> mrns() {
        return (List<String>) page.evaluate("() => { const n = c => c.textContent.replace(/\\s+/g,' ').trim(), t = [...document.querySelectorAll('main table')].find(x => [...x.querySelectorAll('th')].some(h => n(h) === 'MRN'));"
                + " if (!t) return []; const i = [...t.querySelectorAll('thead tr:first-child th')].findIndex(h => n(h) === 'MRN'); return [...t.querySelectorAll('tbody tr')].filter(r => r.cells.length > 3).map(r => n(r.cells[i])).filter(Boolean); }");
    }

    public List<String> filterByMrn(String mrn) {
        problems.clear();
        try { page.locator("input[aria-label='Filter MRN']").first().fill(mrn, new Locator.FillOptions().setTimeout(8000)); }
        catch (Exception e) { problems.add("the MRN filter of the table could not be used"); }
        page.waitForTimeout(2500);
        return mrns();
    }
}
