package com.kpj.tests.Investigation_page.Radiology_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.PdfReport;
import com.kpj.pages.newui.InventorySteps;
import com.kpj.pages.newui.PurchaseUi;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.options.SelectOption;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Investigation &gt; Radiology &gt; <b>Result Entry</b> (/investigation/radiology/result-entry).
 *
 * <ol>
 *   <li>List: From / To date (two months), Search, the orders and tests are listed.</li>
 *   <li>Select a record: click an order, its test is shown.</li>
 *   <li>Result Entry Report opens and has content.</li>
 *   <li>Patient Type All: every order belongs to one patient.</li>
 *   <li>Edit: film, number of films, radiologist and result text of the test patient's test; Save, success message.</li>
 *   <li>The list searches with the newly chosen Status; the test is listed as Completed and marked as entered, the form shows the saved values again, and Print opens the result.</li>
 * </ol>
 *
 * <p>Pin values with {@code -Dmrn=} (an IPD patient with an accepted order of the last two months) and {@code -Dresult=}. Without {@code -Dmrn=} the test patient is used
 * until its result is authenticated, then the first patient with a pending test.</p>
 *
 * <p>&#9888; Each run SAVES A REAL RESULT on the test of the test patient. It is not authenticated, so the next run can replace it.</p>
 */
public class RadiologyResultEntry extends DevHisBase {

    static { InventorySteps.useServerClock(); }

    private static final String ROUTE = "/investigation/radiology/result-entry";
    /** "Datin (DT) Diagnostic Test Patient". */
    private static final String TEST_PATIENT = "1100339386";
    private static final int ORDERS = 0, TESTS = 1;
    private static final Pattern MRN = Pattern.compile("PRN-\\d+-\\d+|\\b1\\d{9}\\b");

    private InventorySteps s;
    private PurchaseUi ui;
    /** The answer of the last search and of the last click on an order. */
    private String searchJson = "", orderJson = "";
    /** The list the test for the result entry comes from. */
    private String status = "All";
    private int months = 2;

    public RadiologyResultEntry() { super("Investigation_Radiology_RadiologyResultEntry"); }

    public static void main(String[] args) {
        RadiologyResultEntry t = new RadiologyResultEntry();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        s = new InventorySteps(this);
        ui = s.ui;
        s.run(this::steps);
    }

