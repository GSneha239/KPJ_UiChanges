package com.kpj.tests.Billing_page;

import com.kpj.pages.Billing_page.BillingPageScreen;
import com.kpj.tests.ChargesFlow;

/** Billing &gt; IPD Bill for the admitted patient made for these tests: every window, filter and tab, the charges and an interim bill. The admission is never closed. */
public class IpdBill extends ChargesFlow {

    public IpdBill() { super("Billing_IpdBill"); }

    public static void main(String[] args) { IpdBill t = new IpdBill(); try { t.run(); } finally { t.stop(); } }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    private static final String CAUSE = "The screen sends the charge without its emergency mark, and the server refuses it.";

    @Override
    protected void body() {
        meta("Billing - IPD Bill", "Billing > IPD Bill", "Open the bill of the admitted test patient " + INPATIENT + ", use every button and tab, save the charges, and save an interim bill.");
        if (!start(new BillingPageScreen(page, "", "IPD Bill", "/billing/ipd-bill"))) return;
        searchPatientWindow();
        if (!findPatient("ipdMrn", INPATIENT)) { summary(); return; }
        approvedAmount("SELFPAY / CASH CUSTOMER"); // the window lists only the amounts of the payor of the bill
        hourly("Hourly Charges", "hcName", "VENTILATOR");
        discount("Discount Details", "ipdDiscPct", "ipdDiscAmt");
        action("surcharge", () -> {
            String said = screen.tapAndWait("Add Surcharge", 4000);
            if (said.contains("Not Any Surcharge")) manual("Add Surcharge", "Click Add Surcharge", "A surcharge is added", "No surcharge service is set up in this system. Message shown: \"" + said + "\"");
            else result("Add Surcharge", "Click Add Surcharge", "A surcharge is added", said.toLowerCase().contains("success") || !screen.windowText().isEmpty(), "Shown: " + said + " " + BillingPageScreen.cut(screen.windowText(), 150), "Nothing happened. " + said);
        });
        action("get bill", () -> {
            String said = screen.tapAndWait("Get Bill", 5000);
            result("Get Bill without a number", "Click Get Bill with an empty Bill No.", "A message asks for the bill number", !said.isEmpty(), "Message shown: \"" + said + "\"", "Nothing happened and no message appeared.");
        });
        filter("#ipdQf");
        report("CSV", "Click CSV", "A CSV file with the charges is downloaded", () -> screen.button("CSV"));
        report("PDF", "Click PDF", "A PDF file with the charges is downloaded", () -> screen.button("PDF"));
        tabs("Bill Details", "Package Service", "Package Item", "Cancelled Charges");
        action("totals", () -> {
            double excl = parse(screen.find("TOTAL EXCL\\. NON-\\s*CONTRACTUAL\\s*([\\d.,-]+)"));
            result("Totals", "Read the totals below the charges", "No total is below zero", excl >= 0, "Total excl. non-contractual " + excl, "Total excl. non-contractual shows " + excl + ".");
        });
        action("charges", () -> {
            screen.box("Charges Only", true);
            String said = screen.saveBill("Save");
            result("Save without a cost center", "Select Charges Only and click Save with no cost center", "A message asks for the cost center", said.contains("Cost Center"), "Message shown: \"" + said + "\"", "The screen did not ask for the cost center.");
            screen.problems.clear();
            int lines = screen.costCenters(COST_CENTER);
            screen.enter("ipdFootRemark", "Automation " + screen.stamp, "Remark");
            if (!result("Enter the details", "Select the cost center on every line and enter a remark", "All details are entered", screen.ok(), lines + " line(s) with cost center " + COST_CENTER, "Not all details could be entered.")) return;
            save("Save the charges - verify success toast message", "Select Charges Only, click Save and answer the questions", CAUSE);
        });
        action("interim", () -> {
            screen.problems.clear();
            screen.box("Interim", true);
            if (!result("Select Interim", "Select Interim", "Interim is selected", screen.ok(), "Interim is selected", "Interim could not be selected.")) return;
            save("Save the interim bill - verify success toast message", "Click Save and answer the questions; the admission is not closed", CAUSE);
        });
        action("final", () -> { screen.toastPng = null; manual("Final bill and Discharge", "Look at the choice Final and the Discharge button; they are not used", "A final bill can be saved", "A final bill is not saved by the test: it closes the admission of the test patient that every run needs."); });
        summary();
    }

    private static double parse(String n) { try { return Double.parseDouble(n.replace(",", "")); } catch (Exception e) { return 0; } }
}
