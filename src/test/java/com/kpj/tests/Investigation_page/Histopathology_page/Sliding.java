package com.kpj.tests.Investigation_page.Histopathology_page;

import com.kpj.pages.Investigation_page.Histopathology_page.HistoListScreen;
import com.kpj.pages.Investigation_page.Histopathology_page.SlidingPage;

/** Histopathology &gt; Sliding. Report: test-output/reports/Histo_Sliding.html */
public class Sliding extends HistoListTestBase<SlidingPage> {

    public Sliding() { super("Histo_Sliding"); }

    @org.junit.jupiter.api.Test
    void execute() { runAndCheck(); }

    @Override protected String title() { return "Sliding"; }
    @Override protected SlidingPage create() { return new SlidingPage(page); }

    @Override
    protected void scenarios() {
        layout();
        dates();
        searching();
        check("Slide label printing control", "Look for a label or barcode button", "A way to print slide labels is offered, as the screen description says", () -> {
            if (screen.labelButtons() > 0) return result(true, "A label or barcode button is shown.");
            if (screen.rows(HistoListScreen.TESTS) == 0) return blockedBy("No button is shown on an empty list. A QA record is needed to confirm.");
            return result(false, "Needs review: tests are listed but no label button is shown.");
        });
        nothingSelected();
        addKnownDefect("Wrong wording on Slide with no test selected", "Seen on 30 Dec 2026: the message says 'Please Select Test to collect' on the Sliding screen.",
                "Slide with no test selected", () -> "NOT AUTOMATED");
        exports();
        save(() -> { }, () -> {
            screen.field("Order No").fill(property("histo.orderNo"));
            screen.searchAndWait();
            int n = screen.rows(HistoListScreen.TESTS);
            return new String[]{n == 0 ? PASS_S : BLOCKED, n == 0 ? "The QA order has left the sliding list."
                    : "The QA order is still listed (" + n + "). Check the screenshot."};
        });
    }
}
