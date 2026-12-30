package com.kpj.pages.newui;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

import java.util.ArrayList;
import java.util.List;

/**
 * Billing &gt; Refund &gt; Patient Advance (Deposit refund) on the new UI (/billing/advance-refund).
 * Grids: refund list (0), list of deposits (1). Approval and Reject boxes are only read, never ticked.
 */
public class DepositRefundUiPage {

    /** A deposit as the server sent it. {@code balance} already excludes pending refunds (seen 2026-12-30: 100 -> 99 with 1 pending). */
    public record Deposit(String receipt, String mrn, String patient, String payMode, double balance, double pending) {
        public double available() { return balance; }
    }

    private final Page page;
    private List<Deposit> deposits = new ArrayList<>();
    /** Bodies of the save requests seen, and whether to stop them before they reach the server. */
    public final List<String> saves = new ArrayList<>();
    public boolean blockSaves;

    public DepositRefundUiPage(Page page) {
        this.page = page;
        page.setViewportSize(3400, 1600);        // the grids only draw the columns in view
        page.onResponse(r -> {
            if (!r.url().contains("advance-refund/refund-list")) return;
            java.util.Map<String, Integer> out = new java.util.TreeMap<>();
            try {
                for (JsonElement e : JsonParser.parseString(r.text()).getAsJsonArray()) out.put(text(e.getAsJsonObject(), "receiptno"), (int) num(e.getAsJsonObject(), "opd_ipd"));
            } catch (RuntimeException notAList) { out.clear(); }
            refundTypes = out;
        });
        page.onResponse(r -> {
            if (!r.url().contains("advance-refund/advances")) return;
            try {
                List<Deposit> out = new ArrayList<>();
                JsonArray a = JsonParser.parseString(r.text()).getAsJsonArray();
                for (JsonElement e : a) {
                    JsonObject o = e.getAsJsonObject();
                    out.add(new Deposit(text(o, "receiptno"), text(o, "mrno"), text(o, "displaydetails"), text(o, "paymodtype"), num(o, "balanceamount"), num(o, "pendingrefundamount")));
                }
                deposits = out;
            } catch (RuntimeException notAList) { deposits = new ArrayList<>(); }
        });
        page.route("**/advance-refund/save**", r -> {
            saves.add(String.valueOf(r.request().postData()));
            if (blockSaves) r.abort(); else r.resume();
        });
    }

    private static String text(JsonObject o, String k) { return o.has(k) && !o.get(k).isJsonNull() ? o.get(k).getAsString().trim() : ""; }

    private static double num(JsonObject o, String k) { return o.has(k) && !o.get(k).isJsonNull() ? o.get(k).getAsDouble() : 0; }

    private java.util.Map<String, Integer> refundTypes = new java.util.TreeMap<>();

    /** Every refund the last search returned: receipt no. to its patient type (0 OPD, 1 IPD, 2 made under ALL). */
    public java.util.Map<String, Integer> refundTypes() { return refundTypes; }

    public List<Deposit> deposits() { return deposits; }

    public Deposit deposit(String receipt) { return deposits.stream().filter(d -> d.receipt().equals(receipt)).findFirst().orElse(null); }

    private Locator button(String text) { return page.locator("main button:text-is('" + text + "')").first(); }

    public void patientType(String type) { button(type).click(); page.waitForTimeout(800); }

    private Locator select(int i) { return page.locator("main p-select").nth(i); }

    public String shown(int i) { return select(i).locator(".p-select-label").innerText().trim(); }

    /** 0 = Deposit / receipt type, 1 = Refund to, 2 = Cash counter. */
    public void choose(int i, String text) {
        if (shown(i).equals(text)) return;
        select(i).click();
        page.waitForTimeout(900);
        page.locator("li[role=option]").getByText(text, new Locator.GetByTextOptions().setExact(true)).first().click();
        page.waitForTimeout(1500);
    }

    public String find(String mrn) {
        page.locator("#ar-mrn").fill(mrn);
        return messagesAfter(() -> page.locator("main button[aria-label='Find patient']").click(), 5);
    }

    public String search() {
        String m = messagesAfter(() -> button("Search").click(), 4);
        page.waitForTimeout(2500);
        return m;
    }

    public String banner() {
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("Name : (.*?) MRN: (\\S+)").matcher(main());
        return m.find() ? m.group(1) + ", MRN " + m.group(2) : "";
    }

