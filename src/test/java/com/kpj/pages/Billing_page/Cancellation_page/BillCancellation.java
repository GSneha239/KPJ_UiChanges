package com.kpj.pages.Billing_page.Cancellation_page;

import com.kpj.pages.Billing_page.BillingPageScreen;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

import java.time.LocalDate;

/** Billing &gt; Cancellation &gt; Bill of the redesigned nHIS UI (heading "Bill cancellation"). */
public class BillCancellation extends BillingPageScreen {

    private static final String CANCEL_REQUEST = "**/bill-cancellation/cancel";

    public BillCancellation(Page page) { super(page, "Cancellation", "Bill", "/billing/bill-cancellation"); }

    /** Save cancels the selected bill at once, without a question: as long as this is on, the browser never sends that request. */
    public void neverCancel(boolean on) {
        if (on) page.route(CANCEL_REQUEST, r -> { System.out.println("BillCancellation: the cancel request was stopped"); r.abort(); });
        else page.unroute(CANCEL_REQUEST);
    }

    /** This screen writes the button "Company approved amount" with small letters. */
    @Override
    protected Locator press(String text) { return super.press(text.equals("Company Approved Amount") ? "Company approved amount" : text); }

    /** Clicks Attachment in the row of the bill without waiting for the window; the message shown, "" when none. */
    public String attachmentMessage(String bill) {
        begin();
        if (!click(rowButton("Attachment", bill), "Attachment")) return "";
        for (int i = 0; i < 20; i++) { if (message().count() > 0) { keepMessage(); break; } page.waitForTimeout(250); }
        return lastToast;
    }

    /** Enters the MRN and clicks Find patient; the message shown, "" when none. */
    public String findPatient(String type, String mrn) {
        tap(type);
        enter("bc-mrn", mrn, "MRN");
        String said = tapAndWait("Find patient", 3500);
        page.waitForTimeout(800);
        return said;
    }

    public String dates(LocalDate from, LocalDate to) { return "From Date " + enterDate("bc-from", from, "From Date") + ", To Date " + enterDate("bc-to", to, "To Date"); }

    /** Clicks Search and waits for the answer; the message shown, "" when none. */
    public String searchBills() { return tapAndWait("Search Bill", 3000); }

    public int bills() { return number("List of bills \\(?(\\d+)"); }

    public int cancelledBills() { return number("List of cancelled bills \\(?(\\d+)"); }

    /** An amount of the bill; -1 when it is not a number. An empty amount counts as 0. */
    public double amount(String column, String bill) {
        String shown = inRow("[col-id='" + column + "']", bill).innerText(new Locator.InnerTextOptions().setTimeout(5000)).replace(",", "").trim();
        try { return shown.isEmpty() ? 0 : Double.parseDouble(shown); } catch (NumberFormatException e) { return -1; }
    }

    /** Selects or clears the checkbox of the bill; false when it did not change. */
    public boolean selectBill(String bill, boolean on) {
        Locator box = inRow("input[type=checkbox]", bill);
        if (box.isChecked() != on) box.click(new Locator.ClickOptions().setForce(true).setTimeout(8000));
        page.waitForTimeout(500);
        return box.isChecked() == on;
    }
}
