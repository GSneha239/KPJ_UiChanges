package com.kpj.tests.Investigation_page.Lab_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.newui.InventorySteps;
import com.kpj.pages.newui.PurchaseUi;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.options.FilePayload;
import com.microsoft.playwright.options.SelectOption;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Investigation &gt; Lab &gt; <b>Pathology Report Upload</b> (/investigation/histo/report-upload/pathology).
 *
 * <ol>
 *   <li>From / To date (two months), OPD, Outsource, Sub Group, Search; a test without a report is selected.</li>
 *   <li>Upload: Sample Upload Date, PDF, Note, Remarks, Bill No/Consignment Note No, Agent; Save; success message.</li>
 *   <li>The test now has Preview; Preview opens the uploaded report.</li>
 * </ol>
 *
 * <p>&#9888; Each run UPLOADS ONE REAL REPORT. The uploaded report can be delivered by {@link ReportDelivery}.</p>
 */
public class PathologyReportUpload extends DevHisBase {

    static { InventorySteps.useServerClock(); }

    static final String ROUTE = "/investigation/histo/report-upload/pathology";
    private static final int TESTS = 1;

    private InventorySteps s;
    private PurchaseUi ui;

    public PathologyReportUpload() { super("Investigation_Lab_PathologyReportUpload"); }

    public static void main(String[] args) {
        PathologyReportUpload t = new PathologyReportUpload();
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
        meta("Investigation - Lab - Pathology Report Upload", "Investigation > Lab > Pathology Report Upload (" + ROUTE + ")", "&#9888; UPLOADS A REAL PDF REPORT for one outsourced test.");
        s.start("Pathology Report Upload", ROUTE);
        s.dates("ruFrom", "ruTo", 2);
        s.radio("OPD").click();
        s.radio("Outsource").click();
        String group = "", tried = "";
        int waiting = -1;
        String withReport = "";
        java.util.Set<String> groups = new java.util.LinkedHashSet<>(java.util.List.of(System.getProperty("upload.subGroup", "Lab-Haemotology"), "Lab-Biochemistry"));
        for (String o : page.locator("#ruSub option").allInnerTexts()) if (!o.contains("Select") && !o.isBlank()) groups.add(o.trim());
        for (String g : groups) {
            page.locator("#ruSub").selectOption(new SelectOption().setLabel(g));
            s.clickSearch();
            for (int i = 0; i < count() && waiting < 0; i++) if (!uploaded(i)) waiting = i; else if (withReport.isEmpty()) withReport = g;
            tried += (tried.isEmpty() ? "" : ", ") + g + " " + count();
            if (waiting >= 0) { group = g; break; }
        }
        if (waiting < 0 && !withReport.isEmpty()) {   // every test of the last two months has its report: only the preview is left
            s.skipped("Upload a report", "Two months, OPD, Outsource, Search in each Sub Group", "A test waiting for its report is listed", "Every outsourced test has a report already; tests per Sub Group: " + tried);
            page.locator("#ruSub").selectOption(new SelectOption().setLabel(withReport));
            s.clickSearch();
            int done = 0;
            while (!uploaded(done)) done++;
            openPreview(done);
            return;
        }
        s.must("Select the Sub Group, click Search and verify Test Details", "OPD, Outsource, Sub Group " + (group.isEmpty() ? "each" : group) + ", Search", "A test waiting for its report is listed", waiting >= 0,
                (waiting >= 0 ? row(waiting) : "No outsourced test is listed; " + s.lastSearch) + "; tests per Sub Group: " + tried);
        String line = row(waiting), orderNo = orderNo(waiting);
        cells(waiting).nth(1).click();
        ui.pause(1000);
        String selected = PurchaseUi.clean(page.locator("main").innerText()).replaceFirst("^.*?(Selected: .{0,90}).*$", "$1");
        s.must("Select the test", "Click the test of order " + orderNo, "The test is shown as selected", selected.startsWith("Selected: ") && selected.contains(orderNo), selected.startsWith("Selected") ? selected : "Nothing is selected");

        ui.button("Upload").click();
        for (int i = 0; i < 20 && page.locator("#ruFile:visible").count() == 0; i++) ui.pause(300);
        s.must("Click Upload", "Click Upload", "The upload popup opens", page.locator("#ruFile:visible").count() > 0, page.locator("#ruFile:visible").count() > 0 ? "Popup open" : "No popup " + ui.toastNow());
        String date = InventorySteps.today().format(InventorySteps.DAY), stamp = String.valueOf(System.currentTimeMillis() % 1000000), file = "Report_" + orderNo + "_" + stamp + ".pdf";
        String shown = ui.pickDate("ruUpDate", date);
        page.locator("#ruFile").setInputFiles(new FilePayload(file, "application/pdf", com.kpj.pages.Investigation_page.Lab_page.PathologyReportUploadE2E.pdf("Pathology report - order " + orderNo)));
        ui.fill(page.locator("#ruNote"), "Result within the normal range");
        ui.fill(page.locator("#ruRem"), "Auto report " + stamp);
        ui.fill(page.locator("#ruBill"), "CN-" + stamp);
        ui.fill(page.locator("#ruAgent"), "Pathlab Malaysia");
        String chosen = String.valueOf(page.locator("#ruFile").evaluate("e => e.files.length ? e.files[0].name : ''"));
        s.must("Fill the upload popup", "Sample Upload Date " + date + " (calendar), file " + file + ", Note, Remarks Auto report " + stamp + ", Consignment Note No CN-" + stamp + ", Agent Pathlab Malaysia", "All are entered",
                shown.equals(date) && chosen.equals(file) && page.locator("#ruAgent").inputValue().equals("Pathlab Malaysia"), shown + "; " + chosen + "; " + page.locator("#ruRem").inputValue() + "; " + page.locator("#ruBill").inputValue());
        String said = s.pressAndRead(s.dialogButton("Save"));
        s.must("Click Save and verify the success message", "Click Save", "Report Uploaded Successfully", PurchaseUi.isSuccess(said), (said.isEmpty() ? "No message" : said) + "; server: " + s.serverSaid);

        // ---- the uploaded report
        s.clickSearch();
        int now = find(line.replaceFirst("^.*?(40\\d{8}).*$", "$1"));
        s.must("The test is listed with its report", "Search again", "Order " + orderNo + " has Preview", now >= 0 && uploaded(now), now < 0 ? first() : row(now));
        openPreview(now);
        addSummary("Report uploaded", "Order " + orderNo + ": " + file);
    }

