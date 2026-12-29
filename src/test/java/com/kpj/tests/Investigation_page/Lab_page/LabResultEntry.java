package com.kpj.tests.Investigation_page.Lab_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.newui.InventorySteps;
import com.kpj.pages.newui.PurchaseUi;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.options.SelectOption;

/**
 * Investigation &gt; Lab &gt; <b>Lab Result Entry</b> (/investigation/lab/result-entry).
 *
 * <ol>
 *   <li>From Date 15 days back, IPD, Pending, Search; tick a test; Result Entry Report.</li>
 *   <li>Edit an accepted Full Blood Count (-Dlab.test); enter a result for each parameter, the Pathologist and an Internal Remark; Save; success message.</li>
 *   <li>Search the order again and open it: the saved results are shown.</li>
 * </ol>
 *
 * <p>&#9888; Each run SAVES ONE REAL RESULT (not authenticated).</p>
 */
public class LabResultEntry extends DevHisBase {

    static { InventorySteps.useServerClock(); }

    static final String ROUTE = "/investigation/lab/result-entry";
    private static final int TESTS = 0;

    private InventorySteps s;
    private PurchaseUi ui;

    public LabResultEntry() { super("Investigation_LabResultEntry"); }

    public static void main(String[] args) {
        LabResultEntry t = new LabResultEntry();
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
        meta("Investigation - Lab - Lab Result Entry", "Investigation > Lab > Lab Result Entry (" + ROUTE + ")", "&#9888; SAVES A REAL RESULT (not authenticated) on one accepted test.");
        s.start("Lab Result Entry", ROUTE);
        String from = InventorySteps.today().minusDays(14).format(InventorySteps.DAY);
        String shown = ui.pickDate("lrFrom", from);
        s.must("Enter From date and To date", "Pick From Date " + from + " in the calendar (the screen allows 15 days)", "Both dates are shown", shown.equals(from), shown + " - " + page.locator("#lrTo").inputValue());
        String type = "IPD";
        s.radio(type).click();
        s.clickSearch();
        if (count() == 0) { type = "OPD"; s.radio(type).click(); s.clickSearch(); }
        s.must("Click Search and verify Test Details", type + ", Pending, Search", "The accepted tests are listed", count() > 0 && s.lastSearch.startsWith("200"), count() + " test(s) on the page; first: " + first());
        tick(0);
        s.must("Select a test", "Tick the first test", "The test stays listed and is ticked", count() > 0 && page.locator("main ag-grid-angular .ag-row[row-index='0'] input[aria-label='Select test']").first().isChecked(), first());
        com.kpj.pages.PdfReport.Result paper = null;
        for (int i = 0; i < 3 && (paper == null || paper.url.isEmpty() || paper.blank); i++) {   // the report server answers with an error page now and then
            if (paper != null) ui.pause(5000);
            ui.closeOtherTabs();
            int tabs = page.context().pages().size();
            ui.button("Result Entry Report").click();
            paper = com.kpj.pages.PdfReport.capture(page, tabs, 25000);
        }
        s.check("Click Result Entry Report and verify it is generated", "Click Result Entry Report", "The report is generated", !paper.url.isEmpty() && !paper.blank, paper.diagnostics);
        ui.closeOtherTabs();

        // ---- an accepted test with result parameters
        String wanted = System.getProperty("lab.test", "Full Blood Count"), orderNo = "", test = "";
        for (String t : new String[]{"OPD", "IPD"}) if (orderNo.isEmpty()) {
            test = open(t, "Pending", wanted, "");
            if (!test.isEmpty()) { orderNo = numbers(test).split(" ")[0]; type = t; }
        }
        if (orderNo.isEmpty()) {
            s.skipped("Enter and save a result", "OPD and IPD, Pending, Search, a " + wanted + " test, Edit", "An accepted " + wanted + " test waits for its result",
                    "No accepted " + wanted + " test of the last 15 days waits for its result (SampleAcceptReject accepts one when it can)");
            String saved = open("OPD", "Completed", wanted, "Auto result");
            if (saved.isEmpty()) saved = open("IPD", "Completed", wanted, "Auto result");
            if (!saved.isEmpty()) s.check("A result saved before is shown", "Status Completed, Search, open the result this script saved", "The result and the Internal Remark are shown", results().count() > 0 && !results().first().inputValue().isBlank(),
                    "Result " + results().first().inputValue() + ", Internal Remark " + page.locator("#lreSug").inputValue() + "; " + saved);
            return;
        }
        s.must("Select a test and click Edit", "Tick the " + wanted + " test, Edit", "The result form shows the parameters of the test", results().count() > 0, results().count() + " result box(es); " + test);
        int parameters = results().count();
        String value = "5." + System.currentTimeMillis() % 10, remark = "Auto result " + System.currentTimeMillis() % 100000;
        for (int i = 0; i < parameters; i++) ui.fill(results().nth(i), value);
        String pathologist = "";
        for (String o : page.locator("#lrePa option").allInnerTexts()) if (pathologist.isEmpty() && !o.isBlank() && !o.contains("Select")) pathologist = o.trim();
        if (!pathologist.isEmpty()) page.locator("#lrePa").selectOption(new SelectOption().setLabel(pathologist));
        ui.fill(page.locator("#lreSug"), remark);
        s.must("Enter the results", "Result " + value + " for each parameter, Pathologist " + pathologist + ", Internal Remark " + remark, "All are entered",
                entered(value) == parameters && page.locator("#lreSug").inputValue().equals(remark), entered(value) + " of " + parameters + " result(s), " + page.locator("#lreSug").inputValue());
        String said = s.pressAndRead(ui.button("Save"));
        s.must("Click Save and verify the success message", "Click Save", "The result is saved", PurchaseUi.isSuccess(said), (said.isEmpty() ? "No message" : said) + "; server: " + s.serverSaid);

        for (int i = 0; i < 24 && page.url().endsWith("/edit"); i++) ui.pause(500);   // Save goes back to the list by itself
        ui.pause(2500);
        // ---- the saved result
        list(type, "Completed", orderNo);   // Edit is closed for Status All
        int again = find(numbers(test));
        s.must("Search the order again", type + ", Status Completed, Order No " + orderNo + ", Search", "The test is listed", again >= 0, first() + "; Order No box: " + page.locator("#lrOn").inputValue() + ", Status " + page.locator("#lrSt").inputValue());
        String line = row(again);
        boolean open = edit(again);
        s.check("The saved results are shown again", "Tick the test, Edit", parameters + " result(s) " + value + ", Internal Remark " + remark,
                open && entered(value) >= parameters && page.locator("#lreSug").inputValue().equals(remark), entered(value) + " result(s) " + value + " shown, remark: " + page.locator("#lreSug").inputValue() + "; " + line);
        addSummary("Result saved", "Order " + orderNo + ": " + value + " (" + test + ")");
    }

