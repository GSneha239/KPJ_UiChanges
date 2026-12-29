package com.kpj.pages.newui;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

/** Billing &gt; Doctor Share &gt; Doctor Share on the new UI (/billing/doctor-share). */
public class DoctorSharePage {

    private final Page page;

    public DoctorSharePage(Page page) { this.page = page; }

    public String fromDate(String ddMMyyyy) {
        Locator f = page.locator("#ds-from");
        f.click();
        f.press("Control+a");
        f.pressSequentially(ddMMyyyy);
        f.press("Tab");
        page.keyboard().press("Escape");
        page.waitForTimeout(500);
        return f.inputValue();
    }

    /** Bill type "Processed", "UnProcessed" or "ALL" (the second ALL button on the screen). */
    public void billType(String type) {
        Locator b = page.locator("main button:text-is('" + type + "')");
        (type.equals("ALL") ? b.nth(1) : b.first()).click();
        page.waitForTimeout(500);
    }

    public void search() {
        page.locator("main button:text-is('Search')").click();
        page.waitForTimeout(4000);
        for (int i = 0; i < 30 && page.locator(".ag-row").count() == 0; i++) page.waitForTimeout(1000);
    }

    /** "N rows · M ticked". */
    public String counts() {
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("\\d+ rows? · \\d+ ticked").matcher(page.locator("main").innerText());
        return m.find() ? m.group() : "";
    }

    /** The text of the whole row (all pinned and scrolling parts) with this row index. */
    public String row(String index) {
        return String.join(" ", page.locator(".ag-row[row-index='" + index + "']").allInnerTexts()).replaceAll("\\s+", " ").trim();
    }

    public record Charge(String bill, String rowIndex, String text) { }

    /** The first charge of {@code bill}; failing that, the first charge of a row matching {@code who}; null if none. */
    public Charge find(String bill, String who) {
        Locator boxes = page.locator("input[aria-label^='Select OP'], input[aria-label^='Select IP']");
        Charge other = null;
        for (int i = 0; i < boxes.count(); i++) {
            String number = boxes.nth(i).getAttribute("aria-label").substring("Select ".length()).trim();
            String index = String.valueOf(boxes.nth(i).evaluate("e => e.closest('.ag-row').getAttribute('row-index')"));
            if (number.equals(bill)) return new Charge(number, index, row(index));
            if (other == null && row(index).matches(who)) other = new Charge(number, index, row(index));
        }
        return other;
    }

    /** The text of every listed row of this bill (a bill has one row per service). The grid only draws the rows in view, so it is scrolled. */
    public java.util.List<String> billRows(String bill) {
        java.util.Set<String> out = new java.util.LinkedHashSet<>();
        Locator boxes = page.locator("input[aria-label='Select " + bill + "']");
        int lowest = -1;
        for (int step = 0; step < 40; step++) {
            for (int i = 0; i < boxes.count(); i++)
                out.add(row(String.valueOf(boxes.nth(i).evaluate("e => e.closest('.ag-row').getAttribute('row-index')"))));
            // bring the lowest drawn row into view, which makes the grid draw the ones after it
            int now = ((Number) page.evaluate("() => { const rows = [...document.querySelectorAll('.ag-row[row-index]')]; if (!rows.length) return -1; const r = rows.reduce((a, b) => +b.getAttribute('row-index') > +a.getAttribute('row-index') ? b : a); r.scrollIntoView({block: 'start'}); return +r.getAttribute('row-index'); }")).intValue();
            if (now == lowest && step > 1) break;
            lowest = now;
            page.waitForTimeout(400);
        }
        return new java.util.ArrayList<>(out);
    }

    public void tick(Charge c) {
        page.locator(".ag-row[row-index='" + c.rowIndex() + "'] input[aria-label='Select " + c.bill() + "']").check();
        page.waitForTimeout(1000);
    }

    public void doctorSharePercent(String percent) {
        Locator f = page.locator("#ds-pct");
        f.click();
        f.press("Control+a");
        f.pressSequentially(percent);
        f.press("Tab");
        page.locator("main button:text-is('Process')").click();
        page.waitForTimeout(2500);
    }

    /** Picks {@code wanted} in a Calculation drop-down (the first real option if it is not offered); returns what is shown. */
    public String choose(String id, String wanted) {
        Locator box = page.locator("p-select:has(#" + id + ")");
        box.click();
        page.waitForTimeout(1200);
        Locator filter = page.locator("input.p-select-filter:visible");
        if (filter.count() > 0) { filter.fill(wanted); page.waitForTimeout(800); }
        Locator o = page.locator("li[role=option]").filter(new Locator.FilterOptions().setHasText(wanted));
        if (o.count() == 0) {
            if (filter.count() > 0) { filter.fill(""); page.waitForTimeout(800); }
            o = page.locator("li[role=option]").filter(new Locator.FilterOptions().setHasNotText("Select"));
        }
        if (o.count() > 0) o.first().click(); else page.keyboard().press("Escape");
        page.waitForTimeout(1000);
        return box.locator(".p-select-label").innerText().trim();
    }

    /** The Update button beside the Calculation doctor. */
    public void updateDoctor() {
        page.locator("main button:text-is('Update')").first().click();
        page.waitForTimeout(2500);
    }

    /** Clicks Save (answering Yes if asked) and returns every message the screen showed. */
    public String save() {
        page.evaluate("() => { window.__msgs = []; new MutationObserver(() => document.querySelectorAll('.p-toast-message, [class*=toast]:not(p-toast):not(.p-toast), [role=alert]').forEach(e => { const t = e.innerText.replace(/\\s+/g,' ').trim(); if (t && !window.__msgs.includes(t)) window.__msgs.push(t); })).observe(document.body, {childList:true, subtree:true, characterData:true}); }");
        page.locator("main button:text-is('Save')").click();
        String messages = "";
        for (int i = 0; i < 80 && messages.isEmpty(); i++) {
            page.waitForTimeout(500);
            Locator yes = page.locator("[role=alertdialog] button:text-is('Yes'), [role=dialog] button:text-is('Yes')");
            if (yes.count() > 0 && yes.first().isVisible()) yes.first().click();
            messages = String.valueOf(page.evaluate("() => window.__msgs.join(' | ')"));
        }
        return messages;
    }
}
