package com.kpj.tests.Investigation_page.Lab_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.newui.InventorySteps;
import com.kpj.pages.newui.PurchaseUi;
import com.microsoft.playwright.Locator;

import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Investigation &gt; Lab &gt; <b>Sample Collection</b> (/investigation/lab/sample-collection).
 *
 * <ol>
 *   <li>From / To date (two months), Patient Type All, Non Collected, Search; the orders are listed.</li>
 *   <li>Take the first test that is not collected; find its order by the Order No, select it; select its test in Test Details.</li>
 *   <li>Collect: Sample Collection Date from the calendar, Time, Save; success message and barcode.</li>
 *   <li>The test is listed under Collected with its sample number; Print Barcode; Sample Collection Report.</li>
 * </ol>
 *
 * <p>&#9888; Each run COLLECTS ONE REAL SAMPLE of a waiting order.</p>
 */
public class SampleCollection extends DevHisBase {

    static { InventorySteps.useServerClock(); }

    static final String ROUTE = "/investigation/lab/sample-collection";
    private static final int ORDERS = 0, TESTS = 1;

    private static final Pattern ORDER_NO = Pattern.compile("\\b40\\d{8}\\b");

    private InventorySteps s;
    private PurchaseUi ui;

    public SampleCollection() { super("Investigation_SampleCollection"); }

    public static void main(String[] args) {
        SampleCollection t = new SampleCollection();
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
        meta("Investigation - Lab - Sample Collection", "Investigation > Lab > Sample Collection (" + ROUTE + ")", "&#9888; COLLECTS ONE REAL SAMPLE of a waiting order.");
        s.start("Sample Collection", ROUTE);
        s.dates("scFrom", "scTo", 2);
        s.radio("All").click();   // Patient Type is the first group with an "All"
        s.radio("Non Collected").click();
        s.clickSearch();
        s.must("Click Search and verify the List of Orders", "Two months, Patient Type All, Non Collected, Search", "The orders are listed", count(ORDERS) > 0 && s.lastSearch.startsWith("200"),
                count(ORDERS) + " order(s) on the page; " + s.lastSearch + " " + ui.toastNow() + (count(ORDERS) > 0 ? "; first: " + row(ORDERS, 0) : ""));
        Matcher m = ORDER_NO.matcher(count(TESTS) > 0 ? row(TESTS, 0) : "");
        int orderAt = -1;   // the row shows the Sample No first and the Order No last
        while (m.find()) orderAt = m.start();
        s.must("Verify Test Details", "Read Test Details", "A test waiting for collection is listed", orderAt >= 0, count(TESTS) + " test(s) on the page" + (count(TESTS) > 0 ? "; first: " + row(TESTS, 0) : ""));
        String orderNo = row(TESTS, 0).substring(orderAt, orderAt + 10);
        collect(orderNo);

        s.radio("Collected").click();
        s.clickSearch();
        String line = count(TESTS) > 0 ? row(TESTS, 0) : "";
        s.check("The test is listed under Collected with its sample number", "Status Collected, Order No " + orderNo + ", Search", "Order " + orderNo + " with a sample number",
                line.contains(orderNo) && Pattern.compile("\\b40\\d{8}\\b").matcher(line.replace(orderNo, "")).find(), line.isEmpty() ? "Not listed; " + s.lastSearch : line);
        if (!line.isEmpty()) {
            tick(0);
            barcode();
            com.kpj.pages.PdfReport.Result paper = null;
            for (int i = 0; i < 3 && (paper == null || paper.url.isEmpty() || paper.blank); i++) {   // the report server answers with an error page now and then
                if (paper != null) ui.pause(5000);
                ui.closeOtherTabs();
                int tabs = page.context().pages().size();
                ui.button("Sample Collection Report").click();
                paper = com.kpj.pages.PdfReport.capture(page, tabs, 25000);
            }
            s.check("Click Sample Collection Report", "Click Sample Collection Report", "The report is generated", !paper.url.isEmpty() && !paper.blank, paper.diagnostics);
            ui.closeOtherTabs();
        }
        addSummary("Sample collected", line.isEmpty() ? "Order " + orderNo : line);
    }

