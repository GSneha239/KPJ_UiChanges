package com.kpj.tests.Billing_page;

import com.kpj.pages.Billing_page.BillingPageScreen;
import com.kpj.tests.BillingFlow;

/** Billing &gt; E-Invoice Dashboard (menu entry "E-Invoice List"). The screen searches at most 31 days, so 1 year is searched in steps of 31 days. */
public class EInvoiceDashboard extends BillingFlow {

    public EInvoiceDashboard() { super("Billing_E-invoice list"); }

    public static void main(String[] args) { EInvoiceDashboard t = new EInvoiceDashboard(); try { t.run(); } finally { t.stop(); } }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Billing - E-invoice list", "Billing > E-Invoice List", "Search the e-invoices of 1 year in steps of 31 days (the longest range the screen accepts), use every filter and tab, print, view and export. No e-invoice is sent or re-submitted.");
        if (!start(new BillingPageScreen(page, "", "E-Invoice List", "/billing/e-invoice"))) return;
        java.time.LocalDate today = screen.now();

        action("limit", () -> {
            screen.problems.clear();
            screen.enterDate("ei-from", today.minusYears(1), "From Date");
            screen.problems.clear();
            screen.enterDate("ei-to", today, "To Date");
            screen.problems.clear();
            if (page.locator(".toast:visible").count() > 0) screen.keepMessage();
            boolean said = screen.lastToast.contains("31 days");
            result("Date range of 1 year", "Enter a date range of 1 year", "The screen says that at most 31 days can be searched", said, "Message shown: \"" + screen.lastToast + "\"", "The screen did not say that the range is too long.");
        });
        action("year", () -> {
            int total = 0;
            boolean all = true;
            StringBuilder parts = new StringBuilder();
            for (int k = 0; k < 12; k++) {
                java.time.LocalDate to = today.minusDays(31L * k), from = to.minusDays(30);
                range(from, to);
                screen.tapAndWait("Search", 1500);
                int n = screen.number("E-invoice bill list\\s*(\\d+)");
                all &= n >= 0 && screen.ok();
                total += Math.max(n, 0);
                parts.append(k == 0 ? "" : ", ").append(screen.value("ei-from")).append(": ").append(n);
            }
            result("Search 1 year", "Search 12 periods of 31 days, one after the other", "The e-invoices of 1 year are listed", all && total > 0, total + " e-invoices in 1 year. Per period (first day: number): " + parts, "Not every period could be searched. " + parts);
            range(today.minusDays(30), today);
            screen.tapAndWait("Search", 1500);
        });
        action("filters", () -> {
            int all = screen.number("E-invoice bill list\\s*(\\d+)");
            for (String[] f : new String[][]{{"ei-tt", "Bill Cancellation", "E-invoice type"}, {"ei-tt", "CN Cancellation", "E-invoice type"}, {"ei-tt", "Credit Note", "E-invoice type"}, {"ei-tt", "CN Refund", "E-invoice type"}, {"ei-tt", "Debit Note", "E-invoice type"}, {"ei-tt", "Invoice", "E-invoice type"}, {"ei-et", "Consolidated", "E-invoice type"}, {"ei-et", "Individual", "E-invoice type"}, {"ei-et", "All", "E-invoice type"}, {"ei-st", "Valid", "E-invoice status"}, {"ei-st", "Invalid", "E-invoice status"}, {"ei-st", "Pending", "E-invoice status"}, {"ei-st", "Unregistered Doctor", "E-invoice status"}, {"ei-st", "All", "E-invoice status"}}) {
                screen.problems.clear();
                String label = labelOf(f[0], f[2]);
                String chosen = screen.option(f[0], f[1], label);
                boolean set = screen.ok();
                screen.tapAndWait("Search", 1500);
                int n = screen.number("E-invoice bill list\\s*(\\d+)");
                result("Filter " + label + " " + f[1], "Select " + label + " " + f[1] + " and click Search", "The list is filtered", set && n >= 0 && n <= all, n + " of " + all + " e-invoices listed (" + chosen + ")", "The list was not filtered: " + n + " of " + all + " listed.");
            }
        });
        action("mrn", () -> {
            reopenPeriod(today);
            screen.inRow("[col-id='MRNO']", "");
            String mrn = screen.column("MRN").stream().filter(m -> !m.isEmpty()).findFirst().orElse("");
            screen.enter("ei-mrn", mrn, "MRN");
            screen.tapAndWait("Search", 1500);
            screen.inRow("[col-id='MRNO']", "");
            java.util.List<String> mrns = new java.util.ArrayList<>(screen.column("MRN"));
            result("Search by MRN", "Enter MRN " + mrn + " and click Search", "Only the e-invoices of this patient are listed", !mrn.isEmpty() && !mrns.isEmpty() && mrns.stream().allMatch(mrn::equals), mrns.size() + " e-invoice(s), all of MRN " + mrn, "The list also shows other patients.");
            screen.enter("ei-mrn", "", "MRN");
            screen.tapAndWait("Search", 1500);
        });
        String[] first = {"", ""};
        action("first", () -> { first[0] = screen.inRow("[col-id='tranno'] button", "").innerText().trim(); first[1] = screen.inRow("[col-id='PatientName']", "").innerText().trim(); });
        report("Print", "Click Print for the e-invoice " + first[0], "The e-invoice is shown with the name of the patient, " + first[1], first[1], () -> screen.inRow("button:text-is('Print')", ""));
        action("transaction", () -> {
            var no = screen.inRow("[col-id='tranno'] button", "");
            String name = no.innerText().trim();
            no.click();
            page.waitForTimeout(3000);
            String shown = screen.windowText();
            result("Transaction details", "Click the transaction number " + name, "The details of the transaction open", !shown.isEmpty() || !page.url().contains("e-invoice"), "Opened: " + BillingPageScreen.cut(shown.isEmpty() ? screen.heading() : shown, 180), "Nothing opens and no message appears.");
        });
        action("status log", () -> {
            if (!page.url().contains("e-invoice")) reopenPeriod(today);
            var view = screen.inRow("button:text-is('View')", "");
            view.click();
            page.waitForTimeout(2500);
            String shown = screen.windowText();
            result("Status log", "Click View for the first e-invoice", "The status log opens", !shown.isEmpty(), "The window opened: " + BillingPageScreen.cut(shown, 180), "The window did not open.");
        });
        report("Export to Excel", "Click Export to Excel", "An Excel file with the e-invoices is downloaded", () -> screen.button("Export to Excel"));
        tabs("E-invoice bill list", "E-invoice cancel bill list", "E-invoice bill log list");
        String[] listed = {""};
        action("master report filter", () -> { // the report needs both types; without the E-invoice type the screen asks for the "Transaction Type"
            reopenPeriod(today);
            String chosen = screen.option("ei-tt", "Invoice", "E-invoice type") + ", " + screen.option("ei-et", "Consolidated", "Transaction type");
            screen.tapAndWait("Search", 1500);
            listed[0] = screen.inRow("[col-id='tranno'] button", "").innerText().trim();
            result("Print master report - select the e-invoices", "Select E-invoice type Invoice and Transaction type Consolidated, click Search", "The e-invoices are listed", screen.ok() && !listed[0].isEmpty(), screen.number("E-invoice bill list\\s*(\\d+)") + " e-invoices listed (" + chosen + "), the first is " + listed[0], "No e-invoice is listed.");
        });
        report("Print master report", "Click Print master report", "The report lists the e-invoices of the screen, such as " + listed[0], listed[0], () -> screen.button("Print master report"));
        action("re-submit", () -> { screen.toastPng = null; manual("Re-Submit", "Look for the Re-Submit button; it is not clicked", "The button is in the row", "The button sends the e-invoice to the tax office (LHDN), so it is not clicked by the test."); });
        action("dates kept", () -> {
            reopenPeriod(today);
            int right = screen.number("E-invoice bill list\\s*(\\d+)");
            // a range that is too long is refused; the box keeps showing its date
            String tooEarly = java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy").format(today.minusDays(60));
            page.click("#ei-from");
            page.keyboard().press("Control+A");
            page.keyboard().press("Delete");
            page.keyboard().type(tooEarly, new com.microsoft.playwright.Keyboard.TypeOptions().setDelay(40));
            page.keyboard().press("Tab");
            page.keyboard().press("Escape");
            page.waitForTimeout(800);
            String shown = screen.value("ei-from");
            screen.problems.clear();
            String said = screen.tapAndWait("Search", 2500);
            int n = screen.number("E-invoice bill list\\s*(\\d+)");
            result("Search after a range that is too long", "Type From Date " + tooEarly + " (60 days back), then click Search", "The e-invoices are listed, or a message asks for a shorter range", n >= right || !said.isEmpty(), n + " e-invoices listed. " + said,
                    "The From Date box shows \"" + shown + "\", but the search does not use it: " + n + " e-invoices are listed and no message explains why. The last 31 days alone have " + right + ".");
        });
        summary();
    }

    private String labelOf(String id, String usual) { String l = page.locator("label[for='" + id + "']").count() > 0 ? page.locator("label[for='" + id + "']").first().innerText().replace("*", "").trim() : usual; return l.isEmpty() ? usual : l; }

    private void reopenPeriod(java.time.LocalDate today) { reopen(); range(today.minusDays(30), today); screen.tapAndWait("Search", 1500); }

    /** The box that would make the range longer than 31 days is emptied by the screen, so From is entered again after To. */
    private void range(java.time.LocalDate from, java.time.LocalDate to) {
        screen.problems.clear();
        screen.enterDate("ei-from", to.minusDays(1), "From Date");
        screen.enterDate("ei-to", to, "To Date");
        screen.problems.clear();
        screen.enterDate("ei-from", from, "From Date");
        String f = java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy").format(from), t = java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy").format(to);
        if (!f.equals(screen.value("ei-from")) || !t.equals(screen.value("ei-to"))) screen.problems.add("the dates show " + screen.value("ei-from") + " to " + screen.value("ei-to") + " instead of " + f + " to " + t);
    }
}
