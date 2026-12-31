package com.kpj.pages.newui;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Response;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Billing &gt; Refund &gt; Credit Note Refund on the new UI (/billing/credit-note-refund). Two grids: credit notes (0) and refunds (1).
 * The Approve tick box of a refund is never touched.
 */
public class CreditNoteRefundUiPage {

    public record CreditNote(String number, String mrn, String patient, double balance) { }

    private final Page page;
    private List<CreditNote> creditNotes = new ArrayList<>();

    public CreditNoteRefundUiPage(Page page) {
        this.page = page;
        page.setViewportSize(3600, 1800);        // the grids only draw the columns in view
        page.waitForTimeout(1000);
    }

    private static String text(JsonObject o, String k) { return o.has(k) && !o.get(k).isJsonNull() ? o.get(k).getAsString().trim() : ""; }

    public String fromDate(String ddMMyyyy) {
        Locator f = page.locator("#cnr-from");
        f.click();
        f.press("Control+a");
        f.pressSequentially(ddMMyyyy);
        f.press("Tab");
        page.keyboard().press("Escape");
        page.waitForTimeout(500);
        return f.inputValue();
    }

    public void creditNoteNo(String number) { page.locator("#cnr-cn").fill(number); }

    /** Clicks Search and keeps the credit notes the server returned (the grid does not show the patient). */
    public void search() {
        Response r = page.waitForResponse(x -> x.url().contains("credit-note-refund/fetch") && String.valueOf(x.request().postData()).contains("GETCREDITBILLDETAILSFORREFUND"),
                new Page.WaitForResponseOptions().setTimeout(60000), () -> page.locator("main button:text-is('Search')").first().click());
        creditNotes = new ArrayList<>();
        JsonArray all = JsonParser.parseString(r.text()).getAsJsonArray();
        for (var e : all) {
            JsonObject o = e.getAsJsonObject();
            creditNotes.add(new CreditNote(text(o, "tranno"), text(o, "mrno"), text(o, "patientfullinfo"), number(text(o, "balanceamountself"))));
        }
        page.waitForTimeout(3000);
    }

    public List<CreditNote> creditNotes() { return creditNotes; }

    private Locator grid(int i) { return page.locator("main .ag-root-wrapper").nth(i); }

    private Locator row(int grid, String number) { return grid(grid).locator(".ag-row").filter(new Locator.FilterOptions().setHasText(number)).first(); }

    public int shownCreditNotes() { return grid(0).locator(".ag-row").count(); }

    /** Clicks the credit note; searches by its number first when it is not on the part of the list that is drawn. */
    public void open(CreditNote cn) {
        if (grid(0).locator(".ag-row").filter(new Locator.FilterOptions().setHasText(cn.number())).count() == 0) {
            creditNoteNo(cn.number());
            search();
        }
        row(0, cn.number()).locator(".ag-cell[col-id='netbillamount']").click();
        page.waitForTimeout(4000);
    }

    public List<String> refunds() { return grid(1).locator(".ag-row .ag-cell[col-id='tranno']").allInnerTexts().stream().map(String::trim).toList(); }

    public String refundRow(String number) { return row(1, number).innerText().replaceAll("\\s+", " ").trim(); }

    public String refundCell(String number, String col) { return row(1, number).locator(".ag-cell[col-id='" + col + "']").first().innerText().trim(); }

    /** The value beside "Total refund" / "Amount available for refund" etc. */
    public double total(String label) {
        Matcher m = Pattern.compile(label + " ([\\d,.]+)").matcher(page.locator("main").innerText().replaceAll("\\s+", " "));
        return m.find() ? number(m.group(1)) : -1;
    }

    private static double number(String t) {
        String n = t.replaceAll("[^0-9.-]", "");
        return n.isEmpty() ? 0 : Double.parseDouble(n);
    }

    private Locator select(Locator root, String label) { return root.locator("label:text-matches('^" + label + "', 'i')").locator("xpath=..").locator("p-select").first(); }

    private String choose(Locator root, String label, String wanted) {
        Locator s = select(root, label);
        s.click();
        page.waitForTimeout(1000);
        Locator all = page.locator("li[role=option]");
        Locator o = all.getByText(wanted, new Locator.GetByTextOptions().setExact(true));
        (o.count() > 0 ? o : all).first().click();
        page.waitForTimeout(1500);
        return s.locator(".p-select-label").innerText().trim();
    }

    /** "Cash counter", "Refund to" or "Approved by"; takes the first choice when {@code wanted} is not offered. */
    public String choose(String label, String wanted) { return choose(page.locator("main"), label, wanted); }

    public String amount(String value) {
        Locator f = page.locator("#cnr-amt");
        f.click();
        f.press("Control+a");
        f.pressSequentially(value);
        f.press("Tab");
        page.waitForTimeout(800);
        return f.inputValue();
    }

    public void remark(String t) { page.locator("#cnr-rem").fill(t); }

    /** Clicks Save; stops waiting when a message or the payment popup appears. */
    public String save() { return messagesAfter(() -> page.locator("main button:text-is('Save')").last().click(), 15, true); }

    private Locator payment() { return page.locator("[role=dialog]:visible").filter(new Locator.FilterOptions().setHasText("Payment mode")).first(); }

    public boolean paymentOpen() { return payment().count() > 0; }

    public String paymentText() { return paymentOpen() ? payment().innerText().replaceAll("\\s+", " ").trim() : ""; }

    public String paymentMode(String mode) { return choose(payment(), "Payment mode", mode); }

    /** The credit card types offered for the chosen payment mode and bank. */
    public List<String> cardTypes() {
        select(payment(), "Credit card type").click();
        page.waitForTimeout(1500);
        List<String> out = page.locator("li[role=option]").allInnerTexts().stream().map(String::trim).filter(t -> !t.isEmpty()).toList();
        select(payment(), "Credit card type").click();
        page.waitForTimeout(800);
        return out;
    }

    public String addPayment() { return messagesAfter(() -> payment().locator("button:text-is('Add')").click(), 3, false); }

    public String ok() { return messagesAfter(() -> payment().locator("button:text-matches('^\\\\s*OK')").click(), 30, false); }

    /** Runs {@code click} and returns the messages that then appear; "" if none. */
    private String messagesAfter(Runnable click, int seconds, boolean stopAtPopup) {
        page.evaluate("() => { const q = 'div.toast, .p-toast-message, [role=alert]'; document.querySelectorAll(q).forEach(e => e.dataset.seen = '1'); window.__msgs = []; window.__obs?.disconnect(); window.__obs = new MutationObserver(() => document.querySelectorAll(q).forEach(e => { if (e.dataset.seen) return; const t = e.innerText.replace(/\\s+/g,' ').trim(); if (t && !window.__msgs.includes(t)) window.__msgs.push(t); })); window.__obs.observe(document.body, {childList:true, subtree:true, characterData:true}); }");
        click.run();
        String messages = "";
        for (int i = 0; i < seconds * 2 && messages.isEmpty(); i++) {
            page.waitForTimeout(500);
            messages = String.valueOf(page.evaluate("() => window.__msgs.join(' | ')"));
            if (stopAtPopup && paymentOpen()) break;
        }
        page.waitForTimeout(1500);
        return messages;
    }
}
