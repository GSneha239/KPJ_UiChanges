package com.kpj.tests.Investigation_page.Lab_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.newui.InventorySteps;
import com.kpj.pages.newui.PurchaseUi;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.SelectOption;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Investigation &gt; Lab &gt; <b>Laboratory Work Order</b> (menu: Pathology Work Order, /investigation/lab-order/pathology-work-order).
 *
 * <ol>
 *   <li><b>List:</b> From / To date (two months), Sub Group, Order Status All, Search; List Of Order; tick a test.</li>
 *   <li><b>New:</b> MRN of an admitted patient, Find; Services: name, Search, tick, Add; Test Type and Priority; Submit, Yes; "Order Saved Successfully"; the new order is listed today.</li>
 *   <li><b>Reschedule the new order:</b> select its test, Reschedule, tomorrow from the calendar, Remark, Save; success message.</li>
 * </ol>
 *
 * <p>Pin values with {@code -Dlwo.subGroup=}, {@code -Dlwo.ipdMrn=}, {@code -Dlwo.services=} (names tried in order, separated by ";").</p>
 *
 * <p>&#9888; Each run CREATES ONE REAL LAB ORDER for an admitted patient and RESCHEDULES its test.</p>
 */
public class LaboratoryWorkOrder extends DevHisBase {

    static { InventorySteps.useServerClock(); }

    static final String ROUTE = "/investigation/lab-order/pathology-work-order";
    static final String MRN = System.getProperty("lwo.ipdMrn", "1100340054");
    private static final int ORDERS = 0;
    private static final Pattern ORDER_NO = Pattern.compile("\\b40\\d{8}\\b");

    private InventorySteps s;
    private PurchaseUi ui;

    public LaboratoryWorkOrder() { super("Investigation_Lab_Pathology Work Order"); }

    public static void main(String[] args) {
        LaboratoryWorkOrder t = new LaboratoryWorkOrder();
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
        meta("Investigation - Lab - Pathology Work Order", "Investigation > Lab > Laboratory Work Order (" + ROUTE + ")",
                "&#9888; CREATES ONE REAL LAB ORDER for an admitted patient and RESCHEDULES its test.");
        s.start("Laboratory Work Order", ROUTE);
        String subGroup = System.getProperty("lwo.subGroup", "Lab-Biochemistry");

        // ---- list
        s.dates("pwFrom", "pwTo", 2);
        filters("OPD", subGroup);
        s.clickSearch();
        s.must("Click Search", "Two months, OPD, Sub Group " + subGroup + ", Order Status All, Search", "The tests are listed", count(tests()) > 0 && s.lastSearch.startsWith("200"),
                count(tests()) + " test(s) on the page; " + s.lastSearch + " " + ui.toastNow() + (count(tests()) > 0 ? "; first: " + row(tests(), 0) : ""));
        openOrders();
        s.must("Open List of Orders", "Click List Of Order", "The orders are listed", count(ORDERS) > 0, count(ORDERS) + " order(s) on the page; first: " + row(ORDERS, 0));
        cells(tests(), 0).first().click();
        ui.pause(800);
        s.check("Select a test", "Click the first test", "The test is selected", selected(tests(), 0), row(tests(), 0));

        // ---- new order
        List<String> made = order(System.getProperty("lwo.services", "Urea;Creatinine;Potassium;Sodium;Glucose;Albumin;Uric Acid;").split(";", -1));
        String orderNo = made.get(0), saved = made.get(1);

        // ---- reschedule its test; when the list does not show it, a pending test of the last two months
        if (orderNo.isEmpty()) {
            s.dates("pwFrom", "pwTo", 2);
            filters("OPD", subGroup);
            page.locator("#pwCo").selectOption(new SelectOption().setLabel("Pending"));
            s.clickSearch();
            Matcher m = ORDER_NO.matcher(count(tests()) > 0 ? row(tests(), 0) : "");
            s.must("Reschedule: Find a pending test", "The new order is not listed: two months, OPD, " + subGroup + ", Pending, Search", "A pending test is listed", m.find(), count(tests()) > 0 ? row(tests(), 0) : "No test; " + s.lastSearch);
            orderNo = m.group();
        }
        int test = find(tests(), orderNo);
        cells(tests(), test).first().click();
        ui.pause(800);
        ui.button("Reschedule").click();
        for (int i = 0; i < 20 && page.locator("#pwResD:visible").count() == 0; i++) ui.pause(300);
        s.must("Reschedule: Select the test and click Reschedule", "Click the test of order " + orderNo + ", Reschedule", "The Reschedule popup opens", page.locator("#pwResD:visible").count() > 0,
                page.locator("#pwResD:visible").count() > 0 ? "Popup open for " + row(tests(), test) : ui.toastNow());
        LocalDate day = InventorySteps.today().plusDays(1);
        String date = day.format(InventorySteps.DAY), remark = "Auto reschedule " + System.currentTimeMillis() % 100000;
        String shown = ui.pickDate("pwResD", date);
        ui.fill(page.locator("#pwResR"), remark);
        s.must("Reschedule: Pick the date and enter the Remark", "Pick " + date + " in the calendar, Remark " + remark, "Both are entered",
                shown.equals(date) && remark.equals(page.locator("#pwResR").inputValue()), shown + ", " + page.locator("#pwResR").inputValue());
        String said = s.pressAndRead(s.dialogButton("Save"));
        s.must("Reschedule: Click Save and verify the success message", "Click Save", "Test Rescheduled Successfully", PurchaseUi.isSuccess(said), (said.isEmpty() ? "No message" : said) + "; server: " + s.serverSaid);
        shown = ui.pickDate("pwTo", date);
        s.clickSearch();
        test = find(tests(), orderNo);
        s.check("Reschedule: The test is listed on the new date", "To Date " + date + ", Search", "Order " + orderNo + " is listed with the date " + date, test >= 0 && row(tests(), test).contains(date),
                "To Date " + shown + "; " + (test >= 0 ? row(tests(), test) : orderNo + " is not listed"));
        addSummary("Order saved", saved);
        addSummary("Test rescheduled", "Order " + orderNo + " to " + date);
    }

