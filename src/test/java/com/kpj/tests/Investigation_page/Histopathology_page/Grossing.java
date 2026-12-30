package com.kpj.tests.Investigation_page.Histopathology_page;

import com.kpj.pages.Investigation_page.Histopathology_page.GrossingPage;
import com.kpj.pages.Investigation_page.Histopathology_page.HistoListScreen;

/** Histopathology &gt; Grossing. Report: test-output/reports/Histo_Grossing.html */
public class Grossing extends HistoListTestBase<GrossingPage> {

    public Grossing() { super("Histo_Grossing"); }

    @org.junit.jupiter.api.Test
    void execute() { runAndCheck(); }

    @Override protected String title() { return "Grossing"; }
    @Override protected GrossingPage create() { return new GrossingPage(page); }

    @Override
    protected void scenarios() {
        layout();
        check("Grossing Completed marker", "Read the Test Details legend", "Grossing Completed is shown", () ->
                result(screen.completedLegendShown(), screen.completedLegendShown() ? "It is shown." : "It is not shown."));
        dates();
        searching();
        nothingSelected();
        addKnownDefect("Wrong wording on Gross with no test selected", "Seen on 30 Dec 2026: the message says 'Please Select Test to collect' on the Grossing screen.",
                "Gross with no test selected", () -> "NOT AUTOMATED");
        exports();
        save(() -> { }, () -> {
            screen.field("Order No").fill(property("histo.orderNo"));
            screen.searchAndWait();
            int n = screen.rows(HistoListScreen.TESTS);
            return new String[]{n == 0 ? PASS_S : BLOCKED, n == 0 ? "The QA order has left the grossing list."
                    : "The QA order is still listed (" + n + "). Check the screenshot for its completed marker."};
        });
    }
}
