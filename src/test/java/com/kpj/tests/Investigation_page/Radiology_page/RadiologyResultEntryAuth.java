package com.kpj.tests.Investigation_page.Radiology_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.PdfReport;
import com.kpj.pages.newui.InventorySteps;
import com.kpj.pages.newui.PurchaseUi;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.options.SelectOption;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Investigation &gt; Radiology &gt; <b>Result Entry Authentication</b> (/investigation/radiology/result-entry-auth).
 *
 * <ol>
 *   <li>From / To date (two months), Search, the tests are listed.</li>
 *   <li>Select a record of the Test list.</li>
 *   <li>Change Radiologist: choose a radiologist, Save, success message; the list shows the radiologist on that test.</li>
 *   <li>Result Entry Report is generated.</li>
 *   <li>Edit, Authorization (user name and password of this run), Is Authenticated, Save, success message; the test is listed as Completed and Finalized.</li>
 * </ol>
 *
 * <p>&#9888; Each run AUTHENTICATES (finalizes) the result of the selected test and sets its radiologist: the first pending IPD test (the one the Result Entry test
 * entered a result for), otherwise the first pending test of the last two months, then of the last year. The report is then ready for Radiology Report Delivery.</p>
 */
public class RadiologyResultEntryAuth extends DevHisBase {

    static { InventorySteps.useServerClock(); }

    private static final String ROUTE = "/investigation/radiology/result-entry-auth";
    private static final int TESTS = 1;

    private InventorySteps s;
    private PurchaseUi ui;
    private String searchJson = "";
    private int months = 2;
    private boolean pending = true;

    public RadiologyResultEntryAuth() { super("Investigation_Radiology_Result Entry Authentication"); }

    public static void main(String[] args) {
        RadiologyResultEntryAuth t = new RadiologyResultEntryAuth();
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
        meta("Investigation - Radiology - Result Entry Authentication", "Investigation > Radiology > Result Entry Authentication (" + ROUTE + ")",
                "&#9888; CHANGES THE RADIOLOGIST of one pending test, prints the Result Entry Report and AUTHENTICATES the result.");
        page.onResponse(r -> {
            try { if (r.url().endsWith("/rad-result/search")) searchJson = r.status() + " " + r.text(); } catch (Exception ignore) { }
        });
        s.start("Result Entry Authentication", ROUTE);

        // ---- list
        s.dates("rrFrom", "rrTo", 2);
        String used = findList();
        s.must("Click Search", used + ", Search", "The tests are listed", number("Tests") > 0, counters() + "; " + searchJson.split(" ")[0] + " " + ui.toastNow());
        String test = row(0), orderNo = orderNo(test);
        s.must("Verify records exist in the Test list", "Read the Test list", "At least one test is listed", !orderNo.isEmpty(), "First: " + test);

        // ---- select a record
        Locator change = ui.button("Change Radiologist");
        boolean before = change.isEnabled();
        selectFirst();
        s.must("Select one record", "Click the first test, order " + orderNo, "The test is selected and Change Radiologist can be clicked", selected() && change.isEnabled(),
                "Selected: " + selected() + "; Change Radiologist enabled: " + before + " before, " + change.isEnabled() + " after");

        // ---- Change Radiologist
        String was = radiologistOf(orderNo), mrn = mrnOf(orderNo);
        change.click();
        Locator list = page.locator("#rrNewRad");
        for (int i = 0; i < 20 && (!s.dialogOpen() || list.locator("option").count() < 2); i++) ui.pause(500);
        s.must("Click Change Radiologist", "Click Change Radiologist", "The Change Radiologist popup opens with the radiologists", s.dialogOpen() && list.locator("option").count() > 1,
                s.dialogOpen() ? PurchaseUi.clean(s.dialog().innerText()) : "No popup " + ui.toastNow());
        String wanted = other(list, was);
        list.selectOption(new SelectOption().setLabel(wanted));
        String said = s.pressAndRead(s.dialogButton("Save"));
        s.check("Select a Radiologist and click Save", "Radiologist " + wanted + ", Save", "A success message is shown", PurchaseUi.isSuccess(said), (said.isEmpty() ? "No message" : said) + "; server: " + s.serverSaid);
        closePopup();
        search();
        String now = radiologistOf(orderNo);
        s.check("The chosen radiologist is saved on the test", "Search again, read the radiologist of order " + orderNo, wanted, now.equals(wanted),
                "Before: " + shown(was) + "; now: " + shown(now));

        // ---- report
        report();

        // ---- authenticate
        if (!pending) {
            s.skipped("Authenticate the result", "Search Status Pending for the last year", "A pending test is listed", "No pending test; only authenticated ones are listed: " + counters());
            return;
        }
        openForm(orderNo);
        String entered = fillForm();
        Locator tick = page.locator("main label").filter(new Locator.FilterOptions().setHasText("Is Authenticated")).locator("input");
        if (!tick.isChecked()) tick.check();
        s.must("Is Authenticated is ticked", "Check the result, tick Is Authenticated", "The result is shown, Is Authenticated is ticked and Save can be clicked", tick.isChecked() && ui.button("Save").isEnabled(), entered);
        said = s.pressAndRead(ui.button("Save"));
        s.must("Click Save and verify the success message", "Click Save", "Result Entry Saved Successfully", PurchaseUi.isSuccess(said), (said.isEmpty() ? "No message" : said) + "; server: " + s.serverSaid);
        s.open(ROUTE);
        s.dates("rrFrom", "rrTo", months);
        String done = completed(orderNo, mrn);
        s.check("The authenticated test is listed as Completed", "Status Completed, Search", "Order " + orderNo + " is listed", !testOf(orderNo).isEmpty(), "Listed: " + !testOf(orderNo).isEmpty());
        s.check("Clicking the order shows its test as Finalized", "Click order " + orderNo + ", MRN " + mrn, "Its test is shown and Finalized is 1", done.matches(".*\\bFinalized [1-9].*"), done.isEmpty() ? "The order is not in List of Orders" : done);
        addSummary("Authenticated", "Order " + orderNo + ", MRN " + mrn);
        addSummary("Radiologist changed on", "Order " + orderNo + ": " + shown(was) + " -> " + shown(now));
    }

