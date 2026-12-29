package com.kpj.pages.newui;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

/** Billing &gt; Doctor Share &gt; Doctor Bill on the new UI (/billing/doctor-bill). */
public class DoctorBillPage {

    private final Page page;

    public DoctorBillPage(Page page) { this.page = page; }

    public String fromDate(String ddMMyyyy) {
        Locator f = page.locator("#db-from");
        f.click();
        f.press("Control+a");
        f.pressSequentially(ddMMyyyy);
        f.press("Tab");
        page.keyboard().press("Escape");
        page.waitForTimeout(500);
        return f.inputValue();
    }

    /** The charge list (the first grid; the second one is Bill details). */
    private Locator charges() { return page.locator(".ag-root-wrapper").first(); }

    public void search() {
        page.locator("main button:text-is('Search')").click();
        page.waitForTimeout(4000);
        for (int i = 0; i < 30 && charges().locator(".ag-row").count() == 0; i++) page.waitForTimeout(1000);
    }

    /** The "N rows" figure beside Charges; -1 if it is not shown. */
    public int count() {
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("Charges\\s+(\\d+) rows?").matcher(page.locator("main").innerText());
        return m.find() ? Integer.parseInt(m.group(1)) : -1;
    }

    public record Charge(String bill, String rowIndex, String text, double share) { }

    private String row(String index) {
        return String.join(" ", charges().locator(".ag-row[row-index='" + index + "']").allInnerTexts()).replaceAll("\\s+", " ").trim();
    }

    /** The listed charges with a doctor share above zero. */
    public java.util.List<Charge> billable() {
        java.util.List<Charge> out = new java.util.ArrayList<>();
        Locator boxes = charges().locator("input[aria-label^='Select OP'], input[aria-label^='Select IP']");
        java.util.regex.Pattern money = java.util.regex.Pattern.compile("[\\d,]+\\.\\d{2} [\\d,]+\\.\\d{2} ([\\d,]+\\.\\d{2})");
        for (int i = 0; i < boxes.count(); i++) {
            String bill = boxes.nth(i).getAttribute("aria-label").substring("Select ".length()).trim();
            String index = String.valueOf(boxes.nth(i).evaluate("e => e.closest('.ag-row').getAttribute('row-index')"));
            java.util.regex.Matcher m = money.matcher(row(index));
            if (m.find() && Double.parseDouble(m.group(1).replace(",", "")) > 0)
                out.add(new Charge(bill, index, row(index), Double.parseDouble(m.group(1).replace(",", ""))));
        }
        return out;
    }

    public void tick(Charge c) {
        charges().locator(".ag-row[row-index='" + c.rowIndex() + "'] input[aria-label='Select " + c.bill() + "']").check();
        page.waitForTimeout(2000);
    }

    /** "Total service rate 10.00 ... Payable share 5.00 Bill details ..." up to the Remark box. */
    public String billDetails() {
        String t = page.locator("main").innerText().replaceAll("\\s+", " ");
        int a = t.indexOf("Total service rate"), b = t.indexOf("Remark Cash counter");
        return a >= 0 && b > a ? t.substring(a, b).trim() : "";
    }

    public void remark(String text) { page.locator("#db-rem").fill(text); }

    /** Picks {@code wanted} as cash counter if none is shown yet (the first one if it is not offered); returns what is shown. */
    public String cashCounter(String wanted) {
        Locator box = page.locator("p-select:has(#db-cc)");
        if (box.locator(".p-select-label").innerText().trim().equals("Select")) {
            box.click();
            page.waitForTimeout(1200);
            Locator o = page.locator("li[role=option]").filter(new Locator.FilterOptions().setHasText(wanted));
            if (o.count() == 0) o = page.locator("li[role=option]").filter(new Locator.FilterOptions().setHasNotText("Select"));
            if (o.count() > 0) o.first().click(); else page.keyboard().press("Escape");
            page.waitForTimeout(800);
        }
        return box.locator(".p-select-label").innerText().trim();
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
