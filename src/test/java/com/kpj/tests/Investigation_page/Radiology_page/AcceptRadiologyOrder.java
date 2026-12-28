package com.kpj.tests.Investigation_page.Radiology_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.PdfReport;
import com.kpj.pages.newui.InventorySteps;
import com.kpj.pages.newui.PurchaseUi;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.options.SelectOption;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Investigation &gt; Radiology &gt; <b>Accept-Rad Order</b> (/investigation/radiology/accept-order).
 *
 * <ol>
 *   <li>List: From / To date (two months), Order Status Not Accepted, a Sub Group with records, Search; Patient Type All; Acceptance Report.</li>
 *   <li>Prepare: a radiology work order with two tests. When this screen does not list it, a pending order of the list is used.</li>
 *   <li>Accept: click the order, tick a test, Accept, Yes, Mark Visit (department, sub department, doctor, patient type),
 *       remark and number of films, Accept, success message; the test is listed as Accepted.</li>
 *   <li>Reject: tick another pending test, Reject, reason and description, Reject, success message; the test is listed as Rejected.</li>
 * </ol>
 *
 * <p>Pin values with {@code -Dmrn=}, {@code -DsubGroup=}, {@code -Dremark=}, {@code -Dfilms=}, {@code -DrejectRemark=}.</p>
 *
 * <p>&#9888; Each run CREATES ONE REAL ORDER, ACCEPTS ONE REAL TEST (and may MARK A REAL VISIT) and REJECTS ONE REAL TEST.</p>
 */
public class AcceptRadiologyOrder extends DevHisBase {

    static { InventorySteps.useServerClock(); }

    private static final String ROUTE = "/investigation/radiology/accept-order";
    private static final String PENDING = "Not Accepted";
    private static final String[] TYPES = {"IPD", "OPD", "All"};

    private InventorySteps s;
    private PurchaseUi ui;
    /** The orders of the last Search, as the server sent them. */
    private String ordersJson = "";
    /** How many months back the order in hand was found. */
    private int months = 2;
    /** Tests this run has already accepted or rejected, as "order number test name". */
    private final Set<String> done = new LinkedHashSet<>();

    public AcceptRadiologyOrder() { super("Investigation_Radiology_AcceptRadiologyOrder"); }

