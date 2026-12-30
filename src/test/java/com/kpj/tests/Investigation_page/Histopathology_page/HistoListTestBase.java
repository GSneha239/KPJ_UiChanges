package com.kpj.tests.Investigation_page.Histopathology_page;

import com.kpj.pages.Investigation_page.Histopathology_page.HistoListScreen;
import com.kpj.pages.Investigation_page.Histopathology_page.HistoScreen;

import java.util.ArrayList;
import java.util.List;

/** Checks that apply to the three list screens. Each screen's test class decides which to run and adds its own. */
public abstract class HistoListTestBase<P extends HistoListScreen> extends HistoTestBase<P> {

    protected HistoListTestBase(String testId) { super(testId); }

    protected void layout() {
        check("Search fields and buttons", "Read the filter form", "All filter fields and the Search, Clear and action buttons are shown", () -> {
            List<String> gone = screen.missing(screen.filterFields(), false);
            gone.addAll(screen.missing(List.of("Search", "Clear", "Find Patient", "Search Patient", screen.actionName()), true));
            return result(gone.isEmpty(), gone.isEmpty() ? "All are shown." : "Not shown: " + gone);
        });
        check("Order list headings", "Read the List of Orders headings", "Headings " + screen.orderColumns(), () -> {
            List<String> h = screen.headers(HistoListScreen.ORDERS);
            return result(h.containsAll(screen.orderColumns()), "Headings: " + h);
        });
        check("Test details headings", "Read the Test Details headings", "Headings include " + screen.testColumns(), () -> {
            List<String> h = screen.headers(HistoListScreen.TESTS);
            return result(h.containsAll(screen.testColumns()), "Headings: " + h);
        });
        check("Sub Group choices", "Open the Sub Group list", "Lab-Histopathology is offered and no choice is repeated", () -> {
            List<String> g = screen.subGroups();
            return result(g.contains("Lab-Histopathology") && g.stream().distinct().count() == g.size(), g.size() + " choices: " + g);
        });
    }

    /** Filters as the screen opens. Specimen Collection also puts its Status choice back, which Clear does not do. */
    protected void reset() { screen.resetFilters(); }

    protected void dates() {
        check("Default dates", "Read From Date and To Date on opening", "Both show today on the hospital clock", () -> {
            String from = screen.field("From Date").inputValue(), to = screen.field("To Date").inputValue(), today = HistoScreen.today(0);
            return result(from.equals(today) && to.equals(today), "From " + from + ", To " + to + ", hospital date " + today);
        });
        check("Valid date range", "Pick a range ending today in the calendar and search", "The dates are kept and no date message shows", () -> {
            reset();
            String wantFrom = HistoScreen.today(daysBack()), wantTo = HistoScreen.today(0);
            String from = screen.pickDate("From Date", wantFrom), to = screen.pickDate("To Date", wantTo);
            screen.patientType("All");
            screen.search();
            String said = screen.rangeMessage(2500);
            screen.settle();
            return result(from.equals(wantFrom) && to.equals(wantTo) && said.isEmpty(),
                    "From " + from + ", To " + to + (said.isEmpty() ? ", no date message" : "; message: " + said));
        });
        check("From Date later than To Date", "Pick a From Date after the To Date and search", "The screen refuses the range", () -> {
            reset();
            String wantFrom = HistoScreen.today(-1);
            String from = screen.pickDate("From Date", wantFrom);
            if (!from.equals(wantFrom)) return result(true, "The calendar did not accept a From Date after the To Date; From stayed " + from);
            screen.search();
            String said = screen.rangeMessage(8000);
            reset();
            return result(!said.isEmpty(), said.isEmpty() ? "The range was accepted with no message." : "'" + said + "' was shown.");
        });
    }

