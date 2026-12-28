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
 * Investigation &gt; Radiology &gt; <b>Result Entry Admin Auth</b> (/investigation/radiology/result-entry-admin-auth).
 *
 * <ol>
 *   <li>From / To date (two months), Search, the tests are listed.</li>
 *   <li>Select a record of the Test list.</li>
 *   <li>Change Radiologist: choose a radiologist, Save, success message; the list shows the radiologist on that test.</li>
 *   <li>Result Entry Report is generated.</li>
 *   <li>Edit, Authorization (user name and password of this run): the admin form with the Reason box opens; Reason, Save, success message.</li>
 * </ol>
 *
 * <p>&#9888; Each run CHANGES THE RADIOLOGIST of the selected test and saves its authenticated result again with a reason: a test of a test patient when one is first in the list, otherwise the first record.</p>
 */
public class RadiologyResultEntryAdminAuth extends DevHisBase {

    static { InventorySteps.useServerClock(); }

    private static final String ROUTE = "/investigation/radiology/result-entry-admin-auth";
    /** "Datin (DT) Diagnostic Test Patient" and "Datin (DTN) Test_App". */
    private static final Pattern TEST_PATIENTS = Pattern.compile("1100339386|1100339760");
    private static final int TESTS = 1;

    private InventorySteps s;
    private PurchaseUi ui;
    private String searchJson = "";

    public RadiologyResultEntryAdminAuth() { super("Investigation_Radiology_RadiologyResultEntryAdminAuth"); }

    public static void main(String[] args) {
        RadiologyResultEntryAdminAuth t = new RadiologyResultEntryAdminAuth();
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
        meta("Investigation - Radiology - Result Entry Admin Auth", "Investigation > Radiology > Result Entry Admin Auth (" + ROUTE + ")",
                "&#9888; CHANGES THE RADIOLOGIST of one listed test, then prints the Result Entry Report.");
        page.onResponse(r -> {
            try { if (r.url().endsWith("/rad-result/search")) searchJson = r.status() + " " + r.text(); } catch (Exception ignore) { }
        });
        s.start("Result Entry Admin Auth", ROUTE);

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
        String was = radiologistOf(orderNo);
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

        // ---- change an authenticated result
        openForm(orderNo);
        Locator reason = page.locator("#reReason");
        boolean canSave = ui.button("Save").isEnabled();
        if (s.check("The Admin Auth form opens and can be saved", "Read the form", "The Result Entry Admin Auth form with the Reason box; Save can be clicked", reason.count() > 0 && canSave,
                "Form: " + PurchaseUi.clean(page.locator("main header").first().innerText()) + "; " + page.url() + "; Reason box: " + (reason.count() > 0) + "; Save enabled: " + canSave)) {
            String entered = fillForm();
            reason.fill("Auto test: admin authentication");
            said = s.pressAndRead(ui.button("Save"));
            s.check("Click Save and verify the success message", entered + "; Reason: Auto test: admin authentication; Save", "Result Entry Saved Successfully", PurchaseUi.isSuccess(said), (said.isEmpty() ? "No message" : said) + "; server: " + s.serverSaid);
        }
        addSummary("Radiologist changed on", "Order " + orderNo + ": " + shown(was) + " -> " + shown(now));
    }

    /** Looks for a list whose first test belongs to a test patient; otherwise all patients. */
    private String findList() {
        for (String status : new String[]{"Pending", "All", "Completed"}) {
            filter("IPD", status);
            search();
            if (number("Tests") > 0 && TEST_PATIENTS.matcher(mrnOf(orderNo(row(0)))).find()) return "Patient Type IPD, Status " + status;
        }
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
