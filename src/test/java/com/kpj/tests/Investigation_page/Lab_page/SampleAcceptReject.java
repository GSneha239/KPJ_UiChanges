package com.kpj.tests.Investigation_page.Lab_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.newui.InventorySteps;
import com.kpj.pages.newui.PurchaseUi;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.options.SelectOption;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Investigation &gt; Lab &gt; <b>Sample Accept/Reject</b> (/investigation/lab/sample-acceptance).
 *
 * <ol>
 *   <li><b>Accept:</b> From / To date, MRN and Find Patient, Not Accepted, Search; tick a test; Accept: Remark, Sample Suitability, its Remark; Save; success message; listed under Accepted.</li>
 *   <li><b>Reject:</b> Not Accepted, Search; tick another test; Reject: Rejection Reason, Remark; Save; success message; listed under Rejected.</li>
 *   <li>Sample Acceptance Report.</li>
 * </ol>
 *
 * <p>&#9888; Each run ACCEPTS one collected sample and REJECTS another.</p>
 */
public class SampleAcceptReject extends DevHisBase {

    static { InventorySteps.useServerClock(); }

    static final String ROUTE = "/investigation/lab/sample-acceptance";
    private static final int TESTS = 1;

    private InventorySteps s;
    private PurchaseUi ui;

    public SampleAcceptReject() { super("Investigation_SampleAcceptReject"); }