    protected void searching() {
        check("Unknown patient number", "Enter ZZ000000 as MRN and press the search icon", "The message 'Patient Not Found' shows", () -> {
            screen.findPatient("ZZ000000");
            boolean ok = screen.message("Patient Not Found", 10000);
            screen.field("MRN").fill("");
            screen.messageGone("Patient Not Found");
            return result(ok, ok ? "'Patient Not Found' was shown." : "No message was seen.");
        });
        check("Patient search window", "Press the person search icon, then close", "The Patient Search window opens and closes", () -> {
            boolean open = screen.openPatientSearch();
            boolean closed = open && screen.closeDialog();
            return result(open && closed, "Opened: " + open + ", closed: " + closed);
        });
        check("Search with an unknown order number", "Enter an order number that does not exist and search", "No records are listed", () -> {
            reset();
            screen.pickDate("From Date", HistoScreen.today(daysBack()));
            screen.patientType("All");
            screen.field("Order No").fill("ZZ-NO-SUCH-ORDER");
            screen.searchAndWait();
            int o = screen.rows(HistoListScreen.ORDERS), t = screen.rows(HistoListScreen.TESTS);
            screen.field("Order No").fill("");
            return result(o == 0 && t == 0, "Orders listed: " + o + ", tests listed: " + t);
        });
        check("List and tiles agree", "Search all patients in the date range", "The Orders and Tests tiles match the lists", () -> {
            reset();
            screen.pickDate("From Date", HistoScreen.today(daysBack()));
            screen.patientType("All");
            screen.searchAndWait();
            int o = screen.rows(HistoListScreen.ORDERS), t = screen.rows(HistoListScreen.TESTS);
            int to = screen.tile("Orders"), tt = screen.tile("Tests");
            // only one page of rows is in the grid, so compare exactly only for short lists
            boolean ok = (to > 20 ? o > 0 : o == to) && (tt > 20 ? t > 0 : t == tt);
            return result(ok, "Orders tile " + to + " with " + o + " row(s); Tests tile " + tt + " with " + t + " row(s)");
        });
        recordChecks();
    }

    private void recordChecks() {
        String mrn = property("histo.mrn"), order = property("histo.orderNo");
        check("Record details", "Read the listed tests", "Each test shows a patient number, patient name, order date and order number", () -> {
            reset();
            screen.pickDate("From Date", HistoScreen.today(daysBack()));
            screen.patientType("All");
            screen.searchAndWait();
            if (screen.rows(HistoListScreen.TESTS) == 0)
                return blockedBy("No test is listed for the last " + daysBack() + " days. A QA histopathology order is needed.");
            List<String> empty = new ArrayList<>();
            for (String c : List.of("MRN", "Patient Name", "Order Date", "Order No"))
                if (screen.column(HistoListScreen.TESTS, c).stream().anyMatch(String::isEmpty)) empty.add(c);
            return result(empty.isEmpty(), empty.isEmpty() ? "All rows are complete." : "Blank values in " + empty);
        });
        check("Search by patient number", "Search with the QA patient number", "Only that patient is listed", () -> {
            if (mrn.isEmpty()) return blockedBy("No QA patient number was given (histo.mrn).");
            reset();
            screen.pickDate("From Date", HistoScreen.today(daysBack()));
            screen.patientType("All");
            screen.findPatient(mrn);
            screen.getPage().waitForTimeout(3000);
            screen.searchAndWait();
            List<String> got = screen.column(HistoListScreen.TESTS, "MRN");
            screen.field("MRN").fill("");
            if (got.isEmpty()) return blockedBy("Nothing is listed for the QA patient on this screen.");
            return result(got.stream().allMatch(mrn::equalsIgnoreCase), got.size() + " row(s): " + got.stream().distinct().toList());
        });
        check("Search by order number", "Search with the QA order number", "Only that order is listed", () -> {
            if (order.isEmpty()) return blockedBy("No QA order number was given (histo.orderNo).");
            reset();
            screen.pickDate("From Date", HistoScreen.today(daysBack()));
            screen.patientType("All");
            screen.field("Order No").fill(order);
            screen.searchAndWait();
            List<String> got = screen.column(HistoListScreen.TESTS, "Order No");
            screen.field("Order No").fill("");
            if (got.isEmpty()) return blockedBy("The QA order is not listed on this screen.");
            return result(got.stream().allMatch(order::equalsIgnoreCase), got.size() + " row(s): " + got.stream().distinct().toList());
        });
    }

