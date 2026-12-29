package com.kpj.pages.newui;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

/**
 * Billing &gt; Doctor Share &gt; Addition-Deduction on the new UI (/billing/doctor-addition-deduction): a "New entry" form on
 * top, a search and the list below. Both have a Payable type, a Payable name and Addition/Deduction buttons.
 */
public class AdditionDeductionPage {

    private final Page page;

    public AdditionDeductionPage(Page page) {
        this.page = page;
        page.setViewportSize(2400, 1300);        // the list only draws the columns in view
        page.waitForTimeout(1000);
    }

    public String value(String id) { return page.locator("#" + id).inputValue(); }

    public String type(String id, String text) {
        Locator f = page.locator("#" + id);
        f.click();
        f.press("Control+a");
        f.pressSequentially(text);
        f.press("Tab");
        page.keyboard().press("Escape");
        page.waitForTimeout(400);
        return f.inputValue();
    }

    public void amount(String text) {
        page.locator("#ad-amt").fill(text);
        page.locator("#ad-amt").press("Tab");
        page.waitForTimeout(300);
    }

    public String amountAfterTyping(String keys) {
        Locator f = page.locator("#ad-amt");
        f.fill("");
        f.pressSequentially(keys);
        f.press("Tab");
        return f.inputValue();
    }

    public void remark(String text) { page.locator("#ad-rem").fill(text); }

    /** Drop-downs in screen order: 0 entry type, 1 entry name, 2 search type, 3 search name. */
    private Locator select(int i) { return page.locator("main p-select").nth(i); }

    public String shown(int i) { return select(i).locator(".p-select-label").innerText().trim(); }

    public java.util.List<String> options(int i) {
        select(i).click();
        page.waitForTimeout(1500);
        java.util.List<String> out = page.locator("li[role=option]").allInnerTexts().stream().map(String::trim)
                .filter(o -> !o.isEmpty() && !o.contains("Select") && !o.startsWith("No results")).toList();
        page.keyboard().press("Escape");
        page.waitForTimeout(500);
        return out;
    }

    public String choose(int i, String text) {
        select(i).click();
        page.waitForTimeout(1200);
        Locator o = page.locator("li[role=option]").filter(new Locator.FilterOptions().setHasText(text));
        if (o.count() > 0) o.first().click(); else page.keyboard().press("Escape");
        page.waitForTimeout(1200);
        return shown(i);
    }

    /** "Addition" / "Deduction" of the entry form. */
    public void entryType(String which) {
        page.locator("main button:text-is('" + which + "')").first().click();
        page.waitForTimeout(400);
    }

    /** "Addition" / "Deduction" / "ALL" of the list filter (the second set of buttons). */
    public void show(String which) {
        Locator b = page.locator("main button:text-is('" + which + "')");
        (which.equals("ALL") ? b.first() : b.nth(1)).click();
        page.waitForTimeout(400);
    }

    /** Clicks and returns every message that then appears (confirms a "delete this record?" box); "" if none. */
    private String messagesAfter(Runnable click, int seconds) {
        page.evaluate("() => { document.querySelectorAll('div.toast, .p-toast-message, [role=alert]').forEach(e => e.dataset.seen = '1'); window.__msgs = []; window.__obs?.disconnect(); window.__obs = new MutationObserver(() => document.querySelectorAll('div.toast:not([data-seen]), .p-toast-message:not([data-seen]), [role=alert]:not([data-seen])').forEach(e => { const t = e.innerText.replace(/\\s+/g,' ').trim(); if (t && !window.__msgs.includes(t)) window.__msgs.push(t); })); window.__obs.observe(document.body, {childList:true, subtree:true, characterData:true}); }");
        click.run();
        String messages = "";
        for (int i = 0; i < seconds * 2 && messages.isEmpty(); i++) {
            page.waitForTimeout(500);
            Locator yes = page.locator(".p-confirmdialog button:text-is('Delete'), .p-confirmdialog button:text-is('Yes')");
            if (yes.count() > 0 && yes.first().isVisible()) yes.first().click();
            messages = String.valueOf(page.evaluate("() => window.__msgs.join(' | ')"));
        }
        page.waitForTimeout(2000);
        return messages;
    }

    public String click(String button) { return messagesAfter(() -> page.locator("main button:text-is('" + button + "')").first().click(), 10); }

    /** The whole text of the list row carrying {@code remark}; "" if it is not listed. */
    public String row(String remark) {
        Locator r = page.locator("main .ag-row").filter(new Locator.FilterOptions().setHasText(remark));
        if (r.count() == 0) return "";
        String index = r.first().getAttribute("row-index");
        return String.join(" ", page.locator("main .ag-row[row-index='" + index + "']").allInnerTexts()).replaceAll("\\s+", " ").trim();
    }

    public String headers() {
        return String.join(" | ", page.locator("main .ag-header-cell").allInnerTexts().stream().map(String::trim).filter(s -> !s.isEmpty()).toList());
    }

    /** Clicks the Delete button of the row carrying {@code remark}; returns the messages, or null if the row has no button. */
    public String delete(String remark) {
        Locator r = page.locator("main .ag-row").filter(new Locator.FilterOptions().setHasText(remark));
        if (r.count() == 0) return null;
        String index = r.first().getAttribute("row-index");
        Locator b = page.locator("main .ag-row[row-index='" + index + "'] button");
        if (b.count() == 0) return null;
        return messagesAfter(() -> b.last().click(), 10);
    }
}
