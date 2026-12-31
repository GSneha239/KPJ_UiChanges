package com.kpj.pages.newui;

import com.microsoft.playwright.Download;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/** Report &gt; Report Console on the new UI (/reports/console): pick a group, a report and its filters, then Show Report. */
public class ReportConsolePage {

    /** What Show Report gave: a file (read in memory, never saved) and / or messages. */
    public record Shown(String fileName, String text, String messages) { }

    private final Page page;

    public ReportConsolePage(Page page) { this.page = page; }

    /** Escaped by hand: the browser's regex does not know Pattern.quote's \\Q..\\E. */
    private static Pattern exactly(String text) { return Pattern.compile("^\\s*" + text.replaceAll("([\\\\.*+?^${}()|\\[\\]/])", "\\\\$1") + "\\s*$"); }

    /** Opens a group; returns the names of its reports. */
    public List<String> group(String name) {
        page.locator("main button.group-btn").filter(new Locator.FilterOptions().setHasText(exactly(name))).first().click();
        page.locator("main button.report-btn").first().waitFor();
        page.waitForTimeout(1000);
        return reports();
    }

    public List<String> reports() { return page.locator("main button.report-btn .report-name").allInnerTexts().stream().map(String::trim).toList(); }

    /** Types in "Search reports"; returns the reports left. */
    public List<String> searchReports(String text) {
        page.locator("main input[aria-label='Search reports']").fill(text);
        page.waitForTimeout(1000);
        return reports();
    }

    /** Picks a report; returns the one shown as selected. */
    public String report(String name) {
        page.locator("main button.report-btn").filter(new Locator.FilterOptions().setHas(page.locator(".report-name").filter(new Locator.FilterOptions().setHasText(exactly(name))))).first().click();
        page.waitForTimeout(2500);
        Locator chosen = page.locator("main button.report-btn.active .report-name");
        return chosen.count() == 0 ? "" : chosen.first().innerText().trim();
    }

    /** The filters offered in the drop-down. */
    public List<String> filters() {
        return page.locator("main select[aria-label='Filter'] option").allInnerTexts().stream().map(String::trim).filter(o -> !o.contains("Select")).toList();
    }

    /** The Filters card as text, e.g. "Filters 1 / 1 with value ... Location KPJ ...". */
    public String filterCard() {
        String t = page.locator("main").innerText().replaceAll("\\s+", " ");
        return t.substring(Math.max(0, t.lastIndexOf("Filters")));
    }

    public void addFilter(String name) {
        page.locator("main select[aria-label='Filter']").selectOption(new com.microsoft.playwright.options.SelectOption().setLabel(name));
        page.locator("main button:text-is('Add')").click();
        page.waitForTimeout(1500);
    }

    private Locator dialog() { return page.locator("[role=dialog].dlg:visible").last(); }

    /** Opens the value popup of the (only) filter; returns the values it lists. */
    public List<String> openValues() {
        page.locator("main button:text-is('Add value')").first().click();
        dialog().locator("ul.checklist li").first().waitFor();
        return dialog().locator("ul.checklist li").allInnerTexts().stream().map(String::trim).toList();
    }

    /** Ticks a value in the open popup and presses OK. */
    public void chooseValue(int index) {
        dialog().locator("ul.checklist li input[type=checkbox]").nth(index).check();
        dialog().locator("button:text-is('OK')").click();
        page.waitForTimeout(1200);
    }

    /** The filters on the card (some reports add their mandatory filter by themselves), each with its shown value. */
    public List<String> addedFilters() {
        Object o = page.evaluate("() => " + ROWS + ".map(r => r.innerText.split('\\n').map(x => x.trim()).filter(x => x && !['Add value', 'Remove'].includes(x)).join(': '))");
        return ((List<?>) o).stream().map(String::valueOf).toList();
    }

    /** One element per added filter: the largest box round an "Add value" button that holds only that filter. */
    private static final String ROWS = "[...document.querySelectorAll('main button')].filter(b => b.textContent.trim() === 'Add value').map(b => { let r = b; "
            + "const ok = e => { const t = [...e.querySelectorAll('button')].map(x => x.textContent.trim()); return !e.querySelector('select') && !t.includes('Show Report') && !t.includes('Clear') && t.filter(x => x === 'Add value').length === 1; }; "
            + "while (r.parentElement && ok(r.parentElement)) r = r.parentElement; return r; })";