    /** Pressing the action with nothing ticked saves nothing. */
    protected void nothingSelected() {
        check(screen.actionName() + " with no test selected", "Press " + screen.actionName() + " without ticking a test", "A message asks for a test to be selected", () -> {
            reset();
            screen.field("Order No").fill("ZZ-NO-SUCH-ORDER");
            screen.searchAndWait();
            if (screen.rows(HistoListScreen.TESTS) != 0) return skippedBecause("Rows were still listed, so the button was not pressed.");
            screen.pressAction();
            boolean ok = screen.message("Please Select Test to collect", 5000);
            screen.messageGone("Please Select Test to collect");
            screen.field("Order No").fill("");
            return result(ok, ok ? "'Please Select Test to collect' was shown." : "The expected message was not seen.");
        });
    }

    protected void exports() {
        check("CSV, Excel and PDF", "Press each export button on the order list", "A file is downloaded", () -> {
            reset();
            screen.pickDate("From Date", HistoScreen.today(daysBack()));
            screen.patientType("All");
            screen.searchAndWait();
            if (screen.rows(HistoListScreen.ORDERS) == 0) return blockedBy("The list is empty. Export needs at least one record.");
            String csv = screen.download("CSV"), xls = screen.download("Excel"), pdf = screen.download("PDF");
            return result(!csv.isEmpty() && !xls.isEmpty() && !pdf.isEmpty(), "CSV '" + csv + "', Excel '" + xls + "', PDF '" + pdf + "'");
        });
        check("Print", "Print the list", "The list is sent to print", () -> skippedBecause("Not pressed: the test browser prints at once to the real printer."));
    }

    /**
     * The only scenario that can change data. Needs histo.allowSave=true and a QA order number, and stops unless every listed
     * test belongs to that order (and patient, when given). A further entry form has never been seen, so it is not filled.
     */
    protected void save(Runnable chooseStatus, Check verify) {
        String order = property("histo.orderNo"), mrn = property("histo.mrn");
        check(screen.actionName() + " the QA order", "Search the QA order, tick its tests, press " + screen.actionName() + ", search again",
                "The work is recorded, a confirmation shows and the screen shows the new state of the order", () -> {
            if (order.isEmpty()) return blockedBy("No QA order number was given (histo.orderNo).");
            if (!allowSave()) return skippedBecause("Saving is switched off. Run with histo.allowSave=true after approval.");
            reset();
            chooseStatus.run();
            screen.pickDate("From Date", HistoScreen.today(daysBack()));
            screen.patientType("All");
            screen.field("Order No").fill(order);
            screen.searchAndWait();
            List<String> orders = screen.column(HistoListScreen.TESTS, "Order No");
            List<String> mrns = screen.column(HistoListScreen.TESTS, "MRN");
            if (orders.isEmpty()) return blockedBy("The QA order is not waiting on this screen.");
            if (!orders.stream().allMatch(order::equalsIgnoreCase) || (!mrn.isEmpty() && !mrns.stream().allMatch(mrn::equalsIgnoreCase)))
                return blockedBy("The list holds other records, so nothing was selected.");
            screen.selectAllTests();
            screen.allowWrites();
            try {
                screen.pressAction();
                screen.getPage().waitForTimeout(3000);
                String form = screen.openDialogText();
                if (!form.isEmpty()) return blockedBy("A further window opened and was left unfilled: " + form.substring(0, Math.min(200, form.length())));
                String body = screen.getPage().locator("body").innerText().toLowerCase();
                boolean ok = body.contains("success");
                if (!ok) return result(false, "Needs review: no success message was seen. See the screenshot.");
                String[] after = verify.run();
                return new String[]{after[0], "A success message was shown. " + after[1]};
            } finally {
                screen.blockWrites();
            }
        });
    }
}
