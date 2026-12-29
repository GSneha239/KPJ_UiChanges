package com.kpj.pages.newui;

import com.microsoft.playwright.Download;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.SelectOption;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Billing &gt; Tracking List For Credit Admin on the new UI (/billing/credit-admin-tracking). The columns after
 * "Cash counter" (assignee, Remark, letters, Helpdesk) are only drawn in a very wide window.
 */
public class TrackingListPage {

    private final Page page;

    public TrackingListPage(Page page) {
        this.page = page;
        page.setViewportSize(3400, 1300);
        page.waitForTimeout(1000);
    }

    public String fromDate(String ddMMyyyy) {
        Locator f = page.locator("#cat-from");
        f.click();
        f.press("Control+a");
        f.pressSequentially(ddMMyyyy);
        f.press("Tab");
        page.keyboard().press("Escape");
        page.waitForTimeout(500);
        return f.inputValue();
    }

    private Locator button(String text) { return page.locator("main button:text-is('" + text + "')").first(); }

    public void search() {
        button("Search").click();
        page.waitForTimeout(5000);
    }

    /** true = "Tracking list", false = "Tracking for credit admin". */
    public void tab(boolean list) {
        page.locator(list ? "#cat-tab-list" : "#cat-tab-cc").click();
        page.waitForTimeout(1500);
    }

    public String tabTitles() {
        return page.locator("#cat-tab-cc").innerText().replaceAll("\\s+", " ") + " | " + page.locator("#cat-tab-list").innerText().replaceAll("\\s+", " ");
    }

    private Locator box(boolean list, String bill) {
        return page.locator("input[aria-label='" + (list ? "Select tracked bill " : "Select bill ") + bill + "']");
    }

    /** How many rows of the shown tab carry this bill. */
    public int listed(boolean list, String bill) { return box(list, bill).count(); }

    /** Presses Search and returns what was sent to the server. */
    public String searchSent() {
        String sent = page.waitForResponse(r -> r.url().contains("credit-admin-tracking/search"), () -> button("Search").click()).request().postData();
        page.waitForTimeout(3000);
        return sent;
    }

    /** The bill numbers on the shown tab. */
    public java.util.List<String> numbers(boolean list) {
        Locator boxes = page.locator("input[aria-label^='" + (list ? "Select tracked bill " : "Select bill ") + "']");
        java.util.List<String> out = new java.util.ArrayList<>();
        for (int i = 0; i < boxes.count(); i++) out.add(boxes.nth(i).getAttribute("aria-label").replaceFirst("^Select (tracked )?bill ", "").trim());
        return out;
    }

    /** The text of the open popup. */
    public String popupText() { return popup().innerText().replaceAll("\\s+", " "); }

    private Locator row(boolean list, String bill) {
        String index = String.valueOf(box(list, bill).first().evaluate("e => e.closest('.ag-row').getAttribute('row-index')"));
        return page.locator("main .ag-row[row-index='" + index + "']:visible");
    }

    public record Bill(String number, String mrn, String name) { }

    /** The first bill of the shown tab whose patient name matches {@code who}, else the first bill; null if the tab is empty. */
    public Bill pick(boolean list, String who) {
        Locator boxes = page.locator("input[aria-label^='" + (list ? "Select tracked bill " : "Select bill ") + "']");
        Bill first = null;
        for (int i = 0; i < boxes.count(); i++) {
            String number = boxes.nth(i).getAttribute("aria-label").replaceFirst("^Select (tracked )?bill ", "").trim();
            Locator r = row(list, number);
            Bill b = new Bill(number, r.locator("[col-id='mrno']").first().innerText().trim(), r.locator("[col-id='PatientFullInfo']").first().innerText().trim());
            if (b.name().matches(who)) return b;
            if (first == null) first = b;
        }
        return first;
    }

    public void tick(boolean list, String bill) {
        if (!box(list, bill).first().isChecked()) box(list, bill).first().check();
        page.waitForTimeout(800);
    }

    /** Sets "Follow-up assigned to" of this bill and returns what it then shows. */
    public String assign(boolean list, String bill, String name) {
        row(list, bill).locator("select").first().selectOption(new SelectOption().setLabel(name));
        page.waitForTimeout(800);
        return assignee(list, bill);
    }

    public String assignee(boolean list, String bill) {
        return String.valueOf(row(list, bill).locator("select").first().evaluate("e => e.options[e.selectedIndex]?.text || ''")).trim();
    }

    /** Clicks and returns every message that then appears (answers Yes to a confirmation); "" if none in {@code seconds}. */
    private String messagesAfter(Runnable click, int seconds) {
        page.evaluate("() => { document.querySelectorAll('div.toast, .p-toast-message, [role=alert]').forEach(e => e.dataset.seen = '1'); window.__msgs = []; window.__obs?.disconnect(); window.__obs = new MutationObserver(() => document.querySelectorAll('div.toast:not([data-seen]), .p-toast-message:not([data-seen]), [role=alert]:not([data-seen])').forEach(e => { const t = e.innerText.replace(/\\s+/g,' ').trim(); if (t && !window.__msgs.includes(t)) window.__msgs.push(t); })); window.__obs.observe(document.body, {childList:true, subtree:true, characterData:true}); }");
        click.run();
        String messages = "";
        for (int i = 0; i < seconds * 2 && messages.isEmpty(); i++) {
            page.waitForTimeout(500);
            Locator yes = page.locator("[role=alertdialog] button:text-is('Yes')");
            if (yes.count() > 0 && yes.first().isVisible()) yes.first().click();
            messages = String.valueOf(page.evaluate("() => window.__msgs.join(' | ')"));
        }
        page.waitForTimeout(2000);
        return messages;
    }

