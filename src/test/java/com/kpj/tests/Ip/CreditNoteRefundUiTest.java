package com.kpj.tests.Ip;

import com.kpj.pages.newui.CreditNoteRefundUiPage;
import com.kpj.pages.newui.CreditNoteRefundUiPage.CreditNote;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Response;

import java.util.ArrayList;
import java.util.List;

/**
 * Billing &gt; Refund &gt; Credit Note Refund on the new UI, from the user's recorded steps (2026-12-30): From date, Search, click a credit
 * note, amount, approver, remark, Save (Cash Counter / Refund To warnings), payment popup with AMEX - MAYBANK. The recording could not
 * finish with AMEX (no credit card type offered), so the test then pays with CASH, saves and checks the refund is kept.
 * Each run saves one real refund of 1.00 on a test patient's credit note; it stays pending approval.
 * Options: -Dcnr.from, -Dcnr.cn, -Dcnr.amount.
 */
public class CreditNoteRefundUiTest extends IpUiBase {

    private static final String FROM = System.getProperty("cnr.from", "04/05/2026");
    private static final String CN = System.getProperty("cnr.cn", "");
    private static final String RECORDED = "CN0000000229";
    private static final String AMOUNT = System.getProperty("cnr.amount", "1");

    public CreditNoteRefundUiTest() { super("Billing_CreditNoteRefund", "Credit Note Refund", "/billing/credit-note-refund", "Billing", "Refund"); }

    @Override
    protected String area() { return "Billing"; }

    private static String shown(String message) { return message.isEmpty() ? "No message" : message; }

    private static boolean test(CreditNote c) { return c.patient().matches("(?i)(.*\\b(test|auto).*|(sa|ts)[_ -].*)"); }