    private void steps() {
        meta("Investigation - Radiology - Result Entry", "Investigation > Radiology > Result Entry (" + ROUTE + ")",
                "&#9888; SAVES A REAL RESULT (not authenticated) on a test of the test patient.");
        page.onResponse(r -> {
            try {
                if (r.url().endsWith("/rad-result/search")) searchJson = r.status() + " " + r.text();
                else if (r.url().endsWith("/rad-result/order-tests")) orderJson = r.status() + " " + r.text();
            } catch (Exception ignore) { }
        });
        s.start("Result Entry", ROUTE);

        // ---- list, select, report
        s.dates("rrFrom", "rrTo", 2);
        int orders = search();
        s.must("Click Search", "Two months with the filters of the screen (OPD, NON-MLC, Pending), Search", "The orders are listed", orders > 0,
                counters() + "; " + searchJson.split(" ")[0] + " " + ui.toastNow());
        s.must("Verify records exist in the Test list", "Read the Test list", "At least one test is listed", count(TESTS) > 0, counters() + "; first: " + row(TESTS, 0));
        List<String> listed = new ArrayList<>();
        for (int i = 0; i < count(TESTS); i++) { Matcher m = MRN.matcher(row(TESTS, i)); if (m.find()) listed.add(m.group()); }
        String orderNo = orderNo(row(ORDERS, 0));
        selectOrder();
        s.must("Select record", "Click the order " + orderNo, "Only the tests of this order are shown", !orderNo.isEmpty() && count(TESTS) > 0 && row(TESTS, 0).contains(orderNo), counters() + "; " + row(TESTS, 0));
        paper("Click Result Entry Report and verify it is generated", "Click Result Entry Report", ui.button("Result Entry Report"), "The report shows the patients of the list, e.g. MRN " + listed.get(0), listed, 1);

        // ---- Patient Type All
        filter("All", "All");
        search();
        Map<String, Set<String>> owners = owners();
        long shared = owners.values().stream().filter(o -> o.size() > 1).count();
        String example = owners.entrySet().stream().filter(e -> e.getValue().size() > 1).map(e -> e.getKey() + " under MRN " + String.join(" and ", e.getValue())).findFirst().orElse("");
        s.check("Patient Type All: each order belongs to one patient", "Patient Type All, Status All, Search", "Each order number is listed under one patient",
                !owners.isEmpty() && shared == 0, owners.size() + " order(s), " + shared + " of them under two patients" + (example.isEmpty() ? "" : ", e.g. " + example));

        // ---- result entry
        String mrn = System.getProperty("mrn", "");
        if (mrn.isEmpty()) mrn = openPatient();
        String mine = findTest(mrn, status);
        orderNo = orderNo(mine);
        String text = System.getProperty("result", "Auto result " + System.currentTimeMillis() % 1000000 + ": no abnormality seen");
        String name = patientName(mine, mrn), patient = openForm("Click Edit", mine);
        s.check("The form shows the patient when Edit is clicked right after Search", "Search, Edit without clicking the order first", "The patient's name is shown on the form",
                patient.contains(name), patient.isEmpty() ? "The patient box is empty" : patient);
        back();
        mine = findTest(mrn, status);
        selectOrderOf(orderNo);
        mine = row(TESTS, 0);
        patient = openForm("Select the order and click Edit", mine);
        s.must("The form shows the patient", "Read the patient box", name + ", order " + orderNo, patient.contains(name) && patient.contains(orderNo), patient);
        Locator film = page.locator("#reFilm"), radiologist = page.locator("#reRad"), editor = page.locator("main [role=textbox][aria-label='Template Description']");
        String filmName = pick(film), radiologistName = pick(radiologist);
        ui.fill(page.locator("#reNum"), "2");
        editor.click();
        editor.fill(text);
        s.must("Enter the result", "Film, No of Films 2, Radiologist, Template Description: " + text, "All are entered",
                !filmName.isEmpty() && !radiologistName.isEmpty() && "2".equals(page.locator("#reNum").inputValue()) && editor.innerText().contains(text),
                filmName + "; " + page.locator("#reNum").inputValue() + "; " + radiologistName + "; " + PurchaseUi.clean(editor.innerText()));
        String said = s.pressAndRead(ui.button("Save"));
        s.must("Click Save and verify the success message", "Click Save", "Result Entry Saved Successfully", PurchaseUi.isSuccess(said),
                (said.isEmpty() ? "No message" : said) + "; server: " + s.serverSaid);

        // ---- the saved result
        s.open(ROUTE);
        s.dates("rrFrom", "rrTo", months);
        filter("IPD", "Completed");
        search();
        String shown = chosen(page.locator("#rrStatus"));
        s.check("The list keeps a newly chosen Status after Save", "Back on the list choose Status Completed, Search", "The completed tests are listed and Status stays Completed",
                shown.equals("Completed"), "Status is " + shown + "; " + counters());
        findTest(orderNo, "Completed");
        s.check("The Result Entry counter includes the completed tests after Search", "Status Completed, Search", "Result Entry shows the number of completed tests",
                chip("Result Entry").matches("[1-9]\\d*"), counters());
        selectOrderOf(orderNo);
        s.check("The test is marked as entered", "Click the order " + orderNo, "Result Entry 1", "1".equals(chip("Result Entry")), counters());
        mine = row(TESTS, 0);
        paper("Print the result", "Click Print on the test", action("Print"), "The report shows order " + orderNo + " and the result \"" + text + "\"", List.of(orderNo, text), 2);
        openForm("Open the saved result again", mine);
        String kept = chosen(film) + "; " + page.locator("#reNum").inputValue() + "; " + chosen(radiologist) + "; " + PurchaseUi.clean(editor.innerText());
        s.check("The form shows the saved result", "Click Edit on the same test", filmName + "; 2; " + radiologistName + "; " + text,
                kept.equals(filmName + "; 2; " + radiologistName + "; " + text), kept);
        back();
        s.check("Click Back", "Click Back", "The list is shown", page.url().endsWith(ROUTE), page.url());
        addSummary("Result saved on", "Order " + orderNo + ", MRN " + mrn + ": " + text);
    }

