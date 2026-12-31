package com.kpj.tests.Billing_page;

import com.kpj.pages.Billing_page.BillingPageScreen;
import com.kpj.tests.BillingFlow;

/** Billing &gt; Payment Settlement &gt; Self: the searches, the four tabs and the payment window. No bill is settled. */
public class PaymentSettlementSelfTest extends BillingFlow {

    public PaymentSettlementSelfTest() { super("Billing_Self payment settlement"); }

    public static void main(String[] args) { PaymentSettlementSelfTest t = new PaymentSettlementSelfTest(); try { t.run(); } finally { t.stop(); } }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    /** A patient with an unpaid bill, only looked at. */
    private static final String MRN = System.getProperty("self.mrn", "PRN-01-1340452");

    @Override
    protected void body() {
        meta("Billing - Self payment settlement", "Billing > Payment Settlement > Self", "Search the unpaid bills of 1 year, open every tab, select a bill and open the payment window. The window is closed without a payment.");
        if (!start(new BillingPageScreen(page, "Payment Settlement", "Self", "/billing/self-settlement"))) return;
        screen.tap("All");
        if (!page.locator("#ss-from").isEnabled()) screen.box("Date range", true);
        String dates = screen.lastYear("ss-from", "ss-to");
        if (!result("Enter From Date and To Date", "Select Date range and enter 1 year", "The dates are accepted", screen.ok(), dates, "The dates were not accepted.")) { summary(); return; }
        action("no mrn", () -> {
            String said = screen.tapAndWait("Search", 4000);
            int n = screen.rows().size();
            result("Search without MRN", "Click Search without an MRN", "The unpaid bills are listed, or a message asks for the MRN", n > 0 || !said.isEmpty(), n > 0 ? n + " bill(s) shown" : "Message shown: \"" + said + "\"", "Nothing happened: no bill is listed and no message explains why.");
        });
        action("mrn", () -> {
            screen.enter("ss-mrn", MRN, "MRN");
            String said = screen.tapAndWait("Find Patient", 3000);
            result("Find the patient", "Enter MRN " + MRN + " and click Find Patient", "The patient is shown", screen.text().contains(MRN) || screen.value("ss-mrn").equals(MRN) && said.isEmpty(), "The patient is found", "The patient is not found. " + said);
            said = screen.tapAndWait("Search", 4000);
            result("Search by MRN", "Click Search with the 1 year date range", "The unpaid bills of the patient are listed", !screen.rows().isEmpty() && screen.rows().stream().allMatch(r -> r.contains(MRN)), screen.rows().size() + " bill(s) shown. First: " + first(screen.rows()), "The unpaid bill of the patient is not listed. " + said);
        });
        action("settle", () -> {
            screen.fresh();
            boolean bill = !screen.rows().isEmpty();
            if (!bill) { manual("Settle bill", "Select a bill and click Settle bill", "The payment window opens", "No unpaid bill is listed, so there is nothing to select."); return; }
            screen.inRow("input[type=checkbox]", "").setChecked(true, new com.microsoft.playwright.Locator.SetCheckedOptions().setForce(true));
            String said = screen.tapAndWait("Settle bill", 4000), shown = screen.windowText();
            if (said.contains("till is not open")) { manual("Settle bill", "Select the bill and click Settle bill", "The payment window opens", "The payment window cannot be opened: the till of this login is not open. Message shown: \"" + said + "\"."); return; }
            boolean open = !shown.isEmpty();
            result("Settle bill - open the payment window", "Select the bill and click Settle bill", "The payment window shows the amount", open && shown.contains("Payment"), "The window opened: " + BillingPageScreen.cut(shown, 200) + ". It is closed with Cancel: the bill of this patient is not paid by the test", "The payment window did not open.");
        });
        tabs("List of outstanding bills", "List of payments", "Block patient listing", "Recovery list");
        summary();
    }
}
