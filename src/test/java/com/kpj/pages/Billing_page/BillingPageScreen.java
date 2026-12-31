package com.kpj.pages.Billing_page;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.kpj.core.PdfUtil;
import com.kpj.pages.PatientActionScreen;
import com.kpj.pages.PdfReport;
import com.microsoft.playwright.Download;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Response;

import java.nio.file.Files;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** A screen of the Billing module of the redesigned nHIS UI. It is only ever opened from the menu: reloading a page or going back signs the user out. */
public class BillingPageScreen extends PatientActionScreen {

    /** The questions the screen asked during the last save, in order. */
    public final List<String> questions = new ArrayList<>();
    /** The picture of the last report that was opened, or null. */
    public byte[] reportPng;
    /** The address of the last report that opened in a new tab, "" when it was downloaded. */
    public String reportUrl = "";
    /** The text printed on that report. */
    public String reportText = "";

    public BillingPageScreen(Page page, String group, String name, String path) { super(page, "Billing", group, name, path, "", ""); }

    /** For the screens of another module that work the same way. */
    protected BillingPageScreen(Page page, String module, String group, String name, String path) { super(page, module, group, name, path, "", ""); }

    // ---- requests -------------------------------------------------------------------------------

    /** The requests that this test stopped, newest last: nothing in them was stored. */
    public final List<String> halted = new ArrayList<>();
    /** What the last request that was let through sent. */
    public String sent = "";
    /** A request that changes something is only let through while this is true. */
    public boolean letSave = false;
    /** What the last list asked for. */
    public String request = "";

    /** Stops every request of the screen that changes something, unless {@link #letSave} is on. {@code reads}: the endings of the addresses that only read. */
    public void guardSaves(String part, String reads) {
        page.route("**/api/billing/**/" + part + "/**", r -> {
            String url = r.request().url().replaceAll("\\?.*", "");
            boolean reading = r.request().method().equals("GET") || url.matches(".*/(" + reads + ")");
            if (letSave && !reading) sent = String.valueOf(r.request().postData());
            if (letSave || reading) { r.resume(); return; }
            halted.add(String.valueOf(r.request().postData()));
            System.out.println("BillingPageScreen: stopped " + url + " " + r.request().postData());
            r.abort();
        });
    }

    /** Clicks a button that lists something and reads the records from the answer; empty when there are none. */
    public List<JsonObject> records(String button, String address) {
        List<JsonObject> found = new ArrayList<>();
        List<Response> answers = new ArrayList<>();
        Consumer<Response> listen = r -> { if (r.url().replaceAll("\\?.*", "").endsWith(address)) answers.add(r); };
        request = "";
        page.onResponse(listen);
        try {
            if (!tap(button)) return found;
            for (int i = 0; i < 160 && answers.isEmpty(); i++) page.waitForTimeout(250);
            if (answers.isEmpty()) { problems.add("the list did not answer within 40 seconds"); return found; }
            request = String.valueOf(answers.get(0).request().postData());
            JsonElement all = JsonParser.parseString(answers.get(0).text());
            if (all.isJsonArray()) for (JsonElement e : all.getAsJsonArray()) found.add(e.getAsJsonObject());
        } catch (RuntimeException e) { System.out.println("BillingPageScreen.records: " + e.getMessage()); problems.add("the list could not be read"); }
        finally { page.offResponse(listen); }
        page.waitForTimeout(700);
        if (message().count() > 0) keepMessage();
        waitLoaded(30);
        return found;
    }

    public static String of(JsonObject o, String key) { return !o.has(key) || o.get(key).isJsonNull() ? "" : o.get(key).getAsString().trim(); }

    // ---- filters --------------------------------------------------------------------------------

    public String lastYear(String fromId, String toId) { return enterLastYear(fromId, toId); }

    public LocalDate now() { return today(); }

    public String value(String id) {
        try { return page.locator("#" + id).inputValue(new Locator.InputValueOptions().setTimeout(5000)); } catch (Exception e) { return ""; }
    }

