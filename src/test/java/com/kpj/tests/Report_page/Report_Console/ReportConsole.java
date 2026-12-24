package com.kpj.tests.Report_page.Report_Console;

import com.kpj.pages.Report_page.Report_Console.ReportViewerConsole;
import com.kpj.tests.ModuleFlow;

import java.time.LocalDate;

/** Report &gt; Report Console: opens one report of every group for the last 1 year. Read-only. */
public class ReportConsole extends ModuleFlow {

    private static final String[][] REPORTS = {
            {"Financial Report", "Bill Status Report"}, {"Inventory Report", "GRN Summary"}, {"Investigation Reports", "Laboratory Census"},
            {"Master Report", "Bed Master Report"}, {"MIS Report", "OPD New & Follow Up Patient Count Report"}, {"Miscellaneous Reports", "Equipment Register Report"},
            {"MRD Report", "Consultant Analysis"}, {"OT Reports", "OT Count"}, {"Patient Report", "Admission Report"}};

    public ReportConsole() { super("Report_ReportConsole"); }

    public static void main(String[] args) { ReportConsole t = new ReportConsole(); try { t.run(); } finally { t.stop(); } }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Report - Report Console", "Report > Report Console", "For every report group: select one report, enter a date range of 1 year, click Show Report and check the report in its new tab.");
        signIn();
        ReportViewerConsole console = new ReportViewerConsole(page);
        if (!open(console)) return;
        LocalDate to = LocalDate.now();
        int good = 0;
        for (String[] r : REPORTS) {
            String what = r[0] + " - " + r[1];
            if (!check(console, "Select " + what, "Click " + r[0] + " and " + r[1], "The report's filters are shown", console.select(r[0], r[1]), "Selected", "The report could not be selected.")) continue;
            String dates = console.enterDates(to.minusYears(1), to);
            if (!check(console, "Enter the date range - " + r[1], "Add the date filter with a range of 1 year", "The dates are accepted", console.ok(), dates, "The dates were not accepted.")) continue;
            String problem = console.showReport();
            String text = console.shown.length() > 200 ? console.shown.substring(0, 200) + " ..." : console.shown;
            boolean bad = !problem.isEmpty() || console.shown.isEmpty() || console.shown.matches("(?is).*(\\berror\\b|failed|could not|no data|no records|not available|no layout).*");
            step(console.png != null ? console.png : page.screenshot(), "Show Report - " + r[1], "Click Show Report", "The report opens in a new tab and shows data",
                    !problem.isEmpty() ? problem + (dates.startsWith("This report offers") ? " " + dates + ". The application asks for a filter it does not offer; please report it to the development team" : "") : bad ? "The report opened but shows no data. It shows: \"" + text + "\"" : "The report opened: " + text, bad ? "FAIL" : "PASS");
            if (!bad) good++;
        }
        addSummary("Reports shown", good + " of " + REPORTS.length);
        addSummary("Result", good == REPORTS.length ? "All reports opened with data" : "FAILED — " + (REPORTS.length - good) + " report(s) did not show data");
    }
}