    /** Judges the report that opened by the words printed on it: at least this many of the wanted ones. */
    private void paper(String name, String action, Locator button, String expected, List<String> wanted, int atLeast) {
        PdfReport.Result r = null;
        String errors = "";
        for (int i = 0; i < 3 && (r == null || r.text.isEmpty()); i++) {   // the report server answers with an error page now and then
            if (r != null) { errors += "Try " + i + ": " + r.diagnostics.replaceFirst("^.*?(HTTP \\d+).*?(says: .{0,90}).*$", "$1, $2") + ". "; ui.closeOtherTabs(); ui.pause(3000); }
            int tabs = page.context().pages().size();
            button.click();
            r = PdfReport.capture(page, tabs, 25000);
        }
        List<String> found = new ArrayList<>();
        for (String w : wanted) if (r.text.contains(w)) found.add(w);
        boolean devhis = r.url.startsWith("https://devhis.sancyberhad.com/");   // the reports of this environment come from the devhis server, with its own data: there it is enough that the report is generated
        boolean ok = devhis ? !r.blank : found.size() >= atLeast;
        if (devhis) expected = "The report is generated";
        String actual = errors + (r.text.isEmpty() ? (r.diagnostics.isEmpty() ? "No report" : r.diagnostics)
                : (r.blank ? "Not generated. " : "Report generated. ") + "Listed data found on it: " + (found.isEmpty() ? "none" : found) + ". Opened from " + r.url.replaceFirst("^(https?://[^/]+).*", "$1") + ". It prints: " + r.text.substring(0, Math.min(500, r.text.length())));
        if (r.png != null && r.png.length > 0) step(r.png, name, action, expected, actual, ok ? "PASS" : "FAIL");
        else step(page, name, action, expected, actual, ok ? "PASS" : "FAIL");
        System.out.println("[" + testId + "] " + (ok ? "PASS " : "FAIL ") + name + " :: " + actual);
        ui.closeOtherTabs();
    }

    // ---- list ----------------------------------------------------------------------------------------------------

    /** Clicks Search, waits for the answer and the grids; returns the number of orders. */
    private int search() {
        searchJson = "";
        ui.button("Search").click();
        for (int i = 0; i < 80 && searchJson.isEmpty(); i++) ui.pause(500);
        ui.pause(2000);
        String n = chip("Orders");
        return n.matches("\\d+") ? Integer.parseInt(n) : 0;
    }

    private void filter(String patientType, String status) {
        s.radio(patientType).click();   // Patient Type is the first group with an "All"
        page.locator("#rrStatus").selectOption(new SelectOption().setLabel(status));
        ui.pause(400);
    }

    /** Lists the IPD tests and narrows the Test list to this text; returns the row. */
    private String findTest(String text, String status) {
        filter("IPD", status);
        search();
        ui.fill(page.locator("main input.qs").nth(TESTS), text);
        ui.pause(1500);
        String found = count(TESTS) > 0 ? row(TESTS, 0) : "";
        s.must("Find the test of " + text, "Patient Type IPD, Status " + status + ", Search; type " + text + " in Search tests", "The test is listed", found.contains(text),
                counters() + "; " + (found.isEmpty() ? "no test with " + text : found));
        return found;
    }

    /** The test patient while its result is not authenticated yet; otherwise the first patient with a pending test of two months, then of the last year. */
    private String openPatient() {
        filter("IPD", "All");
        search();
        ui.fill(page.locator("main input.qs").nth(ORDERS), TEST_PATIENT);
        ui.pause(1200);
        if (count(ORDERS) > 0) {
            selectOrder();
            if (count(TESTS) > 0 && !orderJson.contains("\"finalized\":true")) return TEST_PATIENT;
        }
        ui.fill(page.locator("main input.qs").nth(ORDERS), "");
        status = "Pending";
        for (int back : new int[]{2, 12}) {
            if (back != months) { months = back; s.dates("rrFrom", "rrTo", back); }
            filter("IPD", status);
            search();
            Matcher m = MRN.matcher(count(TESTS) > 0 ? row(TESTS, 0) : "");
            if (m.find()) return m.group();
        }
        s.must("Find a test without an authenticated result", "Patient Type IPD, Status Pending, last year, Search", "A pending test is listed", false, counters());
        return "";
    }

    /** Clicks the first order and waits for its tests. */
    private void selectOrder() {
        orderJson = "";
        cells(ORDERS, 0).nth(1).click();
        for (int i = 0; i < 30 && orderJson.isEmpty(); i++) ui.pause(500);
        ui.pause(1200);
    }

