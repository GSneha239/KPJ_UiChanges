package com.kpj.pages.newui;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

import java.nio.file.Path;
import java.util.List;

/** Billing &gt; Concession Manager List on the new UI (/billing/concession-manager). Approve is never clicked. */
public class ConcessionManagerPage {

    /** One concession of the list. */
    public record Concession(int row, String mrn, String patient, String bill, String number) { }

    private final Page page;

    public ConcessionManagerPage(Page page) {
        this.page = page;
        page.setViewportSize(3400, 1300);        // the Attachment and Print columns are only drawn when in view
        page.waitForTimeout(1000);
    }

    public String fromDate(String ddMMyyyy) {
        Locator f = page.locator("#cm-from");
        f.click();
        f.press("Control+a");
        f.pressSequentially(ddMMyyyy);
        f.press("Tab");
        page.keyboard().press("Escape");
        page.waitForTimeout(500);
        return f.inputValue();
    }

    public void mrn(String value) { page.locator("main input[placeholder='MRN']").first().fill(value); }

    /** Clicks Search and waits for the server's answer. */
    public void search() {
        page.waitForResponse(r -> r.url().contains("concession-manager/fetch"), new Page.WaitForResponseOptions().setTimeout(60000),
                () -> page.locator("main button:text-is('Search')").first().click());
        page.waitForTimeout(2000);
    }

    private String cell(int row, String col) {
        Locator c = page.locator("main .ag-row[row-index='" + row + "'] .ag-cell[col-id='" + col + "']");
        return c.count() == 0 ? "" : c.first().innerText().trim();
    }

    /** The concessions drawn in the list. */
    public List<Concession> rows() {
        List<Concession> out = new java.util.ArrayList<>();
        for (int i = 0; !cell(i, "tranno1").isEmpty(); i++)
            out.add(new Concession(i, cell(i, "mrno"), cell(i, "patientfullinfo"), cell(i, "tranno"), cell(i, "tranno1")));
        return out;
    }

    // ---------------------------------------------------------------- Attachment

    private Locator popup() { return page.locator("[role=dialog]:has-text('Document list')").last(); }

    public String openAttachment(int row) {
        page.locator("main .ag-row[row-index='" + row + "'] button:has-text('Attachment')").first().click();
        popup().waitFor();
        page.waitForTimeout(2000);
        return attachmentText();
    }

    public String attachmentText() { return popup().innerText().replaceAll("\\s+", " ").trim(); }

    public String addFile(Path file) {
        popup().locator("input[type=file]").setInputFiles(file);
        page.waitForTimeout(1000);
        String m = messagesAfter(() -> popup().locator("button:text-is('Add')").click(), 4);
        return attachmentText() + (m.isEmpty() ? "" : " | " + m);
    }

    public String saveAttachment() { return messagesAfter(() -> popup().locator("button:text-is('Save')").click(), 20); }

    public void closeAttachment() {
        if (popup().count() > 0 && popup().isVisible()) popup().locator("button:has-text('Close')").last().click();
        page.waitForTimeout(1000);
    }

    // ---------------------------------------------------------------- Print

    /** Clicks Print on a row and returns the tab it opens. */
    public Page print(int row) { return opened(page.locator("main .ag-row[row-index='" + row + "'] button:has-text('Print')").first()); }

    public Page printAll() { return opened(page.locator("main button:text-is('Print all')").first()); }

    private Page opened(Locator button) {
        Page tab = page.waitForPopup(new Page.WaitForPopupOptions().setTimeout(30000), button::click);
        try { tab.waitForLoadState(); } catch (Exception slow) { /* judged by what it shows */ }
        for (int i = 0; i < 30; i++) {           // the report can take a while; stop as soon as it shows something
            tab.waitForTimeout(1000);
            try { if (!tab.locator("body").innerText().isBlank()) break; } catch (Exception loading) { /* still loading */ }
        }
        tab.waitForTimeout(2000);
        return tab;
    }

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
