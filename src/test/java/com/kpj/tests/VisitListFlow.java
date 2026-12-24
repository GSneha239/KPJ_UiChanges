package com.kpj.tests;

import com.kpj.pages.VisitListScreen;

import java.util.List;

/** Read-only check of a patient list: one year of records, the table's own search box, and the MRN filter. */
public abstract class VisitListFlow extends ModuleFlow {

    protected VisitListFlow(String reportName) { super(reportName); }

    protected void checkList(VisitListScreen list) {
        signIn();
        if (!open(list)) return;

        String dates = list.enterDates(), range = list.datesShown();
        if (!check(list, "Enter From Date and To Date", "Enter a date range of 1 year and select all departments", "The dates are accepted", list.ok(), dates, "The dates were not accepted.")) return;

        List<String> rows = list.search();
        if (!check(list, "Click Search", "Click Search", "The patients of the 1 year date range are listed", !rows.isEmpty() && range.equals(list.datesShown()),
                rows.size() + " records are shown on this page (" + list.pager() + ") for " + range + ". First record: " + first(rows),
                rows.isEmpty() ? "No record is listed for the last 1 year." : "The dates changed to " + list.datesShown() + " after the search.")) return;

        List<String> mrns = list.column("MRN");
        String mrn = mrns.stream().filter(m -> !m.isEmpty()).findFirst().orElse("");
        if (!check(list, "Select a patient from the list", "Read the MRN of a listed patient", "The table shows the MRN", !mrn.isEmpty(), "MRN " + mrn, "The table has no MRN to search for.")) return;

        List<String> found = list.searchInTable(mrn);
        List<String> left = list.column("MRN");
        boolean only = !left.isEmpty() && left.stream().allMatch(mrn::equals);
        check(list, "Search the patient in the table", "Enter MRN " + mrn + " in the table's search box", "Only the records of this patient are listed", only,
                found.size() + " record(s) listed, all for MRN " + mrn + ": " + first(found), "The table lists " + left + ".");

        list.clearTableSearch();
        List<String> byMrn = list.searchByMrn(mrn);
        List<String> shown = list.column("MRN");
        boolean match = !shown.isEmpty() && shown.stream().allMatch(mrn::equals);
        check(list, "Search with the MRN filter", "Enter MRN " + mrn + " in the MRN filter, keep the 1 year date range and click Search", "Only the records of this patient are listed", match && range.equals(list.datesShown()),
                byMrn.size() + " record(s) listed for " + range + ", all for MRN " + mrn, "The table lists " + shown + " for " + list.datesShown() + ".");

        addSummary("Date range", dates);
        addSummary("Patient searched", mrn);
        addSummary("Result", only && match ? "The list and its searches work" : "FAILED — the search does not show only the patient searched");
    }

    private static String first(List<String> rows) { return rows.isEmpty() ? "(none)" : rows.get(0).length() > 160 ? rows.get(0).substring(0, 160) + " ..." : rows.get(0); }
}
