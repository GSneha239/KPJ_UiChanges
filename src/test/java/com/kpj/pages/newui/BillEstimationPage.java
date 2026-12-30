package com.kpj.pages.newui;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

import java.util.List;

/** Billing &gt; Bill Estimation on the new UI: the list (/billing/bill-estimation) and its form (/billing/bill-estimation/new). */
public class BillEstimationPage {

    private final Page page;

    public BillEstimationPage(Page page) {
        this.page = page;
        page.setViewportSize(2400, 1500);        // the grids only draw the columns and rows in view
        page.waitForTimeout(1000);
    }

    private Locator button(String text) { return page.locator("main button:has-text('" + text + "')").first(); }

    public void add() {
        button("Add").click();
        page.locator("#be-fn").waitFor();
        page.waitForTimeout(2000);
    }

    // ---------------------------------------------------------------- patient

    private Locator popup() { return page.locator("[role=dialog]:has-text('Patient Search')").last(); }

    /** Search Patient popup: ticks Reg Date, types the range, Search. Returns the MRNs found on the page shown. */
    public List<String> searchPatients(String from, String to) {
        page.locator("main button[aria-label='Search Patient']").click();
        popup().waitFor();
        page.waitForTimeout(1500);
        Locator range = popup().locator("input[aria-label='Reg Date from and to']");
        if (!range.isEnabled()) popup().locator("label:has-text('Reg Date')").first().click();
        range.click();
        page.waitForTimeout(800);
        day(range, from);
        day(range, to);
        page.waitForTimeout(500);
        return runSearch();
    }

