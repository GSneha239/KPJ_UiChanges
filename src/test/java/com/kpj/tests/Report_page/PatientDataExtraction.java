package com.kpj.tests.Report_page;

import com.kpj.tests.ModuleFlow;

import java.time.LocalDate;
import java.util.List;

/** Report Console &gt; Patient Data Extraction: searches 1 year of visits and filters one patient in the table. Read-only: no mail or SMS is sent. */
public class PatientDataExtraction extends ModuleFlow {

    public PatientDataExtraction() { super("Report_PatientDataExtraction"); }

    public static void main(String[] args) { PatientDataExtraction t = new PatientDataExtraction(); try { t.run(); } finally { t.stop(); } }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Report - Patient Data Extraction", "Ancillary Services > CRM > CRM Patient Analysis Report (Patient Data Extraction)",
                "Search the patients who visited in the last 1 year and filter one of them in the table. Nothing is saved or sent.");
        signIn();
        com.kpj.pages.Report_page.PatientDataExtraction screen = new com.kpj.pages.Report_page.PatientDataExtraction(page);
        if (!open(screen)) return;

        LocalDate to = LocalDate.now();
        String dates = screen.enterVisitDates(to.minusYears(1), to);
        if (!check(screen, "Enter the Visit Date range", "Select Visit Date and enter a date range of 1 year", "The dates are accepted", screen.ok(), dates, "The dates were not accepted.")) return;

        List<String> rows = screen.search();
        List<String> mrns = screen.mrns();
        if (!check(screen, "Click Search", "Click Search", "The patients are listed", !mrns.isEmpty(), mrns.size() + " patients on this page (" + screen.pager() + ")", "No patient is listed (" + rows.size() + " rows).")) return;

        String mrn = mrns.get(0);
        List<String> left = screen.filterByMrn(mrn);
        boolean only = !left.isEmpty() && left.stream().allMatch(m -> m.contains(mrn));
        check(screen, "Search the patient in the table", "Enter MRN " + mrn + " in the MRN filter of the table", "Only this patient is listed", only, left.size() + " record(s) listed, all for MRN " + mrn, "The table lists " + left + ".");
        addSummary("Date range", dates);
        if (only) addSummary("Result", "The patients are listed and the table filter works");
    }
}