    private Locator labelled(String label, int nth) {
        return page.locator("main label").filter(new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*" + Pattern.quote(label).replace("\\Q", "").replace("\\E", "") + "\\s*$"))).nth(nth);
    }

    /** Selects or clears the checkbox or radio button with this label; {@code nth} tells apart labels that appear more than once. */
    public void box(String label, int nth, boolean on) {
        try {
            Locator input = labelled(label, nth).locator("input");
            input.setChecked(on, new Locator.SetCheckedOptions().setForce(true).setTimeout(8000));
            page.waitForTimeout(400);
            if (input.isChecked() != on) problems.add(label + " could not be " + (on ? "selected" : "cleared"));
        } catch (Exception e) { problems.add(label + " could not be " + (on ? "selected" : "cleared")); }
    }

    public void box(String label, boolean on) { box(label, 0, on); }

    /** Selects a value in a dropdown; the first real value for "". */
    public String option(String id, String text, String what) {
        if (!text.isEmpty()) return select(page.locator("p-select[inputid='" + id + "'], p-select:has(#" + id + ")").first(), text, new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*" + text.replaceAll("([().*+?\\[\\]])", "\\\\$1") + "(\\s*$|(?=[^A-Za-z ]))")), what); // "Valid" must not select "Invalid"
        return select(page.locator("p-select[inputid='" + id + "']").first(), "", new Locator.FilterOptions().setHasText(Pattern.compile("^(?!\\s*(-|No results|Select|All\\s*$)).*\\S")), what);
    }

    /** Selects one value in a box that takes several values. */
    public String several(String id, String text, String what) {
        try {
            page.locator("p-multiselect[inputid='" + id + "']").click(new Locator.ClickOptions().setTimeout(15000));
            page.locator("[role=option]:visible").filter(new Locator.FilterOptions().setHasText(text)).first().click(new Locator.ClickOptions().setTimeout(15000));
            page.keyboard().press("Escape");
            page.waitForTimeout(600);
            String shown = page.locator("p-multiselect[inputid='" + id + "']").innerText().replaceAll("\\s+", " ").trim();
            if (!shown.contains(text)) problems.add(what + " shows \"" + shown + "\" instead of \"" + text + "\"");
            return shown;
        } catch (Exception e) { problems.add(what + " \"" + text + "\" could not be selected"); return ""; }
    }

    /** What a dropdown shows now. */
    public String chosen(String id) {
        try { return page.locator("p-select[inputid='" + id + "']").first().innerText(new Locator.InnerTextOptions().setTimeout(4000)).replaceAll("\\s+", " ").trim(); } catch (Exception e) { return ""; }
    }

    public String suggestion(String id, String text, String what) {
        try {
            page.locator("#" + id).fill("", new Locator.FillOptions().setTimeout(8000));
            page.locator("#" + id).pressSequentially(text, new Locator.PressSequentiallyOptions().setDelay(60));
            Locator option = page.locator("[role=option]:visible").first();
            option.waitFor(new Locator.WaitForOptions().setTimeout(50000)); // the service search takes up to 30 seconds
            String chosen = option.innerText().replaceAll("\\s+", " ").trim();
            if (chosen.toLowerCase().contains("no result")) { problems.add(what + " has no entry for \"" + text + "\""); return ""; }
            option.click();
            page.waitForTimeout(900);
            return chosen;
        } catch (Exception e) { problems.add(what + " \"" + text + "\" was not found by the search"); return ""; }
    }

    /** Picks a patient in the Patient Search window. */
    public String pickPatient(String mrn) {
        try {
            dialog().locator("#ps-mrn").fill(mrn);
            click(dialogButton("Search"), "Search");
            Locator row = dialog().locator("tbody tr").filter(new Locator.FilterOptions().setHasText(mrn)).first();
            row.waitFor(new Locator.WaitForOptions().setTimeout(15000));
            String found = row.innerText().replaceAll("\\s+", " ").trim();
            row.locator("button, input").first().click(new Locator.ClickOptions().setTimeout(5000));
            page.waitForTimeout(1800);
            return found;
        } catch (Exception e) { problems.add("the patient was not found in Patient Search"); return ""; }
    }

    // ---- buttons --------------------------------------------------------------------------------

    /** Forgets the problems and the message of the step before. */
    public void fresh() { begin(); }

    /** Clicks a button of the screen. */
    public boolean tap(String button) {
        begin();
        waitNoMessage();
        boolean done = click(press(button).first(), button);
        page.waitForTimeout(500);
        return done;
    }

    public boolean has(String button) { return press(button).count() > 0; }

    public boolean usable(String button) { return has(button) && press(button).first().isEnabled(); }

    public Locator button(String text) { return press(text).first(); }

    private void waitNoMessage() { for (int i = 0; i < 40 && message().count() > 0; i++) page.waitForTimeout(250); }

    /** Clicks a button and waits for the answer of the server; the message shown, "" when none. */
    public String tapAndWait(String button, int ms) {
        if (!tap(button)) return "";
        for (int t = 0; t < ms; t += 250) { if (message().count() > 0) { keepMessage(); break; } page.waitForTimeout(250); }
        waitLoaded(60);
        return lastToast;
    }

    /** Clicks the button of the open window and waits until the window closes or a message appears (returned, or ""). */
    public String closeWindowWith(String button) {
        pressInWindow(button);
        for (int i = 0; i < 16 && lastToast.isEmpty() && !windowText().isEmpty(); i++) { if (message().count() > 0) keepMessage(); else page.waitForTimeout(250); }
        return lastToast;
    }

    public void keepMessage() {
        try { lastToast = message().innerText().replaceAll("\\s+", " ").trim(); toastPng = page.screenshot(); } catch (Exception e) { System.out.println("BillingPageScreen.keepMessage: " + e.getMessage()); }
    }

    public boolean openTabNamed(String tab) {
        begin();
        try {
            page.locator("main [role=tab], main button").filter(new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*" + tab + "\\s*\\(?\\d*\\)?\\s*$"))).first().click(new Locator.ClickOptions().setTimeout(8000));
            page.waitForTimeout(1800);
            return true;
        } catch (Exception e) { problems.add("the tab " + tab + " could not be opened"); return false; }
    }

    // ---- reading --------------------------------------------------------------------------------

    public String text() {
        try { return page.locator("main").innerText(new Locator.InnerTextOptions().setTimeout(8000)).replaceAll("\\s+", " ").trim(); } catch (Exception e) { return ""; }
    }

    /** The first group of {@code regex} in the text of the screen, or "". */
    public String find(String regex) {
        Matcher m = Pattern.compile(regex, Pattern.CASE_INSENSITIVE).matcher(text());
        return m.find() ? m.group(m.groupCount() > 0 ? 1 : 0).trim() : "";
    }

    public int number(String regex) {
        String n = find(regex).replace(",", "");
        return n.matches("\\d+") ? Integer.parseInt(n) : -1;
    }

    /** One text per record of the table on screen; a dropdown in a record counts as the value it shows. The tables of the tabs that are not open stay on the page, hidden. */
    public List<String> rows() {
        List<String> out = new ArrayList<>();
        Object rows = page.evaluate("() => { const by = new Map(), n = c => { const s = c.querySelector('select'); return (s ? (s.selectedOptions[0] || {}).text || '' : c.textContent).replace(/\\s+/g, ' ').trim(); };"
                + " [...document.querySelectorAll('main .ag-row')].filter(r => r.getClientRects().length > 0).forEach(r => { const g = [...document.querySelectorAll('main .ag-root')].indexOf(r.closest('.ag-root')), k = g + '/' + r.getAttribute('row-index');"
                + " by.set(k, (by.get(k) || []).concat([...r.querySelectorAll('.ag-cell')].map(n).filter(Boolean))); });"
                + " return [...by.values()].map(c => c.join(' | ')).filter(t => t && !/^Total\\b/.test(t)); }");
        for (Object r : (List<?>) rows) out.add(String.valueOf(r));
        return out;
    }

    /** True while the screen shows that it is loading. The table keeps a hidden "Loading..." text for screen readers, which does not count. */
    private boolean loading() {
        return Boolean.TRUE.equals(page.evaluate("() => { const main = document.querySelector('main') || document.body, walk = document.createTreeWalker(main, NodeFilter.SHOW_TEXT);"
                + " while (walk.nextNode()) { const e = walk.currentNode.parentElement; if (/Loading/.test(walk.currentNode.data) && !e.closest('[class*=aria-description]') && e.offsetWidth > 2) return true; }"
                + " return false; }"));
    }

    /** Waits until the screen no longer says it is loading; false when it still does. */
    public boolean waitLoaded(int seconds) {
        page.waitForTimeout(800);
        for (int i = 0; i < seconds * 2; i++) { if (!loading()) return true; page.waitForTimeout(500); }
        return false;
    }

    /** Waits until the patient's charges are listed; the seconds it took, -1 when nothing was listed. */
    public int waitCharges(int seconds) {
        long start = System.currentTimeMillis();
        page.waitForTimeout(1500);
        while (System.currentTimeMillis() - start < seconds * 1000L) {
            if (!loading() && button("Find patient").isEnabled() && !rows().isEmpty()) return (int) ((System.currentTimeMillis() - start) / 1000);
            page.waitForTimeout(500);
        }
        return -1;
    }

    private void scrollTable(int x) {
        page.evaluate("x => document.querySelectorAll('main .ag-body-horizontal-scroll-viewport, main .ag-center-cols-viewport').forEach(e => e.scrollLeft = x)", x);
        page.waitForTimeout(250);
    }

    /** Brings a cell of a wide table into view: the table only draws the columns on screen. */
    public Locator inRow(String css, String rowText) {
        Locator row = rowText.isEmpty() ? page.locator("main .ag-row") : page.locator("main .ag-row").filter(new Locator.FilterOptions().setHasText(rowText));
        for (int x = 0; x <= 6000 && row.count() == 0; x += 400) scrollTable(x); // the text of the record may be in a column that is not drawn now
        String index = row.count() == 0 ? "" : String.valueOf(row.first().getAttribute("row-index"));
        Locator found = page.locator("main .ag-row[row-index='" + index + "'] " + css);
        for (int x = 0; x <= 6000; x += 400) {
            scrollTable(x);
            if (found.count() > 0 && found.first().isVisible()) return found.first();
        }
        return found.first();
    }

    /** The whole record that shows this text, all columns together, or "": the table only draws the columns on screen. */
    public String wholeRow(String text) {
        java.util.Map<String, java.util.LinkedHashMap<String, String>> rows = new java.util.LinkedHashMap<>();
        for (int x = 0; x <= 6000; x += 400) {
            scrollTable(x);
            for (Object c : (List<?>) page.evaluate("() => [...document.querySelectorAll('main .ag-row .ag-cell')].map(c => [c.closest('.ag-row').getAttribute('row-index'), c.getAttribute('col-id'), c.textContent.replace(/\\s+/g, ' ').trim()])")) {
                List<?> cell = (List<?>) c;
                if (!String.valueOf(cell.get(2)).isEmpty()) rows.computeIfAbsent(String.valueOf(cell.get(0)), k -> new java.util.LinkedHashMap<>()).put(String.valueOf(cell.get(1)), String.valueOf(cell.get(2)));
            }
        }
        for (var row : rows.values()) { String all = String.join(" | ", row.values()); if (all.contains(text)) return all; }
        return "";
    }

    public Locator rowButton(String title, String rowText) { return inRow("button:is([title='" + title + "'], [aria-label='" + title + "'])", rowText); }

    /** Clicks a button in a row of the table and waits for its window. */
    public boolean rowWindow(String title, String rowText) {
        begin();
        waitNoMessage();
        if (!click(rowButton(title, rowText), title)) return false;
        for (int i = 0; i < 40 && dialog().count() == 0; i++) page.waitForTimeout(250);
        page.waitForTimeout(1000);
        return dialog().count() > 0;
    }

    /** Selects the cost center on every line of the table; the number of lines. */
    public int costCenters(String costCenter) {
        inRow(".ag-cell select", "");
        Locator selects = page.locator("main .ag-row .ag-cell select:has(option:text-is('" + costCenter + "'))");
        int n = selects.count();
        for (int i = 0; i < n; i++) {
            try { selects.nth(i).selectOption(costCenter, new Locator.SelectOptionOptions().setTimeout(5000)); page.waitForTimeout(200); }
            catch (Exception e) { problems.add("the cost center of line " + (i + 1) + " could not be selected"); }
        }
        if (n == 0) problems.add("no line has a cost center to select");
        return n;
    }

    /** Deletes a line that was just added and not saved, and confirms the question; false when it is still there. */
    public boolean deleteLine(String service) {
        int before = rows().size();
        if (!click(inRow("button:text-is('Delete')", service), "Delete")) return false;
        page.waitForTimeout(1200);
        if (windowText().contains("want to delete")) click(dialogButton("Yes"), "Yes");
        for (int i = 0; i < 16 && rows().size() >= before; i++) page.waitForTimeout(500);
        return rows().size() < before;
    }

    // ---- saving ---------------------------------------------------------------------------------

    /**
     * Saves the bill or the charges and answers the questions the screen asks: yes to saving, no to closing the visit or the
     * admission (the test patient is needed again). It stops at any window it does not know, such as a payment.
     */
    public String saveBill(String button) {
        begin();
        questions.clear();
        waitNoMessage();
        if (!click(press(button).last(), button)) return "";
        for (int t = 0; t < 240; t++) {
            if (message().count() > 0) { keepMessage(); return lastToast; }
            if (dialog().count() > 0) {
                String asked = windowText(), reply = asked.contains("close the ") ? "No"
                        : asked.matches("(?is).*(proceed saving|general public).*") ? "Yes"
                        : asked.contains("Advance amount is less") ? "Save" : asked.contains("Recalculate SST") ? "Continue" : "";
                if (reply.isEmpty()) { problems.add("the screen opened a window that this test does not answer: " + cut(asked, 200)); return ""; }
                if (questions.isEmpty() || !questions.get(questions.size() - 1).startsWith(cut(asked, 60))) questions.add(cut(asked, 230));
                click(dialogButton(reply), reply);
                page.waitForTimeout(900);
                if (reply.equals("Continue")) return "RECALCULATE";
            }
            page.waitForTimeout(250);
        }
        problems.add("no message appeared after clicking " + button);
        return "";
    }

    // ---- reports --------------------------------------------------------------------------------

    /** Clicks a button that prints or exports: the report is downloaded or shown in a new tab. What was produced, "" when nothing was. */
    public String openReport(Locator button, String what) {
        begin();
        reportPng = null;
        reportUrl = "";
        reportText = "";
        waitNoMessage();
        int before = page.context().pages().size();
        List<Download> files = new ArrayList<>();
        List<Page> tabs = new ArrayList<>();
        Consumer<Download> onFile = files::add;
        Consumer<Page> onTab = p -> { tabs.add(p); p.onDownload(onFile); };
        page.onDownload(onFile);
        page.context().onPage(onTab);
        try {
            if (!click(button, what)) return "";
            for (int t = 0; t < 120; t++) {
                page.waitForTimeout(250);
                if (!files.isEmpty()) return file(files.get(0));
                if (message().count() > 0 && tabs.isEmpty()) { keepMessage(); problems.add("no report was produced"); return ""; }
                if (t % 4 == 3 && !tabs.isEmpty()) {
                    String said = tabText(tabs.get(0)), url = tabs.get(0).url();
                    if (!url.startsWith("http") && t > 11 && said.length() > 40 && !said.contains("Preparing")) { // the screen writes the print page itself
                        reportText = said;
                        try { reportPng = tabs.get(0).screenshot(new Page.ScreenshotOptions().setTimeout(10000)); } catch (Exception e) { System.out.println("openReport picture: " + e.getMessage()); }
                        return "a print page in a new tab: " + cut(said, 120);
                    }
                    if (url.startsWith("http") && !said.contains("Preparing")) {
                        tabs.get(0).waitForTimeout(2500);
                        if (!files.isEmpty()) return file(files.get(0));
                        PdfReport.Result report = PdfReport.capture(page, before, 20000);
                        System.out.println("REPORT " + what + ": " + report.diagnostics);
                        reportUrl = report.url == null || report.url.isEmpty() ? url : report.url;
                        reportPng = report.png;
                        reportText = report.text;
                        if (!report.blank) return "a report with " + Math.max(1, report.pdfPages) + " page(s) in a new tab";
                        said = tabText(tabs.get(0));
                        if (said.length() > 150 && !said.matches("(?is).*(server error|exception|sign in|password).*")) { // a report viewer: a web page, not a PDF
                            reportText = said;
                            return "a report page in a new tab";
                        }
                        problems.add(said.isEmpty() ? "the report in the new tab is empty" : "the new tab shows: " + cut(said, 200));
                        return "";
                    }
                }
            }
            if (!tabs.isEmpty()) { reportUrl = tabs.get(0).url(); problems.add("the new tab stayed empty for 30 seconds"); try { reportPng = tabs.get(0).screenshot(new Page.ScreenshotOptions().setTimeout(5000)); } catch (Exception e) { System.out.println("openReport picture: " + e.getMessage()); } }
            else problems.add("nothing was downloaded and no new tab opened");
            return "";
        } finally {
            page.offDownload(onFile);
            page.context().offPage(onTab);
            for (Page p : tabs) try { p.close(); } catch (Exception e) { System.out.println("openReport close: " + e.getMessage()); }
            page.bringToFront();
            page.waitForTimeout(500);
        }
    }

    private String file(Download file) {
        try {
            byte[] data = Files.readAllBytes(file.path());
            if (file.suggestedFilename().toLowerCase().endsWith(".pdf")) { reportPng = PdfUtil.firstPageToPng(data); reportText = PdfUtil.text(data); }
            if (data.length < (file.suggestedFilename().toLowerCase().endsWith(".csv") ? 20 : 200)) // a list with one record is short
                problems.add("the file " + file.suggestedFilename() + " is empty");
            return "the file " + file.suggestedFilename() + " (" + data.length + " bytes)";
        } catch (Exception e) { problems.add("the file could not be downloaded"); return ""; }
    }

    /** The text of a tab, with the frames in it. */
    private static String tabText(Page tab) {
        StringBuilder all = new StringBuilder();
        try { for (var frame : tab.frames()) all.append(frame.locator("body").innerText(new Locator.InnerTextOptions().setTimeout(2000))).append(' '); } catch (Exception e) { System.out.println("tabText: " + e.getMessage().split("\n")[0]); }
        return all.toString().replaceAll("\\s+", " ").trim();
    }

    public static String cut(String text, int max) { return text.length() > max ? text.substring(0, max) + " ..." : text; }
}