    public static void main(String[] args) {
        AcceptRadiologyOrder t = new AcceptRadiologyOrder();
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
        meta("Investigation - Radiology - Accept Radiology Order", "Investigation > Radiology > Accept-Rad Order (" + ROUTE + ")",
                "&#9888; CREATES ONE REAL ORDER, ACCEPTS ONE REAL TEST (and may MARK A REAL VISIT) and REJECTS ONE REAL TEST.");
        String stamp = String.valueOf(System.currentTimeMillis() % 100000), subGroup = System.getProperty("subGroup", "X-Ray");
        s.start("Accept-Rad Order", ROUTE);

        // ---- list
        s.dates("ac-from", "ac-to", 2);
        List<String> tried = new ArrayList<>();
        List<String> groups = page.locator("#ac-sg option").allInnerTexts();
        String status = PENDING;
        for (String st : new String[]{PENDING, "All"}) {   // every order may already be accepted
            if (num("Orders") > 0) break;
            status = st;
            for (int i = 1; i < groups.size() && tests().count() == 0; i++) { search(st, groups.get(i).trim()); tried.add(st + ", " + groups.get(i).trim() + ": " + counters()); }
        }
        s.check("Click Search", "Two months, Order Status Not Accepted (All when nothing is pending), each Sub Group until tests are listed, Search", "Orders are listed", num("Orders") > 0, tried + "; first order: " + order(0) + " " + ui.toastNow());
        if (tests().count() == 0 && !order(0).isEmpty()) { page.locator("#ac-sg").selectOption(new SelectOption().setIndex(0)); orderCells(0).first().click(); ui.pause(1200); settle(); }   // no test of these sub groups: the tests of the first order
        s.check("Verify records exist in Test", "Read the Test list; click the first order when it is empty", "At least one test is listed", tests().count() > 0, tests().count() > 0 ? test(0) : "No test in " + tried);
        report();

        s.radio("All").click();
        s.dates("ac-from", "ac-to", 2);
        search(status, subGroup);
        Set<String> orders = new LinkedHashSet<>(), foreign = new LinkedHashSet<>();
        java.util.regex.Matcher numbers = Pattern.compile("\"orderno\":\"([^\"]*)\"").matcher(ordersJson);
        while (numbers.find()) orders.add(numbers.group(1));
        for (int i = 0; i < tests().count(); i++) if (!orders.contains(cell(i, 3))) foreign.add(cell(i, 3) + " " + cell(i, 4));
        s.check("Patient Type All: only tests of the listed orders", "Patient Type All, Order Status " + status + ", Sub Group " + subGroup + ", Search", "Every test belongs to an order of List Of Order", !orders.isEmpty() && foreign.isEmpty(),
                counters() + (foreign.isEmpty() ? "" : "; " + foreign.size() + " tests of other orders, e.g. " + new ArrayList<>(foreign).subList(0, Math.min(3, foreign.size()))));
        s.radio("OPD").click();

        // ---- an order of this run
        List<String> made = RadiologyWorkOrder.orderFor(s, page, System.getProperty("mrn", "1100339386"), "X-Ray/Chest 1 View", "X-Ray/Skull 1 View", "X-Ray/");
        s.must("Open Accept-Rad Order again", "Open " + ROUTE, "The screen is shown", s.open(ROUTE), page.url());
        boolean mine = false;
        for (String type : TYPES) {
            s.radio(type).click();
            ui.pause(400);
            s.dates("ac-from", "ac-to", 0);
            search(PENDING, subGroup);
            mine = openOrder(made.get(0), subGroup);
            if (mine) break;
        }
        s.check("The new work order waits for acceptance", "Today, Not Accepted, Search, Patient Type IPD, OPD and All, MRN " + made.get(0), "The order just saved is listed", mine, mine ? test(free()) : "Not listed; " + counters());

        // ---- accept
        if (!mine && !pendingOrder("Accept: Select a pending order", subGroup)) return;
        String accepted = tick("Accept");
        String remark = System.getProperty("remark", "Auto acceptance remark " + stamp), films = System.getProperty("films", "1");
        openAcceptance();
        ui.fill(page.locator("#ac-rm"), remark);
        ui.fill(page.locator("#ac-fl"), films);
        s.must("Accept: Enter the remark and the number of films", "Remark " + remark + ", No. Of Films " + films, "Both are entered",
                remark.equals(page.locator("#ac-rm").inputValue()) && films.equals(page.locator("#ac-fl").inputValue()), page.locator("#ac-rm").inputValue() + ", " + page.locator("#ac-fl").inputValue());
        String said = s.pressAndRead(s.dialogButton("Accept"));
        s.must("Accept: Click Accept and verify the success message", "Click Accept in the popup", "Sample Test Accepted Successfully", said.contains("Accepted Successfully"), (said.isEmpty() ? "No message" : said) + "; server: " + s.serverSaid);
        done.add(accepted);
        kept("Accept", "Accepted", accepted, subGroup);

        // ---- reject: the other test of the order of this run, otherwise another pending order
        if (mine) {
            mine = false;
            for (String type : TYPES) {
                s.radio(type).click();
                ui.pause(400);
                s.dates("ac-from", "ac-to", 0);
                search(PENDING, subGroup);
                mine = openOrder(made.get(0), subGroup);
                if (mine) break;
            }
        }
        if (!mine && !pendingOrder("Reject: Select a pending order", subGroup)) { addSummary("Accepted", accepted); return; }
        String rejected = tick("Reject");
        ui.button("Reject").first().click();
        for (int i = 0; i < 20 && page.locator("#ac-rr:visible").count() == 0; i++) ui.pause(300);
        s.must("Reject: Click Reject", "Click Reject", "The Rejection Details popup opens", page.locator("#ac-rr:visible").count() > 0, s.dialogOpen() ? PurchaseUi.clean(s.dialog().innerText()) : "No popup. " + ui.toastNow());
        String why = System.getProperty("rejectRemark", "Auto rejection remark " + stamp), reason = pick(page.locator("#ac-rr"));
        ui.fill(page.locator("#ac-rd"), why);
        s.must("Reject: Select the reason and enter the description", "First reason, " + why, "Both are entered", !reason.isEmpty() && why.equals(page.locator("#ac-rd").inputValue()), reason + ", " + page.locator("#ac-rd").inputValue());
        said = s.pressAndRead(s.dialogButton("Reject"));
        s.must("Reject: Click Reject and verify the success message", "Click Reject in the popup", "Sample Reject Successfully", said.contains("Reject Successfully"), (said.isEmpty() ? "No message" : said) + "; server: " + s.serverSaid);
        done.add(rejected);
        kept("Reject", "Rejected", rejected, subGroup);
        addSummary("Accepted", accepted);
        addSummary("Rejected", rejected);
    }