    /** New order: patient, the first of these services that is accepted ("" = any), Submit. Returns its number in today's list ("" when it is not listed) and what was saved. */
    private List<String> order(String[] wanted) {
        s.clickNew("Click New", "New", ROUTE + "/new", "The New Pathology Work Order form opens");
        s.radio("IPD").click();
        ui.pause(600);
        String mrn = MRN;
        findPatient(mrn);
        List<String> tried = new ArrayList<>(List.of(mrn));
        if (!attached()) for (String other : admitted()) {
            if (tried.size() > 8 || attached()) break;
            tried.add(other);
            findPatient(other);
        }
        s.must("Enter the MRN and click Find", "IPD, MRN " + mrn + ", Find (another admitted patient when this one was discharged)", "The patient is on the form", attached(),
                attached() ? banner() : "No patient. Tried " + tried + " " + ui.toastNow());
        String patient = page.locator("#pe-mrn").inputValue();

        String subGroup = System.getProperty("lwo.subGroup", "Lab-Biochemistry"), service = "";
        List<String> refused = new ArrayList<>();
        for (String name : wanted) {
            String said = addService(subGroup, name);
            if (said.isEmpty()) { service = picked; break; }
            refused.add((name.isEmpty() ? "any other" : name) + ": " + said);
        }
        s.must("Services: search, tick and Add", "Services, Sub Group " + subGroup + ", name, Search, tick, Add", "The service is on the order", !service.isEmpty(), service + (refused.isEmpty() ? "" : "; not added: " + refused));

        List<String> lists = new ArrayList<>();
        for (String label : new String[]{"Pathologist for", "Test Type for", "Priority for"}) {
            Locator boxes = page.locator("main table tbody select[aria-label^='" + label + "']");
            for (int i = 0; i < boxes.count(); i++) lists.add(label.replace(" for", "") + " " + pick(boxes.nth(i)));
        }
        String priority = pick(page.locator("#pe-pri"));
        s.must("Select Test Type and Priority", "Choose the first value in the lists of the row and in Priority", "They are selected", !priority.isEmpty(), lists + ", form priority " + priority);
        String said = s.pressAndRead(ui.button("Submit"));
        s.must("Click Submit and verify the success message", "Submit, answer Yes to \"Do you want to save charges ?\"", "Order Saved Successfully", PurchaseUi.isSuccess(said),
                (said.isEmpty() ? "No message" : said) + "; server: " + s.serverSaid);

        s.open(ROUTE);
        s.dates("pwFrom", "pwTo", 0);
        filters("IPD", subGroup);
        s.clickSearch();
        int mine = find(tests(), patient);
        String line = mine >= 0 ? row(tests(), mine) : "";
        Matcher m = ORDER_NO.matcher(line);
        boolean listed = m.find();
        s.check("The new order is in the list", "Today, IPD, Sub Group " + subGroup + ", Order Status All, Search, MRN " + patient, "The saved order is listed with its test", listed,
                listed ? line : "The order was saved (" + s.serverSaid.replaceFirst("^.*(\"responseId\":\\d+).*$", "$1") + ") but its test is not listed: " + count(tests()) + " test(s); " + s.lastSearch);
        return List.of(listed ? m.group() : "", "MRN " + patient + ", " + service);
    }

    // ---- list ----------------------------------------------------------------------------------------------------

    private void filters(String patientType, String subGroup) {
        s.radio(patientType).click();
        page.locator("#pwSg").selectOption(new SelectOption().setLabel(subGroup));
        page.locator("#pwCo").selectOption(new SelectOption().setLabel("All"));
        ui.pause(400);
    }

    private void openOrders() {
        if (page.locator("main ag-grid-angular").count() < 2) ui.button("List Of Order").click();
        for (int i = 0; i < 20 && page.locator("main ag-grid-angular").count() < 2; i++) ui.pause(300);
        ui.pause(1000);
    }