    @Override
    protected void screen() {
        CreditNoteRefundUiPage cr = new CreditNoteRefundUiPage(page);
        String from = cr.fromDate(FROM);
        cr.search();
        check("Search", "From date " + FROM + ", Search", "Approved credit notes are listed", "From " + from + "; " + cr.creditNotes().size() + " credit note(s) found, " + cr.shownCreditNotes() + " drawn",
                from.equals(FROM) && !cr.creditNotes().isEmpty() && cr.shownCreditNotes() > 0);

        double amount = Double.parseDouble(AMOUNT);
        List<CreditNote> usable = new ArrayList<>(cr.creditNotes().stream().filter(c -> c.balance() >= amount && (CN.isEmpty() ? test(c) : c.number().equals(CN))).toList());
        usable.sort(java.util.Comparator.comparing(c -> !c.number().equals(RECORDED)));
        CreditNote cn = null;
        List<String> tried = new ArrayList<>();
        for (CreditNote c : usable) {
            cr.open(c);
            double left = cr.total("Amount available for refund");
            tried.add(c.number() + ": " + left + " available");
            if (left >= amount) { cn = c; break; }
        }
        check("Pick a credit note", "Click a test patient's credit note that still has an amount to refund", "Its refunds and totals are shown", tried.isEmpty() ? "No test patient's credit note has a balance" : String.join("; ", tried), cn != null);
        if (cn == null) return;
        double available = cr.total("Amount available for refund");
        List<String> before = cr.refunds();

        String approver = cr.choose("Approved by", "Vendor 2");
        String typed = cr.amount(AMOUNT);
        String remark = "Auto CN refund " + System.currentTimeMillis() % 1000000;
        cr.remark(remark);
        check("Fill the refund", "Approved by, amount " + AMOUNT + ", remark", "The values are kept", approver + " / " + typed + " / " + remark, !approver.contains("Select") && typed.matches(AMOUNT + "(\\.0+)?"));
        String m = cr.save();
        check("Save without a cash counter", "Save", "\"Please Select Cash Counter\" is shown", shown(m), m.contains("Cash Counter"));
        String counter = cr.choose("Cash counter", "CREDIT COMPANY 3");
        m = cr.save();
        check("Save without Refund to", "Cash counter " + counter + ", Save", "\"Please Select Refund To\" is shown", shown(m), m.contains("Refund To"));
        String to = cr.choose("Refund to", "Patient");
        m = cr.save();
        String popup = cr.paymentText();
        check("Save opens the payment popup", "Refund to " + to + ", Save", "The payment popup opens with the amount payable", popup.isEmpty() ? "No popup; " + shown(m) : popup.substring(0, Math.min(200, popup.length())),
                popup.contains(String.format("PAYABLE %.2f", amount)));
        if (popup.isEmpty()) return;

        String mode = cr.paymentMode("AMEX - MAYBANK");
        m = cr.addPayment();
        check("AMEX without a transaction number", "Payment mode " + mode + ", Add", "\"Please Enter Transaction Number\" is shown", shown(m), m.contains("Transaction Number"));
        List<String> types = cr.cardTypes();
        String none = cr.paymentText().contains("No active credit card type") ? " (\"No active credit card type is configured for the selected bank.\")" : "";
        check("AMEX credit card type", "Open the required Credit card type list", "At least one card type can be chosen", String.join(", ", types) + none, types.stream().anyMatch(t -> !t.contains("No results") && !t.equals("Select")));

        mode = cr.paymentMode("CASH");
        m = cr.addPayment();
        popup = cr.paymentText();
        check("Pay with CASH", "Payment mode " + mode + ", Add", "The payment is added and covers the refund", (m.isEmpty() ? "" : m + "; ") + (popup.contains("Fully covered") ? "Fully covered" : popup.substring(0, Math.min(250, popup.length()))), popup.contains("Fully covered"));

        List<Page> tabs = new ArrayList<>();
        List<String> calls = new ArrayList<>();
        page.context().onPage(tabs::add);
        java.util.function.Consumer<Response> log = r -> { if (r.request().method().equals("POST") && r.url().contains("/api/billing/refunds/")) calls.add(r.status() + " " + r.url().replaceAll(".*/", "")); };
        page.onResponse(log);
        m = cr.ok();
        check("OK - success message", "Click OK in the payment popup", "A success message is shown", shown(m) + "; server: " + calls, m.toLowerCase().contains("success") || m.toLowerCase().contains("saved"));
        page.waitForTimeout(4000);
        page.offResponse(log);
        for (Page tab : tabs) {
            try { tab.waitForLoadState(); } catch (Exception slow) { /* judged by what it shows */ }
            tab.waitForTimeout(4000);
            String text = pdf(tab.url());        // the browser's PDF viewer has no readable text
            step(tab, "Refund receipt in another tab", "Look at the tab that opens after OK", "The receipt shows credit note " + cn.number() + " and the patient's MRN", tab.url().replaceAll("\\?.*", "") + "; "
                    + (text.contains(cn.number()) ? "" : "credit note number not found; ") + "text: " + text.substring(0, Math.min(500, text.length())), text.contains(cn.number()) && text.contains(cn.mrn()) ? "PASS" : "FAIL");
            tab.close();
        }
        if (tabs.isEmpty()) check("Refund receipt in another tab", "Look for the tab that opens after OK", "The refund receipt opens", "No tab opened", false);
        page.bringToFront();

        goTo("/billing/credit-note", "Billing");        // leave the screen so it opens fresh
        goTo("/billing/credit-note-refund", "Billing", "Refund");
        cr = new CreditNoteRefundUiPage(page);
        cr.fromDate(FROM);
        cr.search();
        cr.open(cn);
        List<String> added = new ArrayList<>(cr.refunds());
        added.removeAll(before);
        double now = cr.total("Amount available for refund");
        String row = added.isEmpty() ? "" : cr.refundRow(added.get(0));
        check("Verify the refund is kept", "Open the screen again, Search, click " + cn.number(), "One new refund of " + AMOUNT + " with the remark is listed", added.isEmpty() ? "No new refund is listed" : row,
                added.size() == 1 && row.contains(remark) && row.contains(String.format("%.2f", amount)));
        check("Amount available goes down", "Read \"Amount available for refund\"", "It goes down by " + AMOUNT, available + " -> " + now, Math.abs(available - now - amount) < 0.001);
        if (!added.isEmpty()) {
            String date = cr.refundCell(added.get(0), "refundtime"), today = java.time.LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy"));
            check("Refund date", "Read \"Refund/Cancellation date time\" of " + added.get(0), "Today, " + today, date + " (credit note generated " + cr.refundCell(added.get(0), "date") + ")", date.startsWith(today));
        }
        addSummary("Refund", (added.isEmpty() ? "?" : added.get(0)) + " of " + AMOUNT + " on " + cn.number() + " (MRN " + cn.mrn() + ")");
        addSummary("Not clicked", "Approve tick box");
    }

    private String pdf(String url) {
        try {
            byte[] body = page.context().request().get(url, com.microsoft.playwright.options.RequestOptions.create().setTimeout(90000).setIgnoreHTTPSErrors(true)).body();
            if (body.length < 4 || !new String(body, 0, 4).equals("%PDF")) return "not a PDF";
            try (var doc = org.apache.pdfbox.pdmodel.PDDocument.load(body)) { return new org.apache.pdfbox.text.PDFTextStripper().getText(doc).replaceAll("\\s+", " ").trim(); }
        } catch (Exception e) { return "could not be read: " + e.getMessage(); }
    }
}
