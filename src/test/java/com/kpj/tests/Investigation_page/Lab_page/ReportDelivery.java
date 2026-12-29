package com.kpj.tests.Investigation_page.Lab_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.newui.InventorySteps;
import com.kpj.pages.newui.PurchaseUi;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.options.SelectOption;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Investigation &gt; Lab &gt; <b>Report Delivery</b> (/investigation/lab/report-delivery).
 *
 * <ol>
 *   <li>From / To date (two months), Patient Type All, Not Delivered, Sub Group, Search; tick a report.</li>
 *   <li>Delivered: Delivered By; Save; success message.</li>
 *   <li>The report leaves Not Delivered and is listed under Delivered.</li>
 * </ol>
 *
 * <p>&#9888; Each run marks ONE REAL LAB REPORT as delivered. {@link PathologyReportUpload} makes a new one.</p>
 */
public class ReportDelivery extends DevHisBase {

    static { InventorySteps.useServerClock(); }

    static final String ROUTE = "/investigation/lab/report-delivery";
    private static final int TESTS = 0;

    private InventorySteps s;
    private PurchaseUi ui;

    public ReportDelivery() { super("Investigation_Lab_ReportDelivery"); }

    public static void main(String[] args) {
        ReportDelivery t = new ReportDelivery();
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
        meta("Investigation - Lab - Report Delivery", "Investigation > Lab > Report Delivery (" + ROUTE + ")", "&#9888; Marks A REAL lab report as delivered.");
        s.start("Report Delivery", ROUTE);
        s.dates("rdFrom", "rdTo", 2);
        s.radio("All").click();
        s.radio("Not Delivered").click();
        String group = "", tried = "";
        java.util.Set<String> groups = new java.util.LinkedHashSet<>(java.util.List.of(System.getProperty("delivery.subGroup", "Lab-Haemotology"), "Lab-Biochemistry"));
        for (String o : page.locator("#rdSg option").allInnerTexts()) if (!o.contains("Select") && !o.isBlank()) groups.add(o.trim());
        for (String g : groups) {
            page.locator("#rdSg").selectOption(new SelectOption().setLabel(g));
            s.clickSearch();
            tried += (tried.isEmpty() ? "" : ", ") + g + " " + count();
            if (count() > 0) { group = g; break; }
        }
        if (group.isEmpty()) {
            s.skipped("Deliver a report", "Two months, All, Not Delivered, Search in each Sub Group", "A finished report is listed", "No undelivered lab report exists (run PathologyReportUpload first); tests per Sub Group: " + tried);
            return;
        }
        s.must("Select the Sub Group, click Search and verify the reports", "All, Not Delivered, Sub Group " + group + ", Search", "The reports to deliver are listed", s.lastSearch.startsWith("200") && !orderNo(0).isEmpty(), count() + " report(s) on the page; first: " + row(0));
        String line = row(0), orderNo = orderNo(0);
        page.locator("main ag-grid-angular").nth(TESTS).locator(".ag-row[row-index='0'] input[type=checkbox]").first().click();
        ui.pause(800);
        s.must("Select the report", "Tick order " + orderNo, "The report is ticked", page.locator("main ag-grid-angular").nth(TESTS).locator(".ag-row[row-index='0'] input[type=checkbox]").first().isChecked(), line);
        ui.button("Delivered").click();
        for (int i = 0; i < 20 && page.locator("#rdBy:visible").count() == 0; i++) ui.pause(300);
        String by = page.locator("#rdBy:visible").count() == 0 ? "" : String.valueOf(page.locator("#rdBy").evaluate("e => e.options ? (e.selectedIndex < 0 ? '' : e.options[e.selectedIndex].text.trim()) : e.value"));
        s.must("Click Delivered", "Click Delivered", "The popup opens with Delivered By filled", !by.isEmpty() && !by.contains("Select"), by.isEmpty() ? "No popup or no name " + ui.toastNow() : "Delivered By: " + by);
        String said = s.pressAndRead(s.dialogButton("Save"));
        s.must("Click Save and verify the success message", "Click Save", "The report is delivered", PurchaseUi.isSuccess(said), (said.isEmpty() ? "No message" : said) + "; server: " + s.serverSaid);

        ui.fill(page.locator("#rdOn"), orderNo);
        s.clickSearch();
        s.check("The report leaves the Not Delivered list", "Not Delivered, Order No " + orderNo + ", Search", "The report is not listed", s.lastSearch.startsWith("200") && find(line) < 0, count() + " report(s): " + first());
        s.radio("Delivered").click();
        s.clickSearch();
        s.check("The report is listed as Delivered", "Delivered, Order No " + orderNo + ", Search", "The report is listed", find(orderNo) >= 0, first());
        addSummary("Report delivered", "Order " + orderNo + ", by " + by);
    }

    // ---- list ----------------------------------------------------------------------------------------------------

    private Locator cells(int index) { return page.locator("main ag-grid-angular").nth(TESTS).locator(".ag-row[row-index='" + index + "'] .ag-cell"); }

    private String row(int index) { return PurchaseUi.clean(String.join(" ", cells(index).allInnerTexts())); }

    private int count() { int n = 0; while (cells(n).count() > 0) n++; return n; }

    private String first() { return count() == 0 ? "no test; " + s.lastSearch + " " + ui.toastNow() : row(0); }

    private int find(String text) { for (int i = 0; i < count(); i++) if (row(i).contains(text)) return i; return -1; }

    /** The order number of a row ("" when there is none). */
    private String orderNo(int index) {
        Matcher m = Pattern.compile("\\b40\\d{8}\\b").matcher(row(index));
        return m.find() ? m.group() : "";
    }
}