    /** Adds {@code name} unless it is already there, then opens its value popup. */
    private Locator openFilter(String name) {
        if (addedFilters().stream().noneMatch(f -> f.equals(name) || f.startsWith(name + ":"))) addFilter(name);
        List<String> added = addedFilters();
        int i = 0;
        while (i < added.size() && !(added.get(i).equals(name) || added.get(i).startsWith(name + ":"))) i++;
        if (i == added.size()) throw new IllegalStateException("filter " + name + " is not on the card: " + added);
        page.locator("main button:text-is('Add value')").nth(i).click();
        dialog().waitFor();
        page.waitForTimeout(1500);
        return dialog();
    }

    /**
     * Adds a filter and gives it a value: dates are typed ({@code from} - {@code to}, or {@code to} when there is one date), a radio
     * takes its last choice, a list {@code prefer} when offered, else its first entry. Returns the value the card then shows.
     */
    public String fill(String name, String from, String to, String prefer) {
        Locator d = openFilter(name);
        Locator dates = d.locator("input[placeholder='dd/mm/yyyy']");
        if (dates.count() > 0) {
            if (System.getProperty("ip.debug") != null) { page.waitForTimeout(2500); System.out.println("POPUP " + name + ": " + dates.count() + " date box(es): " + d.innerText().replaceAll("\\s+", " ")); }
            for (int i = 0; i < dates.count(); i++) {
                dates.nth(i).click();
                dates.nth(i).press("Control+a");
                dates.nth(i).pressSequentially(dates.count() > 1 && i == 0 ? from : to);
                dates.nth(i).press("Tab");
                if (System.getProperty("ip.debug") != null) System.out.println("TYPED " + i + " -> " + dates.nth(0).inputValue() + " / " + dates.last().inputValue());
                page.waitForTimeout(500);
            }
        } else if (d.locator("button:text-is('Patient Search')").count() > 0) {       // a patient: prefer is the MRN
            d.locator("input").first().fill(prefer);
            d.locator("button:text-is('Search')").click();
            page.waitForTimeout(3000);
        } else if (prefer.endsWith("*") || prefer.contains(";")) {       // "*" ticks every entry, "A;B" those named; "Doctor/..." first picks Doctor in the last drop-down
            for (int i = 0; i < d.locator("select").count(); i++) {
                boolean typed = i == d.locator("select").count() - 1 && prefer.contains("/");
                d.locator("select").nth(i).selectOption(typed ? new com.microsoft.playwright.options.SelectOption().setLabel(prefer.substring(0, prefer.indexOf('/'))) : new com.microsoft.playwright.options.SelectOption().setIndex(1));
                page.waitForTimeout(2500);
            }
            if (prefer.endsWith("*")) d.locator("label.opt:not(ul.checklist label) input[type=checkbox]").first().check();
            else {
                List<String> entries = d.locator("ul.checklist li").allInnerTexts().stream().map(String::trim).toList();
                for (String wanted : prefer.substring(prefer.indexOf('/') + 1).split(";"))
                    if (entries.contains(wanted)) d.locator("ul.checklist li input[type=checkbox]").nth(entries.indexOf(wanted)).check();
            }
            page.waitForTimeout(800);
        } else if (d.locator("input[type=radio]").count() > 0) d.locator("input[type=radio]").last().check();
        else if (d.locator("select").count() == 0 && d.locator("ul.checklist li").count() == 0) throw new IllegalStateException("filter " + name + " needs typed text");
        else for (int i = 0; prefer.isEmpty() && i < d.locator("select").count(); i++) {       // e.g. Payor Type, then the payors of that type
            d.locator("select").nth(i).selectOption(new com.microsoft.playwright.options.SelectOption().setIndex(1));
            page.waitForTimeout(2500);
        }
        if (!prefer.endsWith("*") && !prefer.contains(";") && d.locator("ul.checklist li").count() > 0) {
            if (!prefer.isEmpty()) {             // the list draws only 200 entries; its search finds the rest
                d.locator("input[type=search]").fill(prefer);
                page.waitForTimeout(1500);
                if (d.locator("ul.checklist li input[type=checkbox]").count() == 0) {
                    d.locator("input[type=search]").fill("");
                    page.waitForTimeout(1500);
                }
            }
            d.locator("ul.checklist li input[type=checkbox]").first().check();
        }
        d.locator("button:text-is('OK')").click();
        page.waitForTimeout(1200);
        return addedFilters().stream().filter(f -> f.startsWith(name + ":")).findFirst().map(f -> f.substring(name.length() + 2)).orElse("");
    }

