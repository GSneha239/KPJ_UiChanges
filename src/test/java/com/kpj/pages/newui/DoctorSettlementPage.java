package com.kpj.pages.newui;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

/** Billing &gt; Doctor Share &gt; Settlement on the new UI (/billing/doctor-settlement). */
public class DoctorSettlementPage {

    private final Page page;

    public DoctorSettlementPage(Page page) { this.page = page; }

    public String value(String id) { return page.locator("#" + id).inputValue(); }

    public String date(String id, String ddMMyyyy) {
        Locator f = page.locator("#" + id);
        f.click();
        f.press("Control+a");
        f.pressSequentially(ddMMyyyy);
        f.press("Tab");
        page.keyboard().press("Escape");
        page.waitForTimeout(500);
        return f.inputValue();
    }

    /** What a drop-down shows. */
    public String shown(String id) { return page.locator("p-select:has(#" + id + ") .p-select-label").innerText().trim(); }

    /** The choices of a drop-down (without "Select"). */
    public java.util.List<String> options(String id) {
        page.locator("p-select:has(#" + id + ")").click();
        page.waitForTimeout(1500);
        java.util.List<String> out = page.locator("li[role=option]").allInnerTexts().stream().map(String::trim)
                .filter(o -> !o.isEmpty() && !o.contains("Select") && !o.startsWith("No results")).toList();
        page.keyboard().press("Escape");
        page.waitForTimeout(500);
        return out;
    }

    public String choose(String id, String text) {
        page.locator("p-select:has(#" + id + ")").click();
        page.waitForTimeout(1200);
        Locator o = page.locator("li[role=option]").filter(new Locator.FilterOptions().setHasText(text));
        if (o.count() > 0) o.first().click(); else page.keyboard().press("Escape");
        page.waitForTimeout(1000);
        return shown(id);
    }

    /** Clicks a button and returns the messages that then appear; "" if none. */
    public String click(String button) {
        page.evaluate("() => { document.querySelectorAll('div.toast, .p-toast-message, [role=alert]').forEach(e => e.dataset.seen = '1'); window.__msgs = []; window.__obs?.disconnect(); window.__obs = new MutationObserver(() => document.querySelectorAll('div.toast:not([data-seen]), .p-toast-message:not([data-seen]), [role=alert]:not([data-seen])').forEach(e => { const t = e.innerText.replace(/\\s+/g,' ').trim(); if (t && !window.__msgs.includes(t)) window.__msgs.push(t); })); window.__obs.observe(document.body, {childList:true, subtree:true, characterData:true}); }");
        page.locator("main button:text-is('" + button + "')").first().click();
        String messages = "";
        for (int i = 0; i < 16 && messages.isEmpty(); i++) {
            page.waitForTimeout(500);
            messages = String.valueOf(page.evaluate("() => window.__msgs.join(' | ')"));
        }
        page.waitForTimeout(1500);
        return messages;
    }

    /** The figure beside "Unsettled bills" or "Settled bills". */
    public int count(String heading) {
        java.util.regex.Matcher m = java.util.regex.Pattern.compile(heading + "\\s+(\\d+)").matcher(page.locator("main").innerText());
        return m.find() ? Integer.parseInt(m.group(1)) : -1;
    }

    /** "Total amount ... TDS amount ... Net amount ...". */
    public String totals() {
        String t = page.locator("main").innerText().replaceAll("\\s+", " ");
        int a = t.indexOf("Total amount"), b = t.indexOf("Settled bills", a);
        return a >= 0 && b > a ? t.substring(a, b).trim() : "";
    }

    public boolean tickFirstUnsettled() {
        Locator box = page.locator("main .ag-row input[type=checkbox]").first();
        if (box.count() == 0) return false;
        box.check();
        page.waitForTimeout(1500);
        return true;
    }

    public void tds(String percent) {
        Locator f = page.locator("#st-tds");
        f.fill(percent);
        f.press("Tab");
        page.waitForTimeout(1500);
    }
}
