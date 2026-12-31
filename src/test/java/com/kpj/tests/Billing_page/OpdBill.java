package com.kpj.tests.Billing_page;

import com.kpj.pages.Billing_page.BillingPageScreen;
import com.kpj.tests.ChargesFlow;

/** Billing &gt; OPD Bill for the outpatient made for these tests: every window, filter and tab, and an interim bill. A final bill is not made: it closes the charges the next run needs. */
public class OpdBill extends ChargesFlow {

    public OpdBill() { super("Billing_OpdBill"); }

    public static void main(String[] args) { OpdBill t = new OpdBill(); try { t.run(); } finally { t.stop(); } }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Billing - OPD Bill", "Billing > OPD Bill", "Open the bill of the test patient " + OUTPATIENT + ", use every button and tab, and save an interim bill.");
        if (!start(new BillingPageScreen(page, "", "OPD Bill", "/billing/opd-bill"))) return;
        searchPatientWindow();
        if (!findPatient("ob-mrn", OUTPATIENT)) { summary(); return; }
        approvedAmount();
        procedure();
        hourly("Hourly charges", "ohName", "Hourly Charges");
        discount("Discount & tax details", "ob-dpct", "ob-damt");
        action("surcharge", () -> {
            String said = screen.tapAndWait("Add surcharge", 4000);
            if (said.contains("Not Any Surcharge")) manual("Add surcharge", "Click Add surcharge", "A surcharge is added", "No surcharge service is set up in this system. Message shown: \"" + said + "\"");
            else result("Add surcharge", "Click Add surcharge", "A surcharge is added", said.toLowerCase().contains("success") || !screen.windowText().isEmpty(), "Shown: " + said + " " + BillingPageScreen.cut(screen.windowText(), 150), "Nothing happened. " + said);
        });
        filter("main input[placeholder='Filter services']");
        report("Excel", "Click Excel", "An Excel file with the charges is downloaded", () -> screen.button("Excel"));
        report("PDF", "Click PDF", "A PDF file with the charges is downloaded", () -> screen.button("PDF"));
        tabs("Bill details", "Package service", "Package item", "Cancelled charges");
        action("show all", () -> {
            screen.fresh();
            screen.box("Show all payor charges", true);
            screen.waitLoaded(45);
            result("Show all payor charges", "Select Show all payor charges", "The charges are listed", screen.ok() && !screen.rows().isEmpty(), screen.rows().size() + " charge line(s) shown", "No charge is shown.");
            screen.box("Show all payor charges", false);
            screen.waitLoaded(45);
        });
        boolean[] interim = {false};
        action("all lines", () -> {
            int lines = screen.costCenters(COST_CENTER);
            screen.option("ob-vby", USER, "Validated by");
            screen.box("Interim", true);
            if (!result("Enter the details", "Select the cost center on every line, Validated by, and Interim", "All details are entered", screen.ok(), lines + " line(s) with cost center " + COST_CENTER + ", Validated by " + USER + ", Interim", "Not all details could be entered.")) return;
            save("Save the interim bill with all lines", "Click Save and answer the questions", "A line that was not validated before, such as the medicine line, is sent without its validation date and the server refuses the whole bill. Validated by does not help.");
        });
        action("interim", () -> {
            screen.problems.clear();
            page.locator("main .ag-row").filter(new com.microsoft.playwright.Locator.FilterOptions().setHasText("MED-00001")).locator("input[type=checkbox]").nth(2).uncheck(new com.microsoft.playwright.Locator.UncheckOptions().setForce(true));
            page.waitForTimeout(800);
            int tabs = page.context().pages().size();
            if (!save("Verify success toast message", "Clear Include on the medicine line, click Save and answer the questions", "The server refused the bill.")) return;
            interim[0] = true;
            com.kpj.pages.PdfReport.Result report = com.kpj.pages.PdfReport.capture(page, tabs, 20000);
            System.out.println("REPORT interim bill: " + report.diagnostics);
            boolean filled = report.text.toLowerCase().contains("robert");
            String site = report.url.replaceAll("^(https?://[^/]+).*", "$1"), from = report.url.isEmpty() || report.url.startsWith(BASE) ? "" : " It is opened from another site (" + site + "), not from " + BASE + ".";
            String bad = report.url.isEmpty() ? "No report opened after the save." : report.blank ? "The report shows no bill." + from : "The report opens, but the name of the patient is not printed on it." + from;
            step(report.png != null ? report.png : page.screenshot(), "Bill report", "Look at the report that opens after Save", "The bill is shown with the name of the patient", filled ? "The bill is shown." + from : bad, filled ? "PASS" : "FAIL");
            if (!filled) failed++;
            for (com.microsoft.playwright.Page p : page.context().pages()) if (p != page) try { p.close(); } catch (Exception e) { System.out.println("close report: " + e.getMessage()); }
            page.bringToFront();
        });
        if (interim[0]) action("interim stored", () -> {
            BillingPageScreen bills = new BillingPageScreen(page, "", "Bill List", "/billing/bill-list");
            screen.closeWindow();
            bills.navigateViaMenu();
            bills.lastYear("bl-from", "bl-to");
            bills.enter("bl-mrn", OUTPATIENT, "MRN");
            bills.tapAndWait("Search", 3000);
            java.util.List<String> found = bills.rows();
            String how = "Open List Of Bills, enter a date range of 1 year and MRN " + OUTPATIENT + ", click Search";
            if (!bills.ok()) result("Verify entered data is stored", how, "The interim bill is listed", false, "", "The bills could not be searched: " + String.join("; ", bills.problems) + ".");
            else if (found.isEmpty()) { screen.toastPng = null; manual("Verify entered data is stored", how, "The interim bill is listed", "The save showed the success message, but the interim bill is not in List Of Bills and OPD Bill has no list of saved bills. Please confirm with the developers where an interim bill can be seen."); }
            else result("Verify entered data is stored", how, "The interim bill is listed", true, found.size() + " bill(s) of the patient. First: " + first(found), "");
        });
        action("final", () -> { screen.toastPng = null; manual("Final bill", "Look at the choices Final and Consolidated; they are not saved", "A final bill can be saved", "A final bill is not saved by the test: it closes the charges of the test patient, and the next run could not bill them again."); });
        summary();
    }
}