    // ---- list ----------------------------------------------------------------------------------------------------

    /** Chooses the status and the sub group ("" = Select), clicks Search and waits for both lists. */
    private void search(String status, String subGroup) {
        page.locator("#ac-st").selectOption(new SelectOption().setLabel(status));
        page.locator("#ac-sg").selectOption(new SelectOption().setLabel(subGroup));
        ordersJson = "";
        try { ordersJson = page.waitForResponse(r -> r.url().endsWith("/accept/orders"), () -> ui.button("Search").first().click()).text(); }
        catch (com.microsoft.playwright.PlaywrightException e) { System.out.println("[" + testId + "] search: " + PurchaseUi.firstLine(e)); }
        ui.pause(700);
        settle();
    }

    private void settle() {
        for (int i = 0; i < 40 && page.locator("main table.tbl tbody td.none").filter(new Locator.FilterOptions().setHasText("Loading")).count() > 0; i++) ui.pause(400);
        ui.pause(900);
    }

    private String counters() { return PurchaseUi.clean(page.locator("main .chips").first().innerText()); }

    private int num(String name) {
        Locator c = page.locator("main .chips .chip").filter(new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*" + name + "\\s")));
        String n = c.count() == 0 ? "" : PurchaseUi.clean(c.first().locator("b").innerText());
        return n.matches("\\d+") ? Integer.parseInt(n) : 0;
    }

    /** The text of a row in List Of Order, "" when there is none. */
    private String order(int i) { return PurchaseUi.clean(String.join(" ", orderCells(i).allInnerTexts())); }

    private Locator orderCells(int i) { return page.locator("main ag-grid-angular .ag-row[row-index='" + i + "'] .ag-cell"); }

    private Locator tests() { return page.locator("main table.tbl tbody tr").filter(new Locator.FilterOptions().setHas(page.locator("input[type=checkbox]"))); }

    /** A cell of the Test list: 1 Order Date, 3 Order No., 4 Test Name, 5 MRN. */
    private String cell(int row, int column) { return PurchaseUi.clean(tests().nth(row).locator("td").nth(column).innerText()); }

    private String test(int row) { return cell(row, 1) + " " + cell(row, 3) + " " + cell(row, 4) + " " + cell(row, 5) + " " + cell(row, 6); }

    /** Clicks an order and shows its tests; without a Sub Group when the chosen one has none. */
    private boolean clickOrder(Locator cell, String subGroup) {
        for (String g : new String[]{subGroup, "Select"}) {
            page.locator("#ac-sg").selectOption(new SelectOption().setLabel(g));
            try { page.waitForResponse(r -> r.url().endsWith("/accept/order-tests"), () -> cell.click()); }
            catch (com.microsoft.playwright.PlaywrightException e) { System.out.println("[" + testId + "] order: " + PurchaseUi.firstLine(e)); }
            settle();
            if (free() >= 0) return true;
        }
        return false;
    }

    /** The first listed test that is neither accepted nor rejected, -1 when there is none. */
    private int free() {
        for (int i = 0; i < tests().count(); i++) {
            String look = String.valueOf(tests().nth(i).getAttribute("class"));
            if (!look.contains("r-done") && !look.contains("r-rej") && !done.contains(cell(i, 3) + " " + cell(i, 4))) return i;
        }
        return -1;
    }

    /** Opens the listed order with this text (MRN or order number); false when it is not listed. */
    private boolean openOrder(String text, String subGroup) {
        Locator cell = findOrder(text);
        return cell != null && clickOrder(cell, subGroup);
    }

    /** Looks for an order on every page of List Of Order (the grid only draws the rows in view); null when it is not there. */
    private Locator findOrder(String text) {
        Locator grid = page.locator("main ag-grid-angular").first();
        Locator row = grid.locator(".ag-row").filter(new Locator.FilterOptions().setHasText(text));
        Locator first = grid.locator("[aria-label='First Page']"), next = grid.locator("[aria-label='Next Page']");
        if (first.count() > 0 && !String.valueOf(first.first().getAttribute("class")).contains("disabled")) { first.first().click(); ui.pause(500); }
        for (int p = 0; p < 20; p++) {
            for (int top = 0; top < 1500; top += 150) {
                grid.evaluate("(g, y) => g.querySelectorAll('*').forEach(e => { if (e.scrollHeight > e.clientHeight + 2 && /auto|scroll/.test(getComputedStyle(e).overflowY)) e.scrollTop = y; })", top);
                ui.pause(120);
                if (row.count() > 0) return row.first().locator(".ag-cell").first();
            }
            if (next.count() == 0 || String.valueOf(next.first().getAttribute("class")).contains("disabled")) return null;
            next.first().click();
            ui.pause(500);
        }
        return null;
    }

    /** Opens the first order that still has a pending test: of the last two months, otherwise of the last year. */
    private boolean pendingOrder(String name, String subGroup) {
        boolean open = false;
        for (String place : new String[]{"OPD 2", "IPD 2", "OPD 12", "IPD 12"}) {
            if (open) break;
            s.radio(place.split(" ")[0]).click();
            ui.pause(400);
            months = Integer.parseInt(place.split(" ")[1]);
            s.dates("ac-from", "ac-to", months);
            search(PENDING, subGroup);
            for (int i = 0; order(i).length() > 0 && !open; i++) open = clickOrder(orderCells(i).first(), subGroup);
        }
        String action = "Two months (one year when there is none), Not Accepted, Search, click an order with a pending test";
        if (open) s.check(name, action, "Its tests are listed", true, test(free()));
        else s.skipped(name, action, "Its tests are listed", "No order with a pending test, OPD or IPD, in the last year; " + counters());
        return open;
    }

    /** Ticks the first pending test and returns "order number test name". */
    private String tick(String p) {
        int row = free();
        String name = cell(row, 3) + " " + cell(row, 4), shown = test(row);
        Locator box = tests().nth(row).locator("input[type=checkbox]");
        if (!box.isChecked()) box.click();
        ui.pause(500);
        s.must(p + ": Tick the checkbox on one test", "Tick " + shown, "It is ticked", box.isChecked() && num("Ticked") > 0, "Ticked " + num("Ticked") + ": " + shown);
        return name;
    }

    /** The test is listed under its new status. */
    private void kept(String p, String status, String name, String subGroup) {
        String orderNo = name.split(" ")[0], seen = look(status, name, subGroup), otherwise = "";
        if (seen.isEmpty()) {
            String at = counters(), all = look("All", name, subGroup);
            otherwise = "Not listed; " + at + ". With Order Status All: " + (all.isEmpty() ? "not listed" : all);
        }
        s.check(p + ": The test is listed as " + status, "Order Status " + status + ", Search, click order " + orderNo, name + " is listed", !seen.isEmpty(), seen.isEmpty() ? otherwise : seen);
    }

    /** Looks for a test under this status; returns its row and the counters, "" when it is not listed. */
    private String look(String status, String name, String subGroup) {
        String orderNo = name.split(" ")[0], seen = "";
        for (String type : TYPES) {
            s.radio(type).click();
            ui.pause(400);
            s.dates("ac-from", "ac-to", months);
            search(status, subGroup);
            Locator cell = findOrder(orderNo);
            if (cell != null) {
                for (String g : new String[]{subGroup, "Select"}) {
                    if (!seen.isEmpty()) break;
                    page.locator("#ac-sg").selectOption(new SelectOption().setLabel(g));
                    cell.click();
                    ui.pause(1200);
                    settle();
                    for (int t = 0; t < tests().count(); t++) if ((cell(t, 3) + " " + cell(t, 4)).equals(name)) seen = test(t) + "; " + counters();
                }
            }
            if (!seen.isEmpty()) break;
        }
        return seen;
    }

    // ---- popups ----------------------------------------------------------------------------------------------------

    /** Clicks Accept, marks today's visit when the screen asks for it, and waits for the Acceptance Remark popup. */
    private void openAcceptance() {
        ui.button("Accept").first().click();
        String asked = waitForPopup();
        if (!asked.isEmpty()) {
            ui.confirmYes().click();
            for (int i = 0; i < 30 && page.locator("#mv-d:visible").count() == 0; i++) ui.pause(400);
            s.check("Accept: Click Accept and Yes", "Accept, answer Yes to \"" + asked + "\"", "The Mark Visit popup opens", page.locator("#mv-d:visible").count() > 0, page.locator("#mv-d:visible").count() > 0 ? "Popup open" : "No popup. " + ui.toastNow());
        }
        if (page.locator("#mv-d:visible").count() > 0) {
            String filled = fillVisit(), said = s.pressAndRead(s.dialogButton("Mark Visit"));
            boolean open = remarkOpen();
            s.check("Accept: Mark Visit", "Department, Sub Dept, Doctor, Visit Type, Patient Type, Mark Visit", "The visit is marked and the Acceptance Remark popup opens", open, filled + "; " + said + "; server: " + s.serverSaid.replaceFirst("\\{\"type\".*", ""));
            if (!open) {   // the visit could not be marked: accept without it
                s.dialogButton("Close").click();
                ui.pause(900);
                ui.button("Accept").first().click();
                if (!waitForPopup().isEmpty()) {
                    page.locator("[role=alertdialog]:visible button, [role=dialog]:visible button").filter(new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*No\\s*$"))).last().click();
                    for (int i = 0; i < 15 && !remarkOpen(); i++) ui.pause(400);
                    s.check("Accept: Answer No to the visit question", "Accept, No", "The Acceptance Remark popup opens", remarkOpen(), remarkOpen() ? "Popup open" : "Nothing opens for 6 seconds; the popup appears only after another key is pressed on the page");
                }
            }
        }
        for (int i = 0; i < 10 && !remarkOpen(); i++) ui.pause(400);
        if (!remarkOpen()) { page.locator("#ac-st").focus(); page.keyboard().press("Tab"); ui.pause(1500); }
        s.must("Accept: The Acceptance Remark popup opens", "Accept", "Remark and No. Of Films are shown", remarkOpen(), remarkOpen() ? PurchaseUi.clean(s.dialog().innerText()) : "No popup. " + ui.toastNow());
    }

    private boolean remarkOpen() { return page.locator("#ac-rm:visible").count() > 0; }

    /** Waits for the question, the Mark Visit popup or the remark popup; returns the question. */
    private String waitForPopup() {
        for (int i = 0; i < 40; i++) {
            ui.pause(400);
            Locator yes = ui.confirmYes();
            if (yes.count() > 0) return PurchaseUi.clean(yes.locator("xpath=ancestor::*[@role='dialog' or @role='alertdialog'][1]").innerText());
            if (remarkOpen() || page.locator("#mv-d:visible").count() > 0) break;
        }
        return "";
    }

    private String fillVisit() {
        ui.pause(3000);   // the previous visit is filled in first
        List<String> locked = RadiologyWorkOrder.openDoctor(page);
        List<String> filled = new ArrayList<>();
        for (String[] f : new String[][]{{"Department", "#mv-d"}, {"Sub Dept", "#mv-s"}, {"Doctor", "#mv-doc"}, {"Visit Type", "#mv-vt"}, {"Patient Type", "#mv-ps"}})
            if (page.locator(f[1] + ":visible").count() > 0) { String v = pick(page.locator(f[1])); filled.add(f[0] + " " + (v.isEmpty() ? "(empty, the list is " + (page.locator(f[1]).isEnabled() ? "enabled" : "locked") + ")" : v)); ui.pause(600); }
        return String.join(", ", filled) + (locked.isEmpty() ? "" : "; Doctor is locked in " + locked);
    }

    /** Keeps the value a list already shows, otherwise chooses its first real option; "" when it has none. */
    private String pick(Locator list) {
        for (int i = 0; i < 12 && list.locator("option").count() < 2; i++) ui.pause(400);
        String js = "e => { const t = e.selectedIndex < 0 ? '' : e.options[e.selectedIndex].text.trim(); return /^-*select-*$/i.test(t) ? '' : t; }";
        if (String.valueOf(list.evaluate(js)).isEmpty() && list.locator("option").count() > 1 && list.isEnabled()) { list.selectOption(new SelectOption().setIndex(1)); ui.pause(600); }
        return String.valueOf(list.evaluate(js));
    }

    /** The Acceptance Report prints the orders that are on the list. */
    private void report() {
        List<String> wanted = new ArrayList<>();
        for (int i = 0; i < tests().count(); i++) { wanted.add(cell(i, 3)); wanted.add(cell(i, 5)); }
        int tabs = page.context().pages().size();
        ui.button("Acceptance Report").click();
        PdfReport.Result r = PdfReport.capture(page, tabs, 25000);
        List<String> found = new ArrayList<>();
        for (String w : wanted) if (r.text.contains(w)) found.add(w);
        boolean devhis = r.url.startsWith("https://devhis.sancyberhad.com/");   // the reports of this environment come from the devhis server, with its own data: there it is enough that the report is generated
        boolean ok = devhis ? !r.blank : !found.isEmpty();
        String actual = r.text.isEmpty() ? (r.diagnostics.isEmpty() ? "No report" : r.diagnostics)
                : (r.blank ? "Not generated. " : "Report generated. ") + "Listed tests found on it: " + (found.isEmpty() ? "none" : found) + ". Opened from " + r.url.replaceFirst("^(https?://[^/]+).*", "$1") + ". It prints: " + r.text.substring(0, Math.min(400, r.text.length()));
        String expected = devhis ? "The report is generated" : "The report shows the listed tests, e.g. " + (wanted.isEmpty() ? "" : wanted.get(0) + ", MRN " + wanted.get(1));
        if (r.png != null && r.png.length > 0) step(r.png, "Click Acceptance Report", "Click Acceptance Report", expected, actual, ok ? "PASS" : "FAIL");
        else step(page, "Click Acceptance Report", "Click Acceptance Report", expected, actual, ok ? "PASS" : "FAIL");
        System.out.println("[" + testId + "] " + (ok ? "PASS " : "FAIL ") + "Click Acceptance Report :: " + actual);
        ui.closeOtherTabs();
    }
}