    /** Opens the first test of this name that has result boxes, and whose Internal Remark starts so; returns its row ("" when there is none). */
    private String open(String patientType, String status, String name, String remark) {
        list(patientType, status, "");
        only(name);
        java.util.List<String> samples = new java.util.ArrayList<>();
        for (int k = 0; k < count(); k++) if (row(k).contains(name)) samples.add(numbers(row(k)));
        for (int k = 0; k < Math.min(samples.size(), 4); k++) {
            if (k > 0) { list(patientType, status, ""); only(name); }
            int at = find(samples.get(k));
            String line = at < 0 ? "" : row(at);
            if (at >= 0 && edit(at) && results().count() > 0 && page.locator("#lreSug").inputValue().startsWith(remark)) return line;
        }
        return "";
    }

    /** Shows only the tests with this name: the list draws just the rows on the screen, so a test further down would be missed. */
    private void only(String name) {
        ui.pause(1500);
        ui.fill(page.locator("main input[aria-label='Search the Test Details']").first(), name);
        ui.pause(1000);
    }

    /** Order number and sample number of a row. */
    private static String numbers(String line) { return line.replaceFirst("^.*?(40\\d{8} 40\\d{8}).*$", "$1"); }

    private Locator results() { return page.locator("main textarea[aria-label*=' result ']:visible, main input[aria-label*=' result ']:visible"); }

    private int entered(String value) { int n = 0; for (int i = 0; i < results().count(); i++) if (results().nth(i).inputValue().equals(value)) n++; return n; }

    /** Opens the list again and searches: last 15 days, this patient type and status, one order ("" = all). */
    private int list(String patientType, String status, String orderNo) {
        s.open(ROUTE);
        ui.pause(2500);   // the list loads by itself first
        ui.pickDate("lrFrom", InventorySteps.today().minusDays(14).format(InventorySteps.DAY));
        s.radio(patientType).click();
        page.locator("#lrSt").selectOption(new SelectOption().setLabel(status));
        if (!orderNo.isEmpty()) ui.fill(page.locator("#lrOn"), orderNo);
        s.clickSearch();
        for (int i = 0; i < 20 && !orderNo.isEmpty() && find(orderNo) != 0; i++) {
            ui.pause(500);
            if (!page.locator("#lrOn").inputValue().equals(orderNo)) {   // the screen reloads once after Save and clears the filters: enter them again
                System.out.println("[" + testId + "] filters were cleared, entered again");
                ui.pause(2000);
                ui.pickDate("lrFrom", InventorySteps.today().minusDays(14).format(InventorySteps.DAY));
                s.radio(patientType).click();
                page.locator("#lrSt").selectOption(new SelectOption().setLabel(status));
                ui.fill(page.locator("#lrOn"), orderNo);
                s.clickSearch();
            }
        }
        return count();
    }

    private void tick(int index) {
        page.locator("main ag-grid-angular").nth(TESTS).locator(".ag-row[row-index='" + index + "'] input[aria-label='Select test']").first().click();
        ui.pause(700);
    }

    /** Ticks the test and clicks Edit; true when the result form is open. */
    private boolean edit(int index) {
        tick(index);
        ui.button("Edit").click();
        for (int i = 0; i < 24 && !page.url().endsWith("/edit"); i++) ui.pause(500);
        ui.pause(2500);
        return page.url().endsWith("/edit");
    }

    private String form() { return PurchaseUi.clean(page.locator("main").innerText()); }

    // ---- list ----------------------------------------------------------------------------------------------------

    private Locator cells(int index) { return page.locator("main ag-grid-angular").nth(TESTS).locator(".ag-row[row-index='" + index + "'] .ag-cell"); }

    private String row(int index) { return PurchaseUi.clean(String.join(" ", cells(index).allInnerTexts())); }

    private int count() { int n = 0; while (cells(n).count() > 0) n++; return n; }

    private String first() { return count() == 0 ? "no test; " + s.lastSearch + " " + ui.toastNow() : row(0); }

    private int find(String text) { for (int i = 0; i < count(); i++) if (row(i).contains(text)) return i; return -1; }
}
