package com.kpj.tests.Investigation_page.Histopathology_page;

import com.kpj.pages.Investigation_page.Histopathology_page.HistoListScreen;
import com.kpj.pages.Investigation_page.Histopathology_page.SpecimenCollectionPage;

import java.util.List;

/** Histopathology &gt; Specimen Collection. Report: test-output/reports/Histo_Specimen_Collection.html */
public class SpecimenCollection extends HistoListTestBase<SpecimenCollectionPage> {

    public SpecimenCollection() { super("Histo_Specimen_Collection"); }

    @org.junit.jupiter.api.Test
    void execute() { runAndCheck(); }

    @Override protected String title() { return "Specimen Collection"; }
    @Override protected SpecimenCollectionPage create() { return new SpecimenCollectionPage(page); }

    @Override protected void reset() {
        super.reset();
        screen.status("Non Collected");
    }

    @Override
    protected void scenarios() {
        layout();
        check("Default status and barcode controls", "Read the status choice and bottom buttons", "Non Collected is chosen; QR Code and Print Barcode are shown", () -> {
            List<String> gone = screen.missing(List.of("QR Code", "Print Barcode"), true);
            return result(screen.statusIs("Non Collected") && gone.isEmpty(), "Non Collected chosen: " + screen.statusIs("Non Collected") + "; not shown: " + gone);
        });
        dates();
        searching();
        check("Status filter", "Search with Non Collected, Collected and All", "The All list is at least as long as each of the others", () -> {
            reset();
            screen.pickDate("From Date", com.kpj.pages.Investigation_page.Histopathology_page.HistoScreen.today(daysBack()));
            screen.patientType("All");
            int[] n = new int[3];
            String[] names = {"Non Collected", "Collected", "All"};
            for (int i = 0; i < 3; i++) { screen.status(names[i]); screen.searchAndWait(); n[i] = screen.tile("Tests"); }
            if (n[2] == 0) return blockedBy("No tests are listed, so the filter cannot be compared.");
            return result(n[2] >= n[0] && n[2] >= n[1], "Non Collected " + n[0] + ", Collected " + n[1] + ", All " + n[2]);
        });
        nothingSelected();
        check("Print Barcode with no test selected", "Press Print Barcode without ticking a test", "A message says no barcode was produced", () -> {
            reset();
            screen.button("Print Barcode").click();
            boolean ok = screen.message("No barcode data generated.", 5000);
            screen.messageGone("No barcode data generated.");
            return result(ok, ok ? "'No barcode data generated.' was shown." : "No message was seen.");
        });
        exports();
        String clear = check("Clear resets the filters", "Choose All and All, type an order number, press Clear", "Order number is empty, Patient Type is OPD and Status is Non Collected", () -> {
            screen.patientType("All");
            screen.status("All");
            screen.field("Order No").fill("ZZ");
            screen.button("Clear").click();
            screen.getPage().waitForTimeout(2000);
            boolean order = screen.field("Order No").inputValue().isEmpty(), type = screen.patientTypeIs("OPD"), status = screen.statusIs("Non Collected");
            return result(order && type && status, "Order number cleared: " + order + "; Patient Type back to OPD: " + type + "; Status back to Non Collected: " + status);
        });
        addKnownDefect("Clear does not reset the Status choice", "Seen on 30 Dec 2026: after Clear, Patient Type returned to OPD but Status stayed on All.",
                "Clear resets the filters", () -> clear);
        save(() -> screen.status("Non Collected"), () -> {
            screen.status("Collected");
            screen.field("Order No").fill(property("histo.orderNo"));
            screen.searchAndWait();
            int n = screen.rows(HistoListScreen.TESTS);
            return result(n > 0, n + " collected test(s) listed for the QA order");
        });
    }
}
