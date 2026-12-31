package com.kpj.pages.newui;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

import java.util.ArrayList;
import java.util.List;

/**
 * Billing &gt; Credit Note on the new UI (/billing/credit-note). Three grids: bills (0), credit notes (1), the picked bill's services (2).
 * Verify / reject and Approve / decline are never touched.
 */
public class CreditNoteUiPage {

    public record Bill(int row, String number, String mrn, String patient, String company) { }

    /** A service with the amount that can still be credited and the amount already credited. */
    public record Service(String name, double available, double consumed) { }

    private final Page page;

    public CreditNoteUiPage(Page page) {
        this.page = page;
        page.setViewportSize(4200, 1800);        // the grids only draw the columns in view
        page.waitForTimeout(1000);
    }

    public String fromDate(String ddMMyyyy) {
        Locator f = page.locator("#cn-from");
        f.click();
        f.press("Control+a");
        f.pressSequentially(ddMMyyyy);
        f.press("Tab");
        page.keyboard().press("Escape");
        page.waitForTimeout(500);
        return f.inputValue();
    }

    public void search() {
        page.waitForResponse(r -> r.url().contains("credit-note/bills"), new Page.WaitForResponseOptions().setTimeout(60000),
                () -> page.locator("main button:text-is('Search')").first().click());
        page.waitForTimeout(3000);
    }

    private Locator grid(int i) { return page.locator("main .ag-root-wrapper").nth(i); }

    private String cell(int grid, int row, String col) {
        Locator c = grid(grid).locator(".ag-row[row-index='" + row + "'] .ag-cell[col-id='" + col + "']");
        return c.count() == 0 ? "" : c.first().innerText().trim();
    }

    /** The bills drawn on the first page of the list. */
    public List<Bill> bills() {
        List<Bill> out = new ArrayList<>();
        for (int i = 0; !cell(0, i, "tranno").isEmpty(); i++)
            out.add(new Bill(i, cell(0, i, "tranno"), cell(0, i, "mrno"), cell(0, i, "patientfullinfo"), cell(0, i, "company")));
        return out;
    }

    /** Clicks a bill row and waits for its services. */
    public void open(Bill bill) {
        page.waitForResponse(r -> r.url().contains("credit-note/charges"), new Page.WaitForResponseOptions().setTimeout(60000),
                () -> grid(0).locator(".ag-row[row-index='" + bill.row() + "'] .ag-cell[col-id='date']").first().click());
        page.waitForTimeout(2500);
    }

    public List<Service> services() {
        List<Service> out = new ArrayList<>();
        for (int i = 0; !cell(2, i, "servicename").isEmpty(); i++)
            out.add(new Service(cell(2, i, "servicename"), number(cell(2, i, "amtavlforcn")), number(cell(2, i, "refunded"))));
        return out;
    }

    private static double number(String text) {
        String n = text.replaceAll("[^0-9.]", "");
        return n.isEmpty() ? 0 : Double.parseDouble(n);
    }

    /** The credit note numbers in the list (for the picked bill once a bill is open). */
    public List<String> creditNotes() {
        List<String> out = new ArrayList<>();
        for (int i = 0; !cell(1, i, "tranno").isEmpty(); i++) out.add(cell(1, i, "tranno"));
        return out;
    }

    public String creditNoteRow(String number) {
        Locator r = grid(1).locator(".ag-row").filter(new Locator.FilterOptions().setHasText(number));
        return r.count() == 0 ? "" : r.first().innerText().replaceAll("\\s+", " ").trim();
    }

    private Locator tick(String service) { return grid(2).locator("input[type=checkbox][aria-label='Select " + service + "']").first(); }

    public String tickService(String service) { return messagesAfter(() -> tick(service).click(), 5); }

    public boolean isTicked(String service) { return tick(service).isChecked(); }

    public String amount(String service, String value) {
        Locator f = grid(2).locator("input[aria-label='Credit note amount for " + service + "']").first();
        f.click();
        f.press("Control+a");
        f.pressSequentially(value);
        f.press("Tab");
        page.waitForTimeout(1000);
        return f.inputValue();
    }

    /** Picks {@code wanted} (or the first choice when it is not offered) in "Credit note to" / "reason" / "code paymode". */
    public String choose(String label, String wanted) {
        Locator select = page.locator("main label:text-matches('^" + label + "', 'i')").locator("xpath=..").locator("p-select").first();
        select.click();
        page.waitForTimeout(1000);
        Locator all = page.locator("li[role=option]").filter(new Locator.FilterOptions().setHasNotText("Select"));
        Locator o = all.filter(new Locator.FilterOptions().setHasText(wanted));
        (o.count() > 0 ? o : all).first().click();
        page.waitForTimeout(1000);
        return select.locator(".p-select-label").innerText().trim();
    }

    public String save() { return messagesAfter(() -> page.locator("main button:text-is('Save')").last().click(), 30); }

    /** Runs {@code click} and returns the messages that then appear; "" if none. */
    private String messagesAfter(Runnable click, int seconds) {
        page.evaluate("() => { const q = 'div.toast, .p-toast-message, [role=alert]'; document.querySelectorAll(q).forEach(e => e.dataset.seen = '1'); window.__msgs = []; window.__obs?.disconnect(); window.__obs = new MutationObserver(() => document.querySelectorAll(q).forEach(e => { if (e.dataset.seen) return; const t = e.innerText.replace(/\\s+/g,' ').trim(); if (t && !window.__msgs.includes(t)) window.__msgs.push(t); })); window.__obs.observe(document.body, {childList:true, subtree:true, characterData:true}); }");
        click.run();
        String messages = "";
        for (int i = 0; i < seconds * 2 && messages.isEmpty(); i++) {
            page.waitForTimeout(500);
            messages = String.valueOf(page.evaluate("() => window.__msgs.join(' | ')"));
        }
        page.waitForTimeout(1500);
        return messages;
    }
}