    public String save() { return messagesAfter(() -> button("Save").click(), 20); }

    public String update() { return messagesAfter(() -> button("Update").click(), 20); }

    // ---------------------------------------------------------------- Remark / Reminder / Demand letter

    private Locator popup() { return page.locator("[role=dialog]:visible:not(.p-datepicker-panel)").last(); }

    /** Clicks the row button ("Remark", "Reminder", "Demand"); true when its popup is open. */
    public boolean open(String bill, String which) {
        row(true, bill).locator("button").filter(new Locator.FilterOptions().setHasText(which)).first().click();
        page.waitForTimeout(3000);
        return page.locator("[role=dialog]:visible:not(.p-datepicker-panel)").count() > 0;
    }

    public String saveRemark(String text) {
        popup().locator("#cat-remark").fill(text);
        return messagesAfter(this::clickPopupSave, 12);
    }

    public String viewRemarks() {
        popup().locator("button:has-text('View remark')").first().click();
        page.waitForTimeout(1500);
        return popup().innerText().replaceAll("\\s+", " ");
    }

    /** A popup's Save is busy while the popup is still loading; wait for it. */
    private void clickPopupSave() {
        Locator save = popup().locator("button:has-text('Save'), button[aria-busy]").first();
        for (int i = 0; i < 120 && !save.isEnabled(); i++) page.waitForTimeout(500);
        save.click();
    }

    private Locator editor() { return popup().locator("[contenteditable='true']").first(); }

    public String saveLetter(String text) {
        editor().click();
        page.keyboard().press("Control+a");
        editor().pressSequentially(text);
        page.waitForTimeout(500);
        return messagesAfter(this::clickPopupSave, 12);
    }

    public String letterText() { return editor().innerText().replaceAll("\\s+", " ").trim(); }

    public void close() {
        Locator c = popup().locator("button:text-is('Close')");
        if (c.count() > 0) c.first().click(); else page.keyboard().press("Escape");
        page.waitForTimeout(1500);
    }

    // ---------------------------------------------------------------- filters and MRN

    /** The "Assign to" (0) or "Assign by" (1) filter; "" clears it. Returns what it shows. */
    public String filter(int which, String name) {
        Locator box = page.locator("main p-select").nth(which);
        if (name.isEmpty()) {       // there is no "Select" choice in the list: the filter is cleared with its X
            Locator x = box.locator(".p-select-clear-icon, [data-pc-section=clearicon]");
            if (x.count() > 0) x.first().click();
            page.waitForTimeout(800);
            return box.locator(".p-select-label").innerText().trim();
        }
        box.click();
        page.waitForTimeout(1500);
        Locator search = page.locator("input.p-select-filter:visible");
        if (search.count() > 0) {  /* the box keeps the last search text, so set it every time */ search.fill(name); page.waitForTimeout(800); }
        Locator o = page.locator("li[role=option]").filter(new Locator.FilterOptions().setHasText(name));
        if (o.count() > 0) o.first().click(); else page.keyboard().press("Escape");
        page.waitForTimeout(800);
        return box.locator(".p-select-label").innerText().trim();
    }

    public void mrn(String value) {
        page.locator("#cat-mrn").fill(value);
        page.waitForTimeout(400);
    }

    public String findPatient() {
        return messagesAfter(() -> page.locator("main button[aria-label='Find patient']").click(), 10);
    }

    /** The magnifier's Patient Search popup: searches the MRN, picks that patient; returns what the MRN box then shows. */
    public String searchPatient(String mrn) {
        page.locator("main button[aria-label='Search patient']").click();
        page.locator("#ps-mrn").fill(mrn);
        page.locator("[role=dialog] button:text-is('Search')").last().click();
        page.locator("button[aria-label='Select " + mrn + "']").first().click(new Locator.ClickOptions().setTimeout(30000));
        page.waitForTimeout(2500);
        return page.locator("#cat-mrn").inputValue();
    }

    /** The MRNs shown in the rows of the current tab. */
    public java.util.List<String> mrns() { return page.locator("main .ag-row [col-id='mrno']:visible").allInnerTexts().stream().map(String::trim).toList(); }

    // ---------------------------------------------------------------- export, helpdesk

    /** Clicks Export to Excel and saves the download into {@code dir}. */
    public Path export(Path dir) throws Exception {
        Files.createDirectories(dir);
        Download d = page.waitForDownload(new Page.WaitForDownloadOptions().setTimeout(90000), () -> button("Export to Excel").click());
        Path target = dir.resolve(System.currentTimeMillis() + "_" + d.suggestedFilename().replaceAll("[^A-Za-z0-9._-]", "_"));
        d.saveAs(target);
        return target;
    }

    /** Clicks the row's Helpdesk button; returns the new tab, or this page if it navigated here. */
    public Page helpdesk(String bill) {
        int tabs = page.context().pages().size();
        row(true, bill).locator("[col-id='5'] button, [col-id='5'] a").first().click();
        page.waitForTimeout(7000);
        return page.context().pages().size() > tabs ? page.context().pages().get(page.context().pages().size() - 1) : page;
    }
}