    /** Clicks Preview: the report opens in a popup of the screen. */
    private void openPreview(int index) {
        String line = row(index);
        String[] server = {""};
        java.util.function.Consumer<com.microsoft.playwright.Response> listen = r -> { if (r.url().contains("/histo/upload/")) server[0] = r.status() + " " + r.url().replaceFirst("^https?://[^/]+", "") + " " + r.headers().getOrDefault("content-type", ""); };
        page.onResponse(listen);
        preview(index).click();
        Locator paper = page.locator("iframe[src^='blob:'], embed[src^='blob:'], object[data^='blob:'], img[src^='blob:']");
        String said = "";
        for (int i = 0; i < 30 && paper.count() == 0 && said.isEmpty(); i++) { ui.pause(500); said = ui.toastNow(); }
        ui.pause(1500);
        page.offResponse(listen);
        s.check("Click Preview", "Click Preview on the test", "The uploaded report is shown", paper.count() > 0, (paper.count() > 0 ? "The report is shown" : "Nothing is shown " + said) + "; server: " + server[0] + "; " + line);
    }

    private Locator preview(int index) { return page.locator("main ag-grid-angular").nth(TESTS).locator(".ag-row[row-index='" + index + "'] button").filter(new Locator.FilterOptions().setHasText("Preview")).first(); }

    private boolean uploaded(int index) { return preview(index).count() > 0; }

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
