package com.kpj.tests.Investigation_page.Histopathology_page;

import com.kpj.pages.Investigation_page.Histopathology_page.HistoScreen;
import com.kpj.pages.Investigation_page.Histopathology_page.HistopathDashboardPage;

import java.util.List;
import java.util.Map;

/** Histopathology &gt; Histopath Dashboard. Read only. Report: test-output/reports/Histo_Dashboard.html */
public class HistopathDashboard extends HistoTestBase<HistopathDashboardPage> {

    public HistopathDashboard() { super("Histo_Dashboard"); }

    @org.junit.jupiter.api.Test
    void execute() { runAndCheck(); }

    @Override protected String title() { return "Histopath Dashboard"; }
    @Override protected HistopathDashboardPage create() { return new HistopathDashboardPage(page); }

    private String range(String from, String to, String type) {
        screen.pickDate("To Date", to);
        screen.pickDate("From Date", from);
        screen.patientType(type);
        screen.searchAndWait();
        return screen.counts().toString();
    }

    @Override
    protected void scenarios() {
        check("Sections and controls", "Read the dashboard", "Search, Work Order, Specimen Collection and Result Entry sections with their controls", () -> {
            List<String> gone = screen.missing(List.of("From Date", "To Date", "Location"), false);
            gone.addAll(screen.missing(List.of("Search", "CSV", "Excel", "PDF"), true));
            for (String s : List.of("Search", "Work Order", "Specimen Collection", "Result Entry")) if (!screen.sectionShown(s)) gone.add(s + " section");
            return result(gone.isEmpty(), gone.isEmpty() ? "All are shown." : "Not shown: " + gone);
        });
        check("Result Entry headings", "Read the result table", "Headings " + HistopathDashboardPage.RESULT_COLUMNS, () -> {
            List<String> h = screen.resultHeaders().stream().map(String::toLowerCase).toList();
            return result(HistopathDashboardPage.RESULT_COLUMNS.stream().allMatch(c -> h.contains(c.toLowerCase())), "Headings: " + screen.resultHeaders());
        });
        check("Default dates", "Read the dates on opening", "Both show today on the hospital clock", () -> {
            String from = screen.field("From Date").inputValue(), to = screen.field("To Date").inputValue(), today = HistoScreen.today(0);
            return result(from.equals(today) && to.equals(today), "From " + from + ", To " + to + ", hospital date " + today);
        });
        check("Search fills every card", "Press Search", "All seven cards show a number", () -> {
            screen.searchAndWait();
            Map<String, Integer> c = screen.counts();
            return result(c.values().stream().allMatch(v -> v >= 0), c.toString());
        });
        String from = HistoScreen.today(daysBack()), to = HistoScreen.today(0);
        for (String type : List.of("OPD", "IPD", "All")) {
            check("Search for " + type + " patients over a date range", "Choose the range and " + type + ", press Search", "Headings and period follow the choice", () -> {
                String counts = range(from, to, type);
                String text = screen.bodyText();
                boolean ok = text.contains("(" + type.toUpperCase() + ")") && text.contains(from + " - " + to);
                return result(ok, counts);
            });
        }
        check("Counts with records", "Compare the order cards", "Completed plus Pending equals No. of Order", () -> {
            range(from, to, "All");
            Map<String, Integer> c = screen.counts();
            if (c.get("No. of Order") <= 0) return blockedBy("No orders in the last " + daysBack() + " days. A QA histopathology order is needed.");
            int sum = c.get("Completed Order") + c.get("Pending Order");
            return result(sum == c.get("No. of Order"), "Needs review if different: " + c);
        });
        check("Empty dashboard", "Read the result table when there are no orders", "'No Records Found!' is shown", () -> {
            range(from, to, "All");
            if (screen.counts().get("No. of Order") > 0) return skippedBecause("Orders exist, so the empty state does not apply.");
            String t = screen.resultText();
            return result(t.contains("No Records Found"), t);
        });
        check("From Date later than To Date", "Pick a From Date after the To Date and press Search", "The screen refuses the range", () -> {
            screen.pickDate("To Date", to);
            String want = HistoScreen.today(-1);
            String f = screen.pickDate("From Date", want);
            if (!f.equals(want)) return result(true, "The calendar did not accept a From Date after the To Date; From stayed " + f);
            screen.search();
            String said = screen.rangeMessage(8000);
            screen.pickDate("From Date", from);
            return result(!said.isEmpty(), said.isEmpty() ? "The range was accepted with no message." : "'" + said + "' was shown.");
        });
        check("CSV, Excel and PDF", "Press each export button", "A file is downloaded", () -> {
            range(from, to, "All");
            if (screen.resultText().contains("No Records Found")) return blockedBy("The result table is empty. Export needs at least one record.");
            String a = screen.download("CSV"), b = screen.download("Excel"), c = screen.download("PDF");
            return result(!a.isEmpty() && !b.isEmpty() && !c.isEmpty(), "CSV '" + a + "', Excel '" + b + "', PDF '" + c + "'");
        });
    }
}