    /** A pending test: IPD (where the Result Entry test enters its result), else any of two months, else of the last year. Without one, any test. */
    private String findList() {
        filter("IPD", "Pending");
        search();
        if (number("Tests") > 0) return "Patient Type IPD, Status Pending";
        for (int back : new int[]{2, 12}) {
            if (back != months) { months = back; s.dates("rrFrom", "rrTo", back); }
            filter("All", "Pending");
            search();
            if (number("Tests") > 0) return "Patient Type All, Status Pending, " + back + " months";
        }
        pending = false;
        filter("All", "All");
        search();
        return "Patient Type All, Status All";
    }

    /** Edit on the first test, then the Authorization popup with the login of this run. Returns false when the form did not open. */
    private boolean openForm(String orderNo) {
        cells(0).locator("button").filter(new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*Edit\\s*$"))).first().click();
        for (int i = 0; i < 16 && !s.dialogOpen(); i++) ui.pause(500);
        s.must("Click Edit", "Click Edit on order " + orderNo, "The Authorization popup asks for user name and password", s.dialogOpen() && page.locator("#rrPwd").count() > 0,
                s.dialogOpen() ? PurchaseUi.clean(s.dialog().innerText()) : "No popup; " + page.url() + " " + ui.toastNow());
        page.locator("#rrUser").fill(USER);
        page.locator("#rrPwd").fill(PASS);
        s.dialogButton("Ok").click();
        for (int i = 0; i < 40 && (!page.url().endsWith("/edit") || page.locator("#reFilm option").count() < 2); i++) ui.pause(500);
        ui.pause(1500);
        boolean open = page.url().endsWith("/edit") && page.locator("#reFilm option").count() > 1;
        s.must("Enter user name and password, click Ok", "User name " + USER + ", its password, Ok", "The result form opens", open, page.url() + " " + ui.toastNow());
        return open;
    }

    /** Keeps the value a list already shows, otherwise chooses its first real option. */
    private String pick(String id) {
        Locator list = page.locator(id);
        String text = String.valueOf(list.evaluate("e => e.selectedIndex < 0 ? '' : e.options[e.selectedIndex].text.trim()"));
        if (!text.isEmpty() && !text.matches("(?i)-*select-*")) return text;
        list.selectOption(new SelectOption().setIndex(1));
        ui.pause(600);
        return String.valueOf(list.evaluate("e => e.options[e.selectedIndex].text.trim()"));
    }

    /** Fills what is still empty on the form; a result that is there is kept. */
    private String fillForm() {
        String film = pick("#reFilm"), radiologist = pick("#reRad");
        if (!page.locator("#reNum").inputValue().matches("[1-9]\\d*")) ui.fill(page.locator("#reNum"), "1");
        Locator editor = page.locator("main [role=textbox][aria-label='Template Description']");
        if (PurchaseUi.clean(editor.innerText()).isEmpty()) { editor.click(); editor.fill("Auto result: no abnormality seen"); }
        return film + "; " + page.locator("#reNum").inputValue() + "; " + radiologist + "; " + PurchaseUi.clean(editor.innerText());
    }

    /** Searches Status Completed and clicks the order of this patient (an order number can be listed under two patients); returns the counters. The first Search after Save can still use the old filters. */
    private String completed(String orderNo, String mrn) {
        for (int i = 0; i < 3; i++) {
            filter("All", "Completed");
            search();
            if (!testOf(orderNo).isEmpty()) break;
        }
        ui.fill(page.locator("main input.qs").nth(0), mrn);
        ui.pause(1200);
        Locator order = page.locator("main ag-grid-angular").nth(0).locator(".ag-cell").filter(new Locator.FilterOptions().setHasText(orderNo));
        if (order.count() == 0) return "";
        order.first().click();
        ui.pause(3000);
        return counters();
    }

    private void filter(String patientType, String status) {
        s.radio(patientType).click();   // Patient Type is the first group with an "All"
        page.locator("#rrStatus").selectOption(new SelectOption().setLabel(status));
        ui.pause(400);
    }

    private void search() {
        searchJson = "";
        ui.button("Search").click();
        for (int i = 0; i < 80 && searchJson.isEmpty(); i++) ui.pause(500);
        ui.pause(2000);
    }

    private void selectFirst() {
        if (!selected()) cells(0).filter(new Locator.FilterOptions().setHasText(Pattern.compile("RD\\d+"))).first().click();   // a second click would clear the selection
        ui.pause(800);
    }

    private boolean selected() { return page.locator("main ag-grid-angular").nth(TESTS).locator(".ag-row-selected[row-index='0']").count() > 0; }

    private void closePopup() {
        if (s.dialogOpen()) s.dialogButton("Close").click();
        ui.pause(800);
    }

    /** A radiologist other than the present one when the list has one. */
    private static String other(Locator list, String present) {
        String first = "";
        for (String o : list.locator("option").allInnerTexts()) {
            String name = o.trim();
            if (name.isEmpty() || name.matches("(?i)-*select-*")) continue;
            if (first.isEmpty()) first = name;
            if (!name.equals(present)) return name;
        }
        return first;
    }

    /** The test of this order in the answer the screen shows. */
    private String testOf(String orderNo) {
        int at = searchJson.indexOf("\"tests\":");
        Matcher m = Pattern.compile("\\{[^{}]*\"orderno\":\"" + orderNo + "\"[^{}]*\\}").matcher(at < 0 ? searchJson : searchJson.substring(at));
        return m.find() ? m.group() : "";
    }

    private String mrnOf(String orderNo) { return value(testOf(orderNo), "mrno"); }

    private String radiologistOf(String orderNo) { return value(testOf(orderNo), "radiologist"); }

    private static String value(String json, String key) {
        Matcher m = Pattern.compile("\"" + key + "\":\"([^\"]*)\"").matcher(json);
        return m.find() ? m.group(1).trim() : "";
    }

    private static String shown(String radiologist) { return radiologist.isEmpty() ? "(none)" : radiologist; }

    private static String orderNo(String row) {
        Matcher m = Pattern.compile("\\bRD\\d+\\b").matcher(row);
        return m.find() ? m.group() : "";
    }

    private Locator cells(int index) { return page.locator("main ag-grid-angular").nth(TESTS).locator(".ag-row[row-index='" + index + "'] .ag-cell"); }

    private String row(int index) { return PurchaseUi.clean(String.join(" ", cells(index).allInnerTexts())); }

    private String counters() { return PurchaseUi.clean(page.locator("main .chips").first().innerText()); }

    private int number(String chip) {
        Matcher m = Pattern.compile("\\b" + chip + " (\\d+)").matcher(counters());
        return m.find() ? Integer.parseInt(m.group(1)) : 0;
    }

    /** The reports of this environment come from the devhis server, with its own data: it is enough that the report is generated. */
    private void report() {
        PdfReport.Result r = null;
        for (int i = 0; i < 3 && (r == null || r.text.isEmpty()); i++) {   // the report server answers with an error page now and then
            if (r != null) { ui.closeOtherTabs(); ui.pause(3000); }
            int tabs = page.context().pages().size();
            ui.button("Result Entry Report").click();
            r = PdfReport.capture(page, tabs, 25000);
        }
        boolean ok = !r.url.isEmpty() && !r.blank;
        String name = "Click Result Entry Report and verify it is generated", expected = "The report is generated";
        String actual = (ok ? "Report generated. " : "Not generated. ") + r.diagnostics + (r.text.isEmpty() ? "" : " It prints: " + r.text.substring(0, Math.min(400, r.text.length())));
        if (r.png != null && r.png.length > 0) step(r.png, name, "Click Result Entry Report", expected, actual, ok ? "PASS" : "FAIL");
        else step(page, name, "Click Result Entry Report", expected, actual, ok ? "PASS" : "FAIL");
        System.out.println("[" + testId + "] " + (ok ? "PASS " : "FAIL ") + name + " :: " + actual);
        ui.closeOtherTabs();
    }
}