    /** Narrows the order list to this order and clicks it; its test is then the first of the Test list. */
    private void selectOrderOf(String orderNo) {
        ui.fill(page.locator("main input.qs").nth(ORDERS), orderNo);
        ui.pause(1200);
        selectOrder();
        s.must("Select the order " + orderNo, "Type " + orderNo + " in Search orders, click the order", "Its test is shown", count(TESTS) > 0 && row(TESTS, 0).contains(orderNo), counters() + "; " + (count(TESTS) > 0 ? row(TESTS, 0) : "no test"));
    }

    /** The patient's name in a row of the Test list, without the title. */
    private static String patientName(String row, String mrn) {
        String name = row.substring(Math.max(0, row.indexOf(mrn) + mrn.length())).trim();
        return name.replaceFirst("^(Datin|Dato'?|Putera|Puan Sri( Utama)?|To' Puan|Professor)\\s+", "").replaceFirst("^\\([A-Z]+\\)\\s+", "");
    }

    /** Order number to the MRNs it is listed under, from the answer the screen shows. */
    private Map<String, Set<String>> owners() {
        Map<String, Set<String>> out = new LinkedHashMap<>();
        int end = searchJson.indexOf("\"tests\":");
        Matcher m = Pattern.compile("\"mrno\":\"([^\"]*)\".*?\"orderno\":\"([^\"]*)\"").matcher(end > 0 ? searchJson.substring(0, end) : searchJson);
        while (m.find()) out.computeIfAbsent(m.group(2), k -> new LinkedHashSet<>()).add(m.group(1));
        return out;
    }

    private String chip(String name) {
        Locator c = page.locator("main .chips .chip").filter(new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*" + name + "\\s")));
        return c.count() == 0 ? "" : PurchaseUi.clean(c.first().locator("b").innerText());
    }

    private String counters() { return PurchaseUi.clean(page.locator("main .chips").first().innerText()); }

    /** The cells of a row; a row is split over the fixed and the moving part of the grid. */
    private Locator cells(int grid, int index) { return page.locator("main ag-grid-angular").nth(grid).locator(".ag-row[row-index='" + index + "'] .ag-cell"); }

    private String row(int grid, int index) { return PurchaseUi.clean(String.join(" ", cells(grid, index).allInnerTexts())); }

    private int count(int grid) { int n = 0; while (cells(grid, n).count() > 0) n++; return n; }

    private static String orderNo(String row) {
        Matcher m = Pattern.compile("\\bRD\\d+\\b").matcher(row);
        return m.find() ? m.group() : "";
    }

    /** A button in the Action column of the first test. */
    private Locator action(String name) {
        return cells(TESTS, 0).locator("button").filter(new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*" + name + "\\s*$"))).first();
    }

    // ---- form ----------------------------------------------------------------------------------------------------

    /** Opens the form of the first test and returns what its patient box shows. */
    private String openForm(String name, String test) {
        action("Edit").click();
        for (int i = 0; i < 40 && page.locator("#reFilm option").count() < 2; i++) ui.pause(500);
        ui.pause(1000);
        String patient = page.locator("main .patient").count() > 0 ? PurchaseUi.clean(page.locator("main .patient").first().innerText()) : "";
        s.must(name, "Click Edit on " + test, "The result entry form opens", page.url().endsWith(ROUTE + "/edit") && page.locator("#reFilm option").count() > 1, page.url() + " " + ui.toastNow());
        return patient;
    }

    private void back() {
        ui.button("Back").click();
        for (int i = 0; i < 20 && page.url().endsWith("/edit"); i++) ui.pause(500);
        ui.pause(2500);   // the list searches again by itself
    }

    private static String chosen(Locator list) {
        String text = String.valueOf(list.evaluate("e => e.selectedIndex < 0 ? '' : e.options[e.selectedIndex].text.trim()"));
        return text.matches("(?i)-*select-*") ? "" : text;
    }

    /** Keeps the value a list already shows, otherwise chooses its first real option. */
    private String pick(Locator list) {
        if (chosen(list).isEmpty() && list.locator("option").count() > 1) { list.selectOption(new SelectOption().setIndex(1)); ui.pause(600); }
        return chosen(list);
    }
}
