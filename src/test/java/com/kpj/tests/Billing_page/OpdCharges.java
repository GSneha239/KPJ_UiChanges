package com.kpj.tests.Billing_page;

import com.kpj.pages.Billing_page.BillingPageScreen;
import com.kpj.tests.ChargesFlow;

/** Billing &gt; OPD Charges for the outpatient made for these tests: every window, filter and tab, a new service, and Save. */
public class OpdCharges extends ChargesFlow {

    public OpdCharges() { super("Billing_OpdCharges"); }

    public static void main(String[] args) { OpdCharges t = new OpdCharges(); try { t.run(); } finally { t.stop(); } }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    private static final String SERVICE = System.getProperty("bill.service", "CON0001");

    @Override
    protected void body() {
        meta("Billing - OPD Charges", "Billing > OPD Charges", "Open the charges of the test patient " + OUTPATIENT + ", use every button and tab, add the service " + SERVICE + ", save, and check the charge is stored.");
        if (!start(new BillingPageScreen(page, "", "OPD Charges", "/billing/opd-charges"))) return;
        searchPatientWindow();
        if (!findPatient("ob-mrn", OUTPATIENT)) { summary(); return; }
        approvedAmount();
        procedure();
        hourly("Hourly charges", "ohName", "Hourly Charges");
        discount("Discount & tax details", "ob-dpct", "ob-damt");
        filter("main input[placeholder='Filter services']");
        action("issues", () -> {
            boolean open = screen.rowWindow("Show", "MED-00001");
            if (!open) { screen.fresh(); screen.inRow("button:text-is('Show')", "MED-00001").click(); page.waitForTimeout(3000); open = !screen.windowText().isEmpty(); }
            result("Issues of the medicine line", "Click Show for the medicine line", "The issued medicines are shown", open, "The window opened: " + BillingPageScreen.cut(screen.windowText(), 180), "The window did not open.");
        });
        action("user details", () -> {
            screen.fresh();
            screen.inRow("button:text-is('View')", "MR1000").click();
            page.waitForTimeout(2500);
            result("User details", "Click View for the registration fee", "The user who added the charge is shown", !screen.windowText().isEmpty(), "The window opened: " + BillingPageScreen.cut(screen.windowText(), 180), "The window did not open.");
        });
        report("Excel", "Click Excel", "An Excel file with the charges is downloaded", () -> screen.button("Excel"));
        report("PDF", "Click PDF", "A PDF file with the charges is downloaded", () -> screen.button("PDF"));
        tabs("Bill details", "Package service", "Package item", "Cancelled charges");
        action("show all", () -> {
            for (String box : new String[]{"Show all visit charges", "Show all payor charges"}) {
                screen.problems.clear();
                screen.box(box, true);
                screen.waitLoaded(45);
                result(box, "Select " + box, "The charges are listed", screen.ok() && !screen.rows().isEmpty(), screen.rows().size() + " charge line(s) shown", "No charge is shown.");
                screen.box(box, false);
                screen.waitLoaded(45);
            }
        });
        action("self amount", () -> {
            screen.problems.clear();
            screen.enter("ob-self", "1", "Self amount");
            screen.tap("Apply");
            String self = screen.find("\\bSelf ([\\d.,]+)");
            result("Self amount", "Enter Self amount 1 and click Apply", "The patient pays 1.00 of the bill", self.equals("1.00"), "Self " + self, "The self amount shows " + self + ".");
            screen.tap("Clear");
        });
        action("service", () -> {
            reopen();
            if (!findPatient("ob-mrn", OUTPATIENT)) return;
            int before = screen.rows().size();
            String chosen = screen.suggestion("ob-scode", SERVICE, "Service code");
            screen.enter("ob-sqty", "1", "Qty");
            screen.button("Add").click();
            page.waitForTimeout(3500);
            boolean added = screen.rows().stream().anyMatch(r -> r.contains(SERVICE));
            if (!result("Add a service", "Search the service " + SERVICE + ", enter quantity 1 and click Add", "The service is added to the list", screen.ok() && added, "Added " + chosen, "The service was not added.")) return;
            screen.deleteLine(SERVICE);
            result("Delete the new line", "Click Delete for the new service", "The line is removed", screen.rows().size() == before, "The line was removed", "The line is still in the list.");
            screen.suggestion("ob-scode", SERVICE, "Service code");
            screen.enter("ob-sqty", "1", "Qty");
            screen.button("Add").click();
            page.waitForTimeout(3500);
            int lines = screen.costCenters(COST_CENTER);
            screen.option("ob-vby", USER, "Validated by");
            screen.enter("ob-prem", "Automation " + screen.stamp, "Remark");
            if (!result("Enter the details", "Select the cost center on every line, Validated by and a remark", "All details are entered", screen.ok(), lines + " line(s) with cost center " + COST_CENTER + ", Validated by " + USER, "Not all details could be entered.")) return;
            if (!save("Verify success toast message", "Click Save; read the message shown", "The screen sends the new service without its validation date, and the server refuses it.")) return;
            reopen();
            if (!findPatient("ob-mrn", OUTPATIENT)) return;
            result("Verify entered data is stored", "Open the patient again and look for the service", "The service is listed", screen.rows().stream().anyMatch(r -> r.contains(SERVICE)), "The service " + SERVICE + " is stored", "The service is not listed, although it was saved.");
        });
        action("cancel", () -> {
            screen.tap("Cancel");
            page.waitForTimeout(1500);
            result("Cancel", "Click Cancel", "The form is emptied", !screen.value("ob-mrn").equals(OUTPATIENT) || !page.url().contains("opd-charges"), "The form was emptied", "The patient is still on the screen.");
        });
        summary();
    }
}
