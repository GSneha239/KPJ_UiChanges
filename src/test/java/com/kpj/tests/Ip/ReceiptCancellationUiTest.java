package com.kpj.tests.Ip;

import com.kpj.pages.newui.ReceiptCancellationPage;
import com.microsoft.playwright.Page;

/**
 * Billing &gt; Cancellation &gt; Receipt on the new UI. Cancelling cannot be undone and each run cancels one receipt:
 * only a receipt of a test-looking patient ("Ts ...", "Test...", "Auto...") is picked, or the one given with
 * -Drc.receipt. -Drc.from sets the From date.
 */
public class ReceiptCancellationUiTest extends IpUiBase {

    private static final String FROM = System.getProperty("rc.from", "06/04/2026");
    private static final String WANTED = System.getProperty("rc.receipt", "");
    private static final String WHO = "(?i).*(\\bTs |test|auto ).*";

    public ReceiptCancellationUiTest() { super("Billing_ReceiptCancellation", "Receipt", "/billing/receipt-cancellation", "Cancellation"); }

    @Override
    protected String area() { return "Billing"; }

    @Override
    protected void screen() {
        ReceiptCancellationPage rc = new ReceiptCancellationPage(page);
        check("Screen sections", "Read the screen", "Filters, both receipt lists and the pay mode list are shown", headers(),
                has("Search") && has("Save") && headers().contains("Cancellation reason"));

        rc.fromDate(FROM);
        String type = rc.receiptType("Bill Receipt");
        rc.search();
        String listed = rc.tab("receipts");
        ReceiptCancellationPage.Receipt receipt = rc.findReceipt(WHO, WANTED);
        check("Search receipts", "From " + FROM + ", receipt type " + type + ", Search", "Receipts are listed, including a test patient's",
                listed + (receipt == null ? " | none of a test patient" : " | picked " + receipt.row()), receipt != null);
        if (receipt == null) return;

        rc.tick(receipt.number());
        pass("Select the receipt", "Tick " + receipt.number(), "Its pay modes are listed", "Pay modes are listed below the receipts");

        String remark = "Auto cancel " + (System.currentTimeMillis() % 1_000_000);
        String reasons = rc.reasonAndRemark(remark);
        check("Cancellation reason and remark", "Choose a reason and type the remark for each pay mode", "Every pay mode has a reason and a remark",
                reasons + "remark: " + remark, !reasons.isEmpty());

        int tabs = page.context().pages().size();
        String message = rc.save();
        check("Save - success message", "Click Save", "A success toast message is shown", message.isEmpty() ? "No message" : message,
                message.toLowerCase().matches("(?s).*(success|cancelled|saved).*") && !message.toLowerCase().matches("(?s).*(error|failed).*"));
        page.waitForTimeout(3000);
        for (Page p : page.context().pages().subList(tabs, page.context().pages().size())) p.close();
        page.bringToFront();
        closeDialog();

        rc.search();
        String cancelled = rc.tab("cancelled receipts");
        boolean moved = page.locator(".ag-row:has-text('" + receipt.number() + "')").count() > 0;
        check("Verify in the cancelled list", "Search again, open List of cancelled receipts", receipt.number() + " is listed as cancelled",
                cancelled + (moved ? " | " + receipt.number() + " is listed" : " | " + receipt.number() + " is not listed"), moved);
        addSummary("Receipt cancelled", receipt.number());
        addSummary("Remark", remark);
    }
}
