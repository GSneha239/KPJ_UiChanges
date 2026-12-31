package com.kpj.tests.Billing_page;

import com.kpj.pages.Billing_page.BillingPageScreen;
import com.kpj.tests.BillingFlow;

/** Billing &gt; Deposit / Receipt (menu entry "Advance"): the list with its filters, a new deposit in cash, printing, and the payment window (never paid by card). */
public class DepositReceipt extends BillingFlow {

    public DepositReceipt() { super("Billing_Official receipt details"); }

    public static void main(String[] args) { DepositReceipt t = new DepositReceipt(); try { t.run(); } finally { t.stop(); } }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Billing - Official receipt details", "Billing > Advance", "Search the deposits of 1 year with every filter, save a cash deposit of 1.00 for the test patient " + INPATIENT + ", check it is stored, and print its receipt.");
        if (!start(new BillingPageScreen(page, "", "Advance", "/billing/advance"))) return;
        action("search", () -> {
            screen.box("Date range", true);
            String dates = screen.lastYear("ad-from", "ad-to");
            result("Enter From Date and To Date", "Select Date range and enter 1 year", "The dates are accepted", screen.ok(), dates, "The dates were not accepted.");
            for (String type : new String[]{"OPD", "IPD", "ALL"}) {
                screen.tap(type);
                String said = screen.tapAndWait("Search", 3000);
                int n = screen.number("List of deposit / receipt\\s*(\\d+)");
                result("Search patient type " + type, "Select " + type + " and click Search", "The deposits of 1 year are listed", n > 0 && !screen.rows().isEmpty(), n + " deposit(s) listed. First: " + first(screen.rows()), "No deposit is listed. " + said);
            }
            screen.option("ad-ft", "Patient", "Deposit/receipt type");
            screen.tapAndWait("Search", 3000);
            result("Search by deposit type", "Select Deposit/receipt type Patient and click Search", "Deposits are listed", screen.ok() && !screen.rows().isEmpty(), screen.number("List of deposit / receipt\\s*(\\d+)") + " deposit(s) listed", "No deposit is listed.");
            screen.option("ad-ag", "Receipt Deposit", "Deposit/receipt against");
            screen.tapAndWait("Search", 3000);
            java.util.List<String> against = new java.util.ArrayList<>(screen.column("Deposit/receipt against"));
            against.removeIf(String::isEmpty); // the total line
            result("Search by deposit against", "Select Deposit/receipt against Receipt Deposit and click Search", "Only Receipt Deposit is listed", screen.ok() && !against.isEmpty() && against.stream().allMatch("Receipt Deposit"::equals), against.size() + " deposit(s) on this page, all Receipt Deposit", "The list also shows other deposits: " + new java.util.TreeSet<>(against) + ".");
        });
        action("cancelled", () -> {
            reopen();
            screen.box("Date range", true);
            screen.lastYear("ad-from", "ad-to");
            screen.tap("ALL");
            screen.box("Cancelled", true);
            screen.tapAndWait("Search", 3000);
            result("Search cancelled deposits", "Select Cancelled and click Search with the 1 year date range", "The cancelled deposits are listed", screen.ok() && !screen.rows().isEmpty(), screen.number("List of deposit / receipt\\s*(\\d+)") + " cancelled deposit(s) listed", "No cancelled deposit is listed.");
        });