    private void collect(String orderNo) {
        ui.fill(page.locator("#scOn"), orderNo);
        s.clickSearch();
        s.must("Find the order and select it", "Order No " + orderNo + ", Search, click the order", "The order is listed", count(ORDERS) > 0 && row(ORDERS, 0).contains(orderNo),
                count(ORDERS) > 0 ? row(ORDERS, 0) : "Not listed; " + s.lastSearch + " " + ui.toastNow());
        cells(ORDERS, 0).first().click();
        ui.pause(1500);
        tick(0);
        s.must("Select the test in Test Details", "Tick the first test of the order", "1 test selected", count(TESTS) > 0 && row(TESTS, 0).contains(orderNo) && "1".equals(ticked()),
                count(TESTS) + " test(s), " + ticked() + " selected: " + (count(TESTS) > 0 ? row(TESTS, 0) : ""));
        ui.button("Collect").click();
        for (int i = 0; i < 20 && page.locator("#scCd:visible").count() == 0; i++) ui.pause(300);
        s.must("Click Collect", "Click Collect", "The Sample Collection popup opens", page.locator("#scCd:visible").count() > 0, page.locator("#scCd:visible").count() > 0 ? "Popup open" : ui.toastNow());
        String date = InventorySteps.today().format(InventorySteps.DAY), time = LocalTime.now(ZoneId.of("Asia/Kuala_Lumpur")).format(DateTimeFormatter.ofPattern("HH:mm"));
        String shown = ui.pickDate("scCd", date);
        page.locator("#scCt").fill(time);
        s.must("Enter the sample collection date and time", "Pick " + date + " in the calendar, Time " + time, "Both are entered", shown.equals(date) && time.equals(page.locator("#scCt").inputValue()),
                shown + " " + page.locator("#scCt").inputValue());
        int tabs = page.context().pages().size();
        String said = s.pressAndRead(s.dialogButton("Save"));
        s.must("Click Save and verify the success message", "Click Save", "The sample is collected", PurchaseUi.isSuccess(said), (said.isEmpty() ? "No message" : said) + "; server: " + s.serverSaid);
        ui.pause(2500);
        System.out.println("[" + testId + "] after Save: tabs " + (page.context().pages().size() - tabs) + ", popup: " + (s.dialogOpen() ? PurchaseUi.clean(s.dialog().innerText()) : "none"));
        if (page.context().pages().size() > tabs) {
            com.kpj.pages.PdfReport.Result auto = com.kpj.pages.PdfReport.capture(page, tabs, 15000);
            s.check("Verify the barcode is generated", "Wait for the barcode after Save", "The barcode label is generated", auto.diagnostics.contains("HTTP 200"), auto.diagnostics);
            ui.closeOtherTabs();
        }
        ui.closeOtherTabs();
        if (s.dialogOpen() && s.dialogButton("Close").count() > 0) { s.dialogButton("Close").click(); ui.pause(800); }
    }

    /** Clicks a print button; the label is shown in a new tab or in a popup. */
    private void barcode() {
        com.kpj.pages.PdfReport.Result label = null;
        String said = "";
        for (int i = 0; i < 3 && (label == null || !label.diagnostics.contains("HTTP 200")); i++) {   // the report server answers with an error page now and then
            if (label != null) ui.pause(5000);
            ui.closeOtherTabs();
            int tabs = page.context().pages().size();
            ui.button("Print Barcode").click();
            for (int k = 0; k < 30 && page.context().pages().size() == tabs; k++) { ui.pause(500); if (said.isEmpty()) said = ui.toastNow(); }
            label = com.kpj.pages.PdfReport.capture(page, tabs, 15000);
        }
        s.check("Click Print Barcode", "Click Print Barcode", "The barcode label of the sample is generated", label.diagnostics.contains("HTTP 200"), said + "; " + label.diagnostics);
        ui.closeOtherTabs();
    }

    // ---- lists ---------------------------------------------------------------------------------------------------

    private void tick(int index) {
        Locator box = page.locator("main ag-grid-angular").nth(TESTS).locator(".ag-row[row-index='" + index + "'] input[type=checkbox]").first();
        if (!box.isChecked()) box.click();
        ui.pause(500);
    }

    /** The number in the "n test(s) selected" line. */
    private String ticked() {
        Locator line = page.getByText(Pattern.compile("\\d+ test\\(s\\) selected")).first();
        return line.count() == 0 ? "0" : line.innerText().replaceAll("\\D.*$", "");
    }

    /** The cells of a row; a row is split over the fixed and the moving part of the grid. */
    private Locator cells(int grid, int index) { return page.locator("main ag-grid-angular").nth(grid).locator(".ag-row[row-index='" + index + "'] .ag-cell"); }

    private String row(int grid, int index) { return PurchaseUi.clean(String.join(" ", cells(grid, index).allInnerTexts())); }

    private int count(int grid) { int n = 0; while (cells(grid, n).count() > 0) n++; return n; }
}
