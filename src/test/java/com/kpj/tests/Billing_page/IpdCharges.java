package com.kpj.tests.Billing_page;

import com.kpj.pages.Billing_page.BillingPageScreen;
import com.kpj.tests.ChargesFlow;
import com.microsoft.playwright.Locator;

/** Billing &gt; IPD Charges for the admitted patient made for these tests. The windows are checked first, because the screen can stop responding once the patient is shown. */
public class IpdCharges extends ChargesFlow {

    public IpdCharges() { super("Billing_IpdCharges"); }

    public static void main(String[] args) { IpdCharges t = new IpdCharges(); try { t.run(); } finally { t.stop(); } }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Billing - IPD Charges", "Billing > IPD Charges", "Use the buttons and tabs, open the charges of the admitted test patient " + INPATIENT + ", select the cost centers and save.");
        if (!start(new BillingPageScreen(page, "", "IPD Charges", "/billing/ipd-charges"))) return;
        searchPatientWindow();
        look("Hourly Charges without a patient", "Hourly Charges", "A message asks for the MRN", "Enter MRN");
        action("get bill", () -> {
            String said = screen.tapAndWait("Get Bill", 5000);
            result("Get Bill without a number", "Click Get Bill with an empty Bill No.", "A message asks for the bill number", !said.isEmpty(), "Message shown: \"" + said + "\"", "Nothing happened and no message appeared.");
        });
        tabs("Bill Details", "Package Service", "Package Item", "Cancelled Charges");

        screen.fresh();
        screen.enter("ipdMrn", INPATIENT, "MRN");
        byte[] before = page.screenshot();
        screen.tap("Find patient");
        if (!responds(60)) {
            // nothing on this page can be read or clicked any more, so the picture is the one taken before the click
            step(before, "Find the test patient", "Enter MRN " + INPATIENT + " and click Find patient", "The patient and the charges are shown",
                    "The page stops responding after Find patient. It was still frozen after 60 seconds, so the charges cannot be opened, entered or saved. The picture was taken just before the click.", "FAIL");
            step(before, "Enter and save the charges", "Select the cost centers and click Save", "The charges are saved", "Not tested: the page is frozen (see the step before).", "MANUAL");
            addSummary("Result", "FAILED — the page freezes when a patient is opened");
            return;
        }
        int seconds = screen.waitCharges(75);
        if (!result("Find the test patient", "Enter MRN " + INPATIENT + " and click Find patient", "The patient and the charges are shown", seconds >= 0, screen.rows().size() + " charge line(s) shown after " + seconds + " seconds", "The charges of the patient are not shown.")) { summary(); return; }
        filter("#ipdQf");
        report("CSV", "Click CSV", "A CSV file with the charges is downloaded", () -> screen.button("CSV"));
        report("PDF", "Click PDF", "A PDF file with the charges is downloaded", () -> screen.button("PDF"));
        approvedAmount();
        action("save", () -> {
            int lines = screen.costCenters(COST_CENTER);
            if (!result("Enter the details", "Select the cost center on every line", "All details are entered", screen.ok(), lines + " line(s) with cost center " + COST_CENTER, "Not all details could be entered.")) return;
            save("Verify success toast message", "Click Save and answer the questions", "The server refused the charges.");
        });
        summary();
    }

    /** False when the page does not answer at all for this long. */
    private boolean responds(int seconds) {
        long end = System.currentTimeMillis() + seconds * 1000L;
        int answers = 0;
        while (System.currentTimeMillis() < end) {
            try { page.locator("main").innerText(new Locator.InnerTextOptions().setTimeout(4000)); if (++answers >= 3) return true; }
            catch (Exception e) { answers = 0; }
            try { Thread.sleep(1500); } catch (InterruptedException e) { return false; }
        }
        return false;
    }
}