        String remark = "Automation deposit " + screen.stamp;
        action("deposit", () -> {
            reopen();
            screen.tap("IPD");
            screen.enter("ad-mrn", INPATIENT, "MRN");
            screen.tap("Find patient");
            page.waitForTimeout(3000);
            result("Find the test patient", "Select IPD, enter MRN " + INPATIENT + " and click Find patient", "The patient is shown", screen.ok() && screen.text().contains("Linda"), "The patient is shown", "The patient is not shown.");
            screen.option("ad-visit", "IPD", "Visit");
            screen.option("ad-type", "Patient", "Deposit/receipt type");
            page.waitForTimeout(1000);
            screen.several("ad-against", "Receipt Deposit", "Deposit/receipt against");
            screen.enter("ad-amt", "1", "Amount");
            screen.enter("ad-rem", remark, "Remark");
            screen.box("Cash", false);
            boolean window = screen.ok() && screen.pressOnScreen("Save");
            result("Payment window", "Clear Cash and click Save", "The payment window opens and shows the amount", window && screen.windowText().contains("PAYABLE 1.00"), "The payment window opened with the amount 1.00. It is closed with Cancel: nothing is paid by card or cheque", "The payment window did not open with the amount.");
            screen.closeWindow();
            screen.problems.clear();
            screen.box("Cash", true);
            if (!result("Enter the deposit", "Enter visit, type Patient, against Receipt Deposit, amount 1.00, remark and select Cash", "All details are entered", screen.ok(), "Amount 1.00, Cash, Remark " + remark, "Not all details could be entered.")) return;
            screen.saveOnScreen("Save");
            if (!saved(screen, "Verify success toast message", "Click Save; read the message shown")) return;
            page.waitForTimeout(2500);
            String row = screen.wholeRow(remark);
            if (row.isEmpty()) { screen.tapAndWait("Search", 3000); row = screen.wholeRow(remark); }
            result("Verify entered data is stored", "Look for the new deposit in the list", "The deposit is listed with its amount and remark", row.contains(remark) && row.contains("1.00"), "Stored: " + row, "The new deposit is not in the list.");
        });
        report("Print receipt", "Click Print for the deposit of the test patient", "The receipt is produced with the name of the patient", "Linda", () -> screen.rowButton("Print receipt", "Linda"));
        report("Re-print receipt", "Click Re-print for the deposit of the test patient", "The copy of the receipt is produced with the name of the patient", "Linda", () -> screen.rowButton("Re-print receipt", "Linda"));
        action("modify", () -> {
            screen.problems.clear();
            var modify = screen.inRow("button:text-is('Modify')", "Linda");
            manual("Change deposit/receipt against", "Look at the Modify button of the deposit", "The deposit can be changed", modify.count() > 0 && modify.isEnabled() ? "The Modify button is on. It is not clicked, because it changes a saved receipt." : "The Modify button is disabled for this login, so it cannot be tested.");
        });
        action("mrn", () -> {
            reopen();
            screen.tap("IPD");
            screen.enter("ad-mrn", INPATIENT, "MRN");
            screen.tapAndWait("Search", 3000);
            java.util.List<String> mrns = new java.util.ArrayList<>(screen.column("MRN"));
            mrns.removeIf(String::isEmpty); // the total line
            result("Search by MRN", "Select IPD, enter MRN " + INPATIENT + " and click Search", "Only the deposits of this patient are listed", !mrns.isEmpty() && mrns.stream().allMatch(INPATIENT::equals), mrns.size() + " deposit(s), all of this patient", "The MRN is not used by the search: the list also shows deposits of other patients (" + mrns.stream().filter(m -> !INPATIENT.equals(m)).count() + " of " + mrns.size() + ").");
        });
        action("mrn all", () -> {
            reopen();
            screen.box("Date range", true);
            screen.lastYear("ad-from", "ad-to");
            screen.tap("ALL");
            screen.enter("ad-mrn", INPATIENT, "MRN");
            screen.tapAndWait("Search", 3000);
            java.util.List<String> mrns = new java.util.ArrayList<>(screen.column("MRN"));
            mrns.removeIf(String::isEmpty); // the total line
            long others = mrns.stream().filter(m -> !INPATIENT.equals(m)).count();
            result("Search by MRN with 1 year and type ALL", "Select ALL, enter 1 year and MRN " + INPATIENT + ", and click Search", "Only the deposits of this patient are listed", !mrns.isEmpty() && others == 0, mrns.size() + " deposit(s), all of this patient", "The MRN is not used by this search: " + others + " of the " + mrns.size() + " deposits shown belong to other patients.");
        });
        action("clear", () -> {
            screen.enter("ad-amt", "5", "Amount");
            screen.tap("Clear");
            result("Clear", "Enter an amount and click Clear", "The form is emptied", !"5".equals(screen.value("ad-amt").replace(".00", "")), "The amount was emptied", "The amount is still on the form.");
        });
        summary();
    }
}
