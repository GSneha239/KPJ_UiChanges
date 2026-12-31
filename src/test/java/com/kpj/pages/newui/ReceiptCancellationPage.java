package com.kpj.pages.newui;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

/** Billing &gt; Cancellation &gt; Receipt on the new UI (/billing/receipt-cancellation). */
public class ReceiptCancellationPage {

    private final Page page;

    public ReceiptCancellationPage(Page page) { this.page = page; }

    public void fromDate(String ddMMyyyy) {
        Locator f = page.locator("#rc-from");
        f.click();
        f.press("Control+a");
        f.pressSequentially(ddMMyyyy);
        f.press("Tab");
        page.keyboard().press("Escape");
        page.waitForTimeout(500);
    }

    public String receiptType(String type) {
        page.locator("p-select:has(#rc-rt)").click();
        page.locator("li[role=option]:has-text('" + type + "')").first().click();
        page.waitForTimeout(800);
        return page.locator("p-select:has(#rc-rt) .p-select-label").innerText().trim();
    }

    public void search() {
        page.locator("main button:text-is('Search')").click();
        page.waitForTimeout(6000);
    }

    /** Shows "receipts" or "cancelled receipts"; returns the tab's title with its count. */
    public String tab(String name) {
        Locator t = page.locator("main button:has-text('List of " + name + "'), main [role=tab]:has-text('List of " + name + "')").first();
        t.click();
        page.waitForTimeout(1500);
        return t.innerText().replaceAll("\\s+", " ").trim();
    }

    public record Receipt(String number, String row) { }

    /** The first listed receipt whose row matches {@code who} (and, if given, has the wanted number); null if none. */
    public Receipt findReceipt(String who, String wanted) {
        Locator boxes = page.locator("input[aria-label^='Select receipt ']");
        for (int i = 0; i < boxes.count(); i++) {
            String number = boxes.nth(i).getAttribute("aria-label").replace("Select receipt ", "").trim();
            String row = String.join(" ", page.locator(".ag-row:has(input[aria-label='Select receipt " + number + "'])").allInnerTexts()).replaceAll("\\s+", " ").trim();
            if (wanted.isEmpty() ? row.matches(who) : number.equals(wanted)) return new Receipt(number, row);
        }
        return null;
    }

    public void tick(String number) {
        page.locator("input[aria-label='Select receipt " + number + "']").check();
        page.locator("select[aria-label^='Cancellation reason']").first().waitFor(new Locator.WaitForOptions().setTimeout(20000));
    }

    /** Gives every pay mode of the ticked receipt the first reason and the remark; returns "MODE: reason" for each. */
    public String reasonAndRemark(String remark) {
        Locator reasons = page.locator("select[aria-label^='Cancellation reason']");
        StringBuilder done = new StringBuilder();
        for (int i = 0; i < reasons.count(); i++) {
            String mode = reasons.nth(i).getAttribute("aria-label").replace("Cancellation reason", "").trim();
            reasons.nth(i).selectOption(new com.microsoft.playwright.options.SelectOption().setIndex(1));
            page.waitForTimeout(700);
            Locator box = page.locator("[aria-label='Cancellation remark " + mode + "']").first();
            box.fill(remark);
            box.press("Tab");
            done.append(mode).append(": ").append(String.valueOf(reasons.nth(i).evaluate("e => e.options[e.selectedIndex].text")).trim()).append("; ");
        }
        return done.toString();
    }

    /** Clicks Save (answering Yes if asked) and returns every message the screen showed. */
    public String save() {
        page.evaluate("() => { window.__msgs = []; new MutationObserver(() => document.querySelectorAll('.p-toast-message, [class*=toast]:not(p-toast):not(.p-toast), [role=alert]').forEach(e => { const t = e.innerText.replace(/\\s+/g,' ').trim(); if (t && !window.__msgs.includes(t)) window.__msgs.push(t); })).observe(document.body, {childList:true, subtree:true, characterData:true}); }");
        page.locator("main button:text-is('Save')").click();
        String messages = "";
        for (int i = 0; i < 60 && messages.isEmpty(); i++) {
            page.waitForTimeout(500);
            Locator yes = page.locator("[role=alertdialog] button:text-is('Yes'), [role=dialog] button:text-is('Yes')");
            if (yes.count() > 0 && yes.first().isVisible()) yes.first().click();
            messages = String.valueOf(page.evaluate("() => window.__msgs.join(' | ')"));
        }
        return messages;
    }
}