    public static void main(String[] args) {
        SampleAcceptReject t = new SampleAcceptReject();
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
        meta("Investigation - Lab - Sample Accept/Reject", "Investigation > Lab > Sample Accept/Reject (" + ROUTE + ")",
                "&#9888; ACCEPTS one collected sample and REJECTS another.");
        s.start("Sample Accept/Reject", ROUTE);
        s.dates("saFrom", "saTo", 2);
        s.radio("All").click();   // Patient Type is the first group with an "All"
        s.radio("Not Accepted").click();
        s.clickSearch();
        s.must("[Accept] Click Search and verify Test Details", "Two months, Patient Type All, Not Accepted, Search", "The tests are listed", count(TESTS) > 0 && s.lastSearch.startsWith("200"),
                count(TESTS) + " test(s) on the page; " + s.lastSearch + " " + ui.toastNow());
        int pick = 0;   // a Full Blood Count when there is one: LabResultEntry can then enter its result
        for (int i = count(TESTS) - 1; i >= 0; i--) if (row(TESTS, i).contains("Full Blood Count")) pick = i;
        String[] first = parts(row(TESTS, pick));
        String mrn = first[2];
        ui.fill(page.locator("#saMrn"), mrn);
        page.locator("main button[aria-label='Find Patient']:visible").first().click();
        ui.pause(2500);
        s.clickSearch();
        int all = count(TESTS), foreign = 0;
        for (int i = 0; i < all; i++) if (!row(TESTS, i).contains(mrn)) foreign++;
        s.check("[Accept] Enter MRN, click Find Patient and Search", "MRN " + mrn + ", Find Patient, Search", "Only the tests of this patient are listed", all > 0 && foreign == 0,
                all + " test(s), " + foreign + " of another patient" + (ui.toastNow().isEmpty() ? "" : "; " + ui.toastNow()));

        String accepted = accept(first[0], first[1]);
        s.radio("Accepted").click();
        listed("[Accept] The sample is listed under Accepted", "Accepted", first[0], accepted);

        // ---- reject another sample, of any patient
        page.locator("main button:visible").filter(new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*Clear\\s*$"))).first().click();
        ui.pause(1500);
        s.dates("saFrom", "saTo", 2);
        s.radio("All").click();
        s.radio("Not Accepted").click();
        s.clickSearch();
        s.must("[Reject] Click Search and verify Test Details", "Clear, two months, Patient Type All, Not Accepted, Search", "The tests are listed", count(TESTS) > 0, count(TESTS) + " test(s) on the page; " + s.lastSearch);
        String[] other = parts(row(TESTS, 0));
        String orderNo = other[0];
        find(orderNo, other[1], "[Reject] ");
        ui.button("Reject").click();
        for (int i = 0; i < 20 && page.locator("#rjRs:visible").count() == 0; i++) ui.pause(300);
        s.must("[Reject] Click Reject", "Click Reject", "The Rejection Details popup opens", page.locator("#rjRs:visible").count() > 0, page.locator("#rjRs:visible").count() > 0 ? "Popup open" : ui.toastNow());
        String rejected = sample;
        page.locator("#rjRs").selectOption(new SelectOption().setLabel("Haemolysed sample"));
        String remark = "Auto reject " + System.currentTimeMillis() % 100000;
        ui.fill(page.locator("#rjRm"), remark);
        s.must("[Reject] Select the Rejection Reason and enter the Remark", "Haemolysed sample, " + remark, "Both are entered and Save is enabled",
                remark.equals(page.locator("#rjRm").inputValue()) && s.dialogButton("Save").isEnabled(), chosen("#rjRs") + ", " + page.locator("#rjRm").inputValue());
        int tabs = page.context().pages().size();
        String said = s.pressAndRead(s.dialogButton("Save"));
        s.check("[Reject] Click Save and verify the success message", "Click Save", "The sample is rejected", PurchaseUi.isSuccess(said) || said.toLowerCase().contains("rejected"), (said.isEmpty() ? "No message" : said) + "; server: " + s.serverSaid);
        ui.pause(2500);
        if (page.context().pages().size() > tabs) s.reportTab("[Reject] Verify the rejection report", "Wait for the report after Save", tabs);
        s.radio("Rejected").click();
        listed("[Reject] The sample is listed under Rejected", "Rejected", orderNo, rejected);
        com.kpj.pages.PdfReport.Result paper = null;
        for (int i = 0; i < 3 && (paper == null || paper.url.isEmpty() || paper.blank); i++) {   // the report server answers with an error page now and then
            if (paper != null) ui.pause(5000);
            ui.closeOtherTabs();
            int open = page.context().pages().size();
            ui.button("Sample Acceptance Report").click();
            paper = com.kpj.pages.PdfReport.capture(page, open, 25000);
        }
        s.check("Click Sample Acceptance Report", "Click Sample Acceptance Report", "The report is generated", !paper.url.isEmpty() && !paper.blank, paper.diagnostics);
        ui.closeOtherTabs();
        addSummary("Samples", accepted + " accepted (order " + first[0] + "), " + rejected + " rejected (order " + orderNo + ")");
    }

    private String sample = "";

    /** Order number, sample number and MRN of a row of Test Details. */
    private static String[] parts(String line) {
        Matcher m = Pattern.compile("\\b(40\\d{8})\\s+(40\\d{8})\\b").matcher(line), p = Pattern.compile("PRN-\\d+-\\d+|\\b1\\d{9}\\b").matcher(line);
        boolean ok = m.find();
        return new String[]{ok ? m.group(1) : "", ok ? m.group(2) : "", p.find() ? p.group() : ""};
    }

    /** Searches the order and ticks the test with this sample number. */
    private void find(String orderNo, String sampleNo, String p) {
        ui.fill(page.locator("#saOn"), orderNo);
        s.clickSearch();
        String line = "";
        for (int i = 0; i < count(TESTS) && line.isEmpty(); i++) if (!sampleNo.isEmpty() && row(TESTS, i).contains(sampleNo)) {
            line = row(TESTS, i);
            page.locator("main ag-grid-angular").nth(TESTS).locator(".ag-row[row-index='" + i + "'] input[type=checkbox]").first().click();
            ui.pause(700);
        }
        sample = sampleNo;
        s.must(p + "Select the test", "Order No " + orderNo + ", Search, tick the test with Sample No " + sampleNo, "The test is selected", line.contains(orderNo) && page.getByText(Pattern.compile("^\\s*1 test\\(s\\) selected")).count() > 0,
                line.isEmpty() ? "Not listed; " + s.lastSearch + " " + ui.toastNow() : line);
    }

    private String accept(String orderNo, String sampleNo) {
        String p = "[Accept] ";
        find(orderNo, sampleNo, p);
        ui.button("Accept").click();
        for (int i = 0; i < 20 && page.locator("#acRm:visible").count() == 0; i++) ui.pause(300);
        s.must(p + "Click Accept", "Click Accept", "The Acceptance Remark popup opens", page.locator("#acRm:visible").count() > 0, page.locator("#acRm:visible").count() > 0 ? "Popup open" : ui.toastNow());
        String remark = "Auto accept " + System.currentTimeMillis() % 100000;
        ui.fill(page.locator("#acRm"), remark);
        page.locator("#acSu").selectOption(new SelectOption().setLabel("Suitable"));
        ui.fill(page.locator("#acSr"), "Sample is suitable");
        String kept = page.locator("#acRm").inputValue() + ", " + chosen("#acSu") + ", " + page.locator("#acSr").inputValue() + ", " + page.locator("#acDt").inputValue();
        s.must(p + "Enter the acceptance details", "Remark " + remark + ", Sample Suitability Suitable, its Remark; the accepted date and time is filled in", "All are entered",
                kept.startsWith(remark + ", Suitable, Sample is suitable, ") && !page.locator("#acDt").inputValue().isEmpty(), kept);
        String said = s.pressAndRead(s.dialogButton("Save"));
        s.must(p + "Click Save and verify the success message", "Click Save", "The sample is accepted", PurchaseUi.isSuccess(said) || said.toLowerCase().contains("accepted"), (said.isEmpty() ? "No message" : said) + "; server: " + s.serverSaid);
        ui.pause(1500);
        ui.closeOtherTabs();
        return sample;
    }

    private void listed(String name, String status, String orderNo, String sampleNo) {
        s.clickSearch();
        String line = "";
        for (int i = 0; i < count(TESTS); i++) if (row(TESTS, i).contains(sampleNo)) line = row(TESTS, i);
        s.check(name, "Status " + status + ", Order No " + orderNo + ", Search", "Sample " + sampleNo + " is listed", !line.isEmpty(), line.isEmpty() ? count(TESTS) + " test(s), not this one; " + s.lastSearch : line);
    }

    private String chosen(String css) { return String.valueOf(page.locator(css).evaluate("e => e.selectedIndex < 0 ? '' : e.options[e.selectedIndex].text.trim()")); }

    /** The cells of a row; a row is split over the fixed and the moving part of the grid. */
    private Locator cells(int grid, int index) { return page.locator("main ag-grid-angular").nth(grid).locator(".ag-row[row-index='" + index + "'] .ag-cell"); }

    private String row(int grid, int index) { return PurchaseUi.clean(String.join(" ", cells(grid, index).allInnerTexts())); }

    private int count(int grid) { int n = 0; while (cells(grid, n).count() > 0) n++; return n; }
}