    /** The place of the Test Details grid: the last one; List Of Order is above it once it is opened. */
    private int tests() { return page.locator("main ag-grid-angular").count() - 1; }

    /** The cells of a row; a row is split over the fixed and the moving part of the grid. */
    private Locator cells(int grid, int index) { return page.locator("main ag-grid-angular").nth(grid).locator(".ag-row[row-index='" + index + "'] .ag-cell"); }

    private String row(int grid, int index) { return PurchaseUi.clean(String.join(" ", cells(grid, index).allInnerTexts())); }

    private int count(int grid) { int n = 0; while (cells(grid, n).count() > 0) n++; return n; }

    private int find(int grid, String text) {
        for (int i = 0; cells(grid, i).count() > 0; i++) if (row(grid, i).contains(text)) return i;
        return -1;
    }

    private boolean selected(int grid, int index) { return page.locator("main ag-grid-angular").nth(grid).locator(".ag-row-selected[row-index='" + index + "']").count() > 0; }

    // ---- patient and services --------------------------------------------------------------------------------------

    private void findPatient(String mrn) {
        ui.fill(page.locator("#pe-mrn"), mrn);
        for (int i = 0; i < 12 && !ui.toastNow().isEmpty(); i++) ui.pause(400);
        ui.button("Find").click();
        for (int i = 0; i < 30 && !attached() && ui.toastNow().isEmpty(); i++) ui.pause(400);
        ui.pause(500);
    }

    private boolean attached() { return page.locator("main .banner:visible").count() > 0; }

    private String banner() { return PurchaseUi.clean(page.locator("main .banner").first().innerText()); }

    /** The MRNs that the Search Patient popup lists for IPD. */
    private List<String> admitted() {
        List<String> out = new ArrayList<>();
        ui.button("Search Patient").click();
        ui.pause(2500);
        if (!s.dialogOpen()) return out;
        s.dialogButton("Search").click();
        Locator hits = s.dialog().locator("tbody tr").filter(new Locator.FilterOptions().setHas(page.locator("td:nth-child(3)")));
        for (int i = 0; i < 40 && hits.count() == 0; i++) ui.pause(500);
        for (String line : hits.allInnerTexts()) {
            Matcher m = Pattern.compile("PRN-\\d+-\\d+|\\b\\d{9,12}\\b").matcher(line);
            if (m.find()) out.add(m.group());
        }
        s.dialogButton("Close").click();
        ui.pause(900);
        return out;
    }

    private String picked = "";

    /** Adds the first service of this sub group and name that the popup accepts; returns "" or the reason why none was added. */
    private String addService(String subGroup, String name) {
        ui.button("Services").click();
        for (int i = 0; i < 30 && page.locator("#sv-n:visible").count() == 0; i++) ui.pause(400);
        ui.pause(1500);
        page.locator("#sv-s").selectOption(new SelectOption().setLabel(subGroup));
        ui.fill(page.locator("#sv-n"), name);
        try { page.waitForResponse(r -> r.url().endsWith("/services/search"), () -> s.dialogButton("Search").click()); }
        catch (com.microsoft.playwright.PlaywrightException e) { System.out.println("[" + testId + "] services: " + PurchaseUi.firstLine(e)); }
        ui.pause(1500);
        Locator rows = s.dialog().locator("tbody tr").filter(new Locator.FilterOptions().setHas(page.locator("input[type=checkbox]")));
        String said = "not found";
        int most = Math.min(rows.count(), name.isEmpty() ? 14 : 2);
        for (int i = 0; i < most && s.dialogOpen(); i++) {
            for (int k = 0; k < rows.count(); k++) { Locator box = rows.nth(k).locator("input[type=checkbox]"); if (box.isChecked() != (k == i)) box.click(); }
            picked = PurchaseUi.clean(rows.nth(i).locator("td").nth(2).innerText());
            for (int k = 0; k < 12 && !ui.toastNow().isEmpty(); k++) ui.pause(400);
            s.dialogButton("Add").click();
            said = "";
            for (int k = 0; k < 25 && s.dialogOpen() && said.isEmpty(); k++) { ui.pause(400); said = ui.toastNow(); }
        }
        if (!s.dialogOpen()) { ui.pause(700); return ""; }
        s.dialogButton("Close").click();
        ui.pause(900);
        return said.isEmpty() ? "no message" : said;
    }

    /** Keeps the value a list already shows, otherwise chooses its first real option; "" when it has none. */
    private String pick(Locator list) {
        String js = "e => e.selectedIndex < 0 ? '' : e.options[e.selectedIndex].text.trim()";
        String text = String.valueOf(list.evaluate(js));
        if (text.matches("(?i)-*select-*|") && list.locator("option").count() > 1 && list.isEnabled()) { list.selectOption(new SelectOption().setIndex(1)); ui.pause(500); text = String.valueOf(list.evaluate(js)); }
        return text.matches("(?i)-*select-*") ? "" : text;
    }
}