    /** Clicks one day (dd/MM/yyyy) in the open calendar, going month by month as a person does (typed ranges are ignored). */
    private void day(Locator input, String ddMMyyyy) {
        java.time.LocalDate d = java.time.LocalDate.parse(ddMMyyyy, java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        Locator panel = page.locator(".p-datepicker-panel:visible").last();
        if (page.locator(".p-datepicker-panel:visible").count() == 0) { input.click(); page.waitForTimeout(800); }
        java.time.format.DateTimeFormatter f = java.time.format.DateTimeFormatter.ofPattern("MMMM yyyy", java.util.Locale.ENGLISH);
        java.time.YearMonth want = java.time.YearMonth.from(d);
        for (int i = 0; i < 60; i++) {
            java.time.YearMonth now = java.time.YearMonth.parse(panel.locator(".p-datepicker-title").first().innerText().replaceAll("\\s+", " ").trim(), f);
            if (now.equals(want)) break;
            panel.locator(now.isAfter(want) ? "button[aria-label='Previous Month']" : "button[aria-label='Next Month']").first().click();
            page.waitForTimeout(250);
        }
        panel.locator("td:not(.p-datepicker-other-month) .p-datepicker-day").getByText(String.valueOf(d.getDayOfMonth()), new Locator.GetByTextOptions().setExact(true)).first().click();
        page.waitForTimeout(500);
    }

    /** Search Patient popup by MRN only. Returns the MRNs found. */
    public List<String> searchMrn(String mrn) {
        page.locator("main button[aria-label='Search Patient']").click();
        popup().waitFor();
        page.waitForTimeout(1500);
        return narrow(mrn);
    }

    /** Next page of the popup's results; the MRNs on it, empty when there is no further page. */
    public List<String> nextPatients() {
        Locator next = popup().locator("button[aria-label='Next Page'], button.p-paginator-next").first();
        if (next.count() == 0 || !next.isEnabled()) return List.of();
        next.click();
        page.waitForTimeout(2500);
        return popup().locator("button[aria-label^='Select ']").all().stream().map(b -> b.getAttribute("aria-label").substring(7).trim()).toList();
    }

    public void closePopup() {
        if (popup().count() > 0 && popup().isVisible()) popup().locator("button[aria-label='Close']").first().click();
        page.waitForTimeout(1000);
    }

    /** Narrows the open popup to one MRN. */
    public List<String> narrow(String mrn) {
        popup().locator("#ps-mrn").fill(mrn);
        return runSearch();
    }

    private List<String> runSearch() {
        popup().locator("button:text-is('Search')").last().click();
        try { popup().locator("button[aria-label^='Select ']").first().waitFor(new Locator.WaitForOptions().setTimeout(30000)); } catch (Exception none) { /* nothing found */ }
        page.waitForTimeout(1500);
        return popup().locator("button[aria-label^='Select ']").all().stream().map(b -> b.getAttribute("aria-label").substring(7).trim()).toList();
    }

    public String regDate() { return popup().locator("input[aria-label='Reg Date from and to']").inputValue(); }

    public String rowText(String mrn) { return popup().locator("tr:has(button[aria-label='Select " + mrn + "'])").first().innerText().replaceAll("\\s+", " ").trim(); }

    public void pick(String mrn) {
        popup().locator("button[aria-label='Select " + mrn + "']").first().click();
        page.waitForTimeout(4000);
    }

    public String mrn() { return page.locator("#be-mrn").inputValue(); }

    public String firstName() { return page.locator("#be-fn").inputValue(); }

    // ---------------------------------------------------------------- services

    /** Types in Service Name and picks the first suggestion; returns it. */
    public String chooseService(String text) {
        Locator f = page.locator("#be-sname");
        f.click();
        f.pressSequentially(text, new Locator.PressSequentiallyOptions().setDelay(120));
        Locator o = page.locator("li[role=option]").first();
        o.waitFor(new Locator.WaitForOptions().setTimeout(20000));
        page.waitForTimeout(1000);
        String chosen = o.innerText().replaceAll("\\s+", " ").trim();
        o.click();
        page.waitForTimeout(1500);
        return chosen;
    }

    public void addService() {
        page.locator("main button:text-is('Add')").last().click();
        page.waitForTimeout(2500);
    }

    /** Picks a bill template ({@code wanted}, or the first one if it is not offered); returns it. */
    public String chooseTemplate(String wanted) {
        page.locator("main div:has(> label:text-is('Bill Template')) p-select, main p-select").last().click();
        page.waitForTimeout(1500);
        Locator all = page.locator("li[role=option]").filter(new Locator.FilterOptions().setHasNotText("Select"));
        Locator o = all.filter(new Locator.FilterOptions().setHasText(wanted));
        o = o.count() > 0 ? o.first() : all.first();
        String chosen = o.innerText().trim();
        o.click();
        page.waitForTimeout(1000);
        return chosen;
    }

    public String addTemplate() { return messagesAfter(() -> button("Add Bill Template").click(), 5); }

    private Locator cells(String col) { return page.locator("main .ag-row .ag-cell[col-id='" + col + "']"); }

    /** "code name x qty = total" of every service line. */
    public List<String> services() {
        List<String> code = cells("1").allInnerTexts(), name = cells("2").allInnerTexts(), total = cells("5").allInnerTexts();
        List<String> out = new java.util.ArrayList<>();
        for (int i = 0; i < code.size(); i++) out.add(code.get(i).trim() + " " + name.get(i).trim() + " = " + (i < total.size() ? total.get(i).trim() : "?"));
        return out;
    }

    public double sum() { return cells("5").allInnerTexts().stream().mapToDouble(BillEstimationPage::number).sum(); }

    /** The figure beside "Total Bill Amount"; -1 if none is shown. */
    public double total() {
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("Total Bill Amount\\s*(?:RM)?\\s*([\\d,]+\\.?\\d*)").matcher(page.locator("main").innerText());
        double out = -1;
        while (m.find()) out = number(m.group(1));
        return out;
    }

    public static double number(String text) {
        String n = text.replaceAll("[^0-9.]", "");
        return n.isEmpty() ? 0 : Double.parseDouble(n);
    }

    public String submit() { return messagesAfter(() -> button("Submit").click(), 30); }

    // ---------------------------------------------------------------- list

    /** Goes back to the list if needed and searches with the dates it shows (today). */
    public void backToList() {
        if (page.url().endsWith("/new")) button("Back").click();
        page.locator("main button:text-is('Search')").first().waitFor();
        page.waitForTimeout(1500);
    }

    public void search() {
        page.locator("main button:text-is('Search')").first().click();
        page.waitForTimeout(6000);
    }

    /** The list rows of one MRN. */
    public List<String> listed(String mrn) {
        return page.locator("main .ag-row").filter(new Locator.FilterOptions().setHasText(mrn)).allInnerTexts()
                .stream().map(t -> t.replaceAll("\\s+", " ").trim()).toList();
    }

    /** Runs {@code click} and returns the messages that then appear; "" if none. */
    String messagesAfter(Runnable click, int seconds) {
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