    private String main() { return page.locator("main").innerText().replaceAll("\\s+", " "); }

    /** The number beside "Refund list" / "List of deposits". */
    public int count(String list) {
        java.util.regex.Matcher m = java.util.regex.Pattern.compile(list + " (\\d+)").matcher(main());
        return m.find() ? Integer.parseInt(m.group(1)) : -1;
    }

    private Locator grid(int i) { return page.locator("main .ag-root-wrapper").nth(i); }

    /** One column of the refund list, rows drawn. */
    public List<String> refunds(String col) { return grid(0).locator(".ag-row .ag-cell[col-id='" + col + "']").allInnerTexts().stream().map(String::trim).toList(); }

    private Locator refundRow(String receipt) { return grid(0).locator(".ag-row").filter(new Locator.FilterOptions().setHasText(receipt)).first(); }

    public String refund(String receipt, String col) { return refundRow(receipt).locator(".ag-cell[col-id='" + col + "']").innerText().replaceAll("\\s+", " ").trim(); }

    public boolean canTick(String box, String receipt) { return refundRow(receipt).locator("input[aria-label='" + box + " " + receipt + "']").isEnabled(); }

    public boolean canPrint(String receipt) { return refundRow(receipt).locator("button[aria-label='Print refund']").isEnabled(); }

    public void print(String receipt) { refundRow(receipt).locator("button[aria-label='Print refund']").click(); }

    public void openLevel(String receipt) {
        refundRow(receipt).locator(".ag-cell[col-id='4'] button").click();
        page.waitForTimeout(2500);
    }

    public void tick(String receipt) {
        grid(1).locator("input[aria-label='Select deposit " + receipt + "']").first().check();
        page.waitForTimeout(1200);
    }

    public int ticked() { return grid(1).locator(".ag-row input[type=checkbox]:checked").count(); }

    public String amount() { return page.locator("#ar-amt").inputValue(); }

    public String amount(String value) {
        return messagesAfter(() -> {
            Locator f = page.locator("#ar-amt");
            f.click();
            f.press("Control+a");
            f.pressSequentially(value);
            f.press("Tab");
        }, 3);
    }

    public String remark() { return page.locator("#ar-remark").inputValue(); }

    public void remark(String text) { page.locator("#ar-remark").fill(text); }

    public void cashPay(boolean on) { page.locator("main input[type=checkbox]").last().setChecked(on); page.waitForTimeout(500); }

    public boolean cashPay() { return page.locator("main input[type=checkbox]").last().isChecked(); }

    /** Ticks / unticks "Date range"; From and To then default to today. */
    public void dateRange(boolean on) { page.locator("main input[type=checkbox]").first().setChecked(on); page.waitForTimeout(800); }

    /** "Total deposit 100.00 ... Deposit available 0.00". */
    public String totals() {
        String t = main();
        int a = t.lastIndexOf("Total deposit"), b = t.lastIndexOf("Cash counter");
        return a < 0 || b < a ? "" : t.substring(a, b).trim();
    }

    public String save(int seconds) { return messagesAfter(() -> button("Save").click(), seconds); }

    public void clear() { button("Clear").click(); page.waitForTimeout(1500); }

    public void requisition() { button("Requisition form").click(); }

    /** Runs {@code click} and returns the messages that then appear; "" if none. Stops early when a popup opens. */
    public String messagesAfter(Runnable click, int seconds) {
        page.evaluate("() => { const q = 'div.toast, .p-toast-message, [role=alert]'; document.querySelectorAll(q).forEach(e => e.dataset.seen = '1'); window.__msgs = []; window.__obs?.disconnect(); window.__obs = new MutationObserver(() => document.querySelectorAll(q).forEach(e => { if (e.dataset.seen) return; const t = e.innerText.replace(/\\s+/g,' ').trim(); if (t && !window.__msgs.includes(t)) window.__msgs.push(t); })); window.__obs.observe(document.body, {childList:true, subtree:true, characterData:true}); }");
        click.run();
        String messages = "";
        for (int i = 0; i < seconds * 2 && messages.isEmpty(); i++) {
            page.waitForTimeout(500);
            messages = String.valueOf(page.evaluate("() => window.__msgs.join(' | ')"));
            if (page.locator("[role=dialog]:visible, [role=alertdialog]:visible").count() > 0) break;
        }
        page.waitForTimeout(1000);
        return messages;
    }
}
