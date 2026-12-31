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
 * Investigation &gt; Lab &gt; <b>Lab Result Entry</b>: attach a document to a test (/investigation/lab/result-entry/edit).
 *
 * <ol>
 *   <li>From Date 15 days back, Pending, Search; tick a test; Edit.</li>
 *   <li>Item Details; choose a PDF, File Description, Add; the document is listed; Save; success message.</li>
 *   <li>Open the test again: the document is still listed.</li>
 * </ol>
 *
 * <p>&#9888; Each run ATTACHES ONE SMALL PDF to a real test. A test of the test patient is used first (-Dlab.mrn).</p>
 */
public class LabResultEntryEdit extends DevHisBase {

    static { InventorySteps.useServerClock(); }

    static final String ROUTE = "/investigation/lab/result-entry";
    private static final int TESTS = 0;
    private static final String MRN = System.getProperty("lab.mrn", "1100340054");

    private InventorySteps s;
    private PurchaseUi ui;

    public LabResultEntryEdit() { super("Investigation_LabResultEntryEdit"); }

    public static void main(String[] args) {
        LabResultEntryEdit t = new LabResultEntryEdit();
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
        meta("Investigation - Lab - Lab Result Entry (document)", "Investigation > Lab > Lab Result Entry > Edit (" + ROUTE + "/edit)", "&#9888; ATTACHES A SMALL PDF to one accepted test.");
        s.start("Lab Result Entry", ROUTE);
        String type = "IPD";
        if (list(type, "Pending", "") == 0) { type = "OPD"; list(type, "Pending", ""); }
        s.must("Enter the dates, click Search and verify Test Details", "From Date 15 days back, " + type + ", Pending, Search", "The accepted tests are listed", count() > 0 && s.lastSearch.startsWith("200"), count() + " test(s) on the page; first: " + first());
        int mine = Math.max(0, find(MRN));
        String line = row(mine), orderNo = orderNo(mine), samples = line.replaceFirst("^.*?(40\\d{8} 40\\d{8}).*$", "$1");
        s.must("Tick the test and click Edit", "Tick order " + orderNo + ", Edit", "The result form shows the order", edit(mine) && form().contains(orderNo), page.url() + "; " + line);
        page.locator("main button:visible").filter(new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*Item Details\\s*$"))).first().click();
        ui.pause(1500);
        s.must("Click Item Details", "Click the Item Details tab", "The document fields are shown", page.locator("#lreDd").isVisible(), "File Description shown: " + page.locator("#lreDd").isVisible());

        String file = "LabDoc_" + System.currentTimeMillis() % 1000000 + ".pdf", about = "Auto document " + orderNo;
        page.locator("main input[type=file][aria-label='Choose file']").first().setInputFiles(new FilePayload(file, "application/pdf",
                com.kpj.pages.Investigation_page.Lab_page.PathologyReportUploadE2E.pdf("Lab document - order " + orderNo)));
        ui.pause(1000);
        ui.fill(page.locator("#lreDd"), about);
        s.must("Choose the file and enter the File Description", "Choose " + file + ", File Description " + about, "Both are shown", page.locator("#lreDf").inputValue().contains(file) && page.locator("#lreDd").inputValue().equals(about),
                page.locator("#lreDf").inputValue() + "; " + page.locator("#lreDd").inputValue() + " " + ui.toastNow());
        String[] server = {""};
        page.onResponse(r -> { if (r.url().contains("SaveFiles")) server[0] = "server: " + r.status() + " " + r.url().replaceFirst("^https?://[^/]+", ""); });
        ui.button("Add").click();
        for (int i = 0; i < 30 && documents().contains("No documents") && !server[0].matches("server: [45].*"); i++) ui.pause(500);
        ui.pause(1000);
        s.must("Click Add", "Click Add", "The document is in the Document List", documents().contains(file), documents() + " " + ui.toastNow() + " " + server[0]);
        String said = s.pressAndRead(ui.button("Save"));
        s.must("Click Save and verify the success message", "Click Save", "The document is saved", PurchaseUi.isSuccess(said), (said.isEmpty() ? "No message" : said) + "; server: " + s.serverSaid);
        s.check("The file is stored on the server", "Read the server's answer to the upload of Save", "The upload is answered without an error", !s.serverSaid.matches("(?s).*files/upload \\S*[^;]*error:.*"),
                s.serverSaid.replaceFirst("(?s)^.*?(\\d+ \\S*files/upload [^;]*).*$", "$1"));

        for (int i = 0; i < 24 && page.url().endsWith("/edit"); i++) ui.pause(500);   // Save goes back to the list by itself
        ui.pause(2500);
        String status = list(type, "Pending", orderNo) > 0 && find(samples) >= 0 ? "Pending" : "Completed";   // Edit is closed for Status All
        if (status.equals("Completed")) list(type, status, orderNo);
        int again = find(samples);
        s.must("Search the order again", type + ", Status " + status + ", Order No " + orderNo + ", Search", "The test is listed", again >= 0, first());
        s.check("The document is saved with the test", "Tick the test, Edit, read the Document List", file + " is listed", edit(again) && form().contains(file), documents());
        String[] parts = documents().split("LabDoc_");
        java.util.List<String> names = new java.util.ArrayList<>();
        for (int i = 1; i < parts.length; i++) names.add(parts[i].split("\\.pdf")[0]);
        s.check("Each document is listed once", "Read the Document List", "No document is listed twice", new java.util.HashSet<>(names).size() == names.size(), names.size() + " document(s), " + new java.util.HashSet<>(names).size() + " different; " + documents());
        addSummary("Document attached", "Order " + orderNo + ": " + file);
    }

    private String documents() { return form().replaceFirst("^.*?(Document List.*?)(Attach File.*)?$", "$1"); }

    /** Opens the list again and searches: last 15 days, this patient type and status, one order ("" = all). */
    private int list(String patientType, String status, String orderNo) {
        s.open(ROUTE);
        ui.pause(2500);   // the list loads by itself first
        ui.pickDate("lrFrom", InventorySteps.today().minusDays(14).format(InventorySteps.DAY));
        s.radio(patientType).click();
        page.locator("#lrSt").selectOption(new SelectOption().setLabel(status));
        if (!orderNo.isEmpty()) ui.fill(page.locator("#lrOn"), orderNo);
        s.clickSearch();
        for (int i = 0; i < 20 && !orderNo.isEmpty() && find(orderNo) != 0; i++) ui.pause(500);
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

    /** The order number of a row ("" when there is none). */
    private String orderNo(int index) {
        Matcher m = Pattern.compile("\\b40\\d{8}\\b").matcher(row(index));
        return m.find() ? m.group() : "";
    }
}