    /** What Show Report opened: the viewer tab or the downloaded file (null if none) and any message on the console. */
    public record Viewer(Page tab, Shown file, String messages) { }

    /** Clicks Show Report for a report that opens in the viewer tab (/reports/view). */
    public Viewer showInViewer(int seconds) {
        List<Page> tabs = new ArrayList<>();
        java.util.function.Consumer<Page> on = tabs::add;
        page.context().onPage(on);
        List<Download> files = new ArrayList<>();
        java.util.function.Consumer<Download> onFile = files::add;
        page.onDownload(onFile);
        page.evaluate("() => { const q = 'div.toast, .p-toast-message, [role=alert]'; document.querySelectorAll(q).forEach(e => e.dataset.seen = '1'); }");
        String messages = "";
        try {
            page.locator("main button:text-is('Show Report')").click();
            for (int i = 0; i < seconds * 2 && tabs.isEmpty() && files.isEmpty() && messages.isEmpty(); i++) {
                page.waitForTimeout(500);
                messages = String.valueOf(page.evaluate("() => [...document.querySelectorAll('div.toast, .p-toast-message, [role=alert]')].filter(e => !e.dataset.seen).map(e => e.innerText.replace(/\\s+/g, ' ').trim()).filter(Boolean).join(' | ')"));
            }
        } finally { page.context().offPage(on); page.offDownload(onFile); }
        return new Viewer(tabs.isEmpty() ? null : tabs.get(0), files.isEmpty() ? null : read(files.get(0), messages), messages);
    }

    public void clear() {
        page.locator("main button:text-is('Clear')").first().click();
        page.waitForTimeout(1000);
    }

    /** Clicks Show Report and waits up to {@code seconds} for a file or a message. */
    public Shown show(int seconds) {
        page.evaluate("() => { const q = 'div.toast, .p-toast-message, [role=alert]'; document.querySelectorAll(q).forEach(e => e.dataset.seen = '1'); window.__msgs = []; window.__obs?.disconnect(); window.__obs = new MutationObserver(() => document.querySelectorAll(q).forEach(e => { if (e.dataset.seen) return; const t = e.innerText.replace(/\\s+/g,' ').trim(); if (t && !window.__msgs.includes(t)) window.__msgs.push(t); })); window.__obs.observe(document.body, {childList:true, subtree:true, characterData:true}); }");
        List<Download> files = new ArrayList<>();
        java.util.function.Consumer<Download> on = files::add;
        page.onDownload(on);
        String messages = "";
        try {
            page.locator("main button:text-is('Show Report')").click();
            for (int i = 0; i < seconds * 2 && files.isEmpty() && messages.isEmpty(); i++) {
                page.waitForTimeout(500);
                messages = String.valueOf(page.evaluate("() => window.__msgs.join(' | ')"));
            }
        } finally { page.offDownload(on); }
        if (files.isEmpty()) return new Shown("", "", messages);
        return read(files.get(0), messages);
    }

    /** Reads the file in memory, then deletes it. */
    private static Shown read(Download d, String messages) {
        try (InputStream in = d.createReadStream()) {
            return new Shown(d.suggestedFilename(), new String(in.readAllBytes(), StandardCharsets.UTF_8).replace("\uFEFF", ""), messages);
        } catch (Exception e) {
            return new Shown(d.suggestedFilename(), "", messages + " download failed: " + e.getMessage());
        } finally { d.delete(); }
    }

    /** CSV text to rows (quotes, commas and line breaks inside quotes handled); blank lines dropped. */
    public static List<List<String>> csv(String text) {
        List<List<String>> rows = new ArrayList<>();
        List<String> row = new ArrayList<>();
        StringBuilder cell = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i <= text.length(); i++) {
            char c = i < text.length() ? text.charAt(i) : '\n';
            if (quoted && i < text.length()) {
                if (c != '"') cell.append(c);
                else if (i + 1 < text.length() && text.charAt(i + 1) == '"') { cell.append('"'); i++; }
                else quoted = false;
            } else if (c == '"') quoted = true;
            else if (c == ',' || c == '\n') {
                row.add(cell.toString().trim());
                cell.setLength(0);
                if (c == '\n') { if (row.stream().anyMatch(v -> !v.isEmpty())) rows.add(row); row = new ArrayList<>(); }
            } else if (c != '\r') cell.append(c);
        }
        return rows;
    }
}
