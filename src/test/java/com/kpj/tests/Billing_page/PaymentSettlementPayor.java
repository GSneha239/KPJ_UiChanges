package com.kpj.tests.Billing_page;

import com.kpj.pages.Billing_page.BillingPageScreen;
import com.kpj.tests.BillingFlow;

/** Billing &gt; Payment Settlement &gt; Payor (menu entry "Company"): the searches, the deposits and bills, the allocations and the demand letter. No bill is settled. */
public class PaymentSettlementPayor extends BillingFlow {

    public PaymentSettlementPayor() { super("Billing_Payment settlement - Company"); }

    public static void main(String[] args) { PaymentSettlementPayor t = new PaymentSettlementPayor(); try { t.run(); } finally { t.stop(); } }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    private static final String PAYOR = System.getProperty("pss.payor", "AIA BHD. (EB)");

    @Override
    protected void body() {
        meta("Billing - Payment settlement - Company", "Billing > Payment Settlement > Company", "Search the unpaid bills of the payor " + PAYOR + " for 1 year, look at its deposits and allocations, and print the demand letter. No bill is settled.");
        if (!start(new BillingPageScreen(page, "Payment Settlement", "Company", "/billing/company-settlement"))) return;
        action("no payor", () -> {
            String said = screen.tapAndWait("Search", 3000);
            result("Search without Payor", "Click Search without a Payor", "A message asks for the Payor", !said.isEmpty(), "Message shown: \"" + said + "\"", "Nothing happened and no message explains that the Payor is required.");
        });
        screen.fresh();
        screen.tap("All");
        screen.box("From date", true);
        String dates = screen.lastYear("cs-from", "cs-to"), payor = screen.option("cs-payor", PAYOR, "Payor");
        if (!result("Enter the filters", "Select From date, enter 1 year, and select the Payor", "The filters are accepted", screen.ok(), dates + ", Payor " + payor, "The filters were not accepted.")) { summary(); return; }
        action("search", () -> {
            int[] found = new int[3];
            int k = 0;
            for (String type : new String[]{"OPD", "IPD", "All"}) {
                screen.tap(type);
                String said = screen.tapAndWait("Search", 4000);
                int deposits = screen.number("Pending deposit - receipt\\s*(\\d+)"), bills = screen.number("List of bills\\s*(\\d+)");
                found[k++] = bills;
                result("Search " + type, "Select " + type + " and click Search", "The deposits and the unpaid bills of the payor are listed", deposits >= 0 && bills >= 0 && (bills > 0 || !type.equals("All")), deposits + " deposit(s) and " + bills + " unpaid bill(s) listed. " + said, "No unpaid bill is listed. " + said);
            }
            result("OPD and IPD add up", "Compare the three searches", "OPD and IPD together give All", found[2] == found[0] + found[1], found[0] + " + " + found[1] + " = " + found[2], "All lists " + found[2] + " unpaid bills, but OPD (" + found[0] + ") and IPD (" + found[1] + ") together only " + (found[0] + found[1]) + ". Some bills are missing when OPD or IPD is selected.");
        });
        action("filter bill", () -> {
            String bill = screen.column("Bill no.").stream().filter(b -> !b.isEmpty()).findFirst().orElse("");
            page.locator("main input[placeholder='Filter bill no.']").fill(bill);
            page.waitForTimeout(1200);
            java.util.List<String> left = screen.column("Bill no.");
            result("Filter bill no.", "Enter bill no. " + bill + " in the filter", "Only this bill is listed", !bill.isEmpty() && !left.isEmpty() && left.stream().allMatch(bill::equals), left.size() + " bill(s) listed: " + bill, "The list shows " + left.size() + " bills.");
            page.locator("main input[placeholder='Filter bill no.']").fill("");
            page.waitForTimeout(800);
        });
        action("settle", () -> {
            screen.fresh();
            screen.tapAndWait("Settle bill", 4000);
            boolean open = !screen.windowText().isEmpty();
            result("Settle bill without a selection", "Click Settle bill with no deposit and no bill selected", "A message asks to select a bill", !open && !screen.lastToast.isEmpty(), "Message shown: \"" + screen.lastToast + "\"", "No message appeared. " + BillingPageScreen.cut(screen.windowText(), 150));
            screen.toastPng = null;
            manual("Settle a bill", "Look at the Settle bill button; no bill is settled", "The bill is settled", "Settling uses up a real deposit of the payor for the bill of another patient, so the test does not do it.");
        });
        String bill = screen.column("Bill no.").stream().filter(b -> b.matches("[A-Z]+\\d+")).findFirst().orElse("");
        report("Demand letter", "Select the Payor and click Demand letter", "The demand letter lists the unpaid bills of this screen, such as " + bill, bill, () -> screen.button("Demand letter"));
        tabs("List of outstanding bills", "List of allocation");
        action("bill details", () -> {
            screen.openTabNamed("List of allocation");
            screen.fresh();
            String before = screen.text();
            screen.inRow("button:text-is('Bill details')", "").click();
            page.waitForTimeout(3000);
            String window = screen.windowText(), now = screen.text();
            result("Bill details", "Click Bill details for the first allocation", "The bills paid by the allocation are shown", !window.isEmpty() || !now.equals(before), "Shown: " + BillingPageScreen.cut(window.isEmpty() ? now.substring(Math.max(0, now.length() - 200)) : window, 200), "Nothing opened.");
        });
        summary();
    }
}
