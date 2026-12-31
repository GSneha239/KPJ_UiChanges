package com.kpj.tests.Investigation_page.Radiology_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.newui.InventorySteps;
import com.kpj.pages.newui.PurchaseUi;
import com.microsoft.playwright.Locator;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Investigation &gt; Radiology &gt; <b>Radiology Report Delivery</b> (/investigation/radiology/report-delivery).
 *
 * <ol>
 *   <li>Patient Type All, Delivery Status Not Delivered.</li>
 *   <li>MRN through the Patient Search popup, Search.</li>
 *   <li>From / To date (two months), Search, the reports are listed.</li>
 *   <li>Tick a report, Delivered, Save, success message.</li>
 *   <li>The report is listed under Delivered and no longer under Not Delivered.</li>
 * </ol>
 *
 * <p>Pin the patient with {@code -Dmrn=}. When this patient has no undelivered report, the reports of all patients of the last year are used;
 * when there is none at all, the delivery is SKIPPED and the Delivered list is checked.</p>
 *
 * <p>&#9888; Each run marks A REAL REPORT as delivered. It cannot be undone on this screen, so every run needs a finalized, undelivered report.</p>
 */
public class RadiologyReportDelivery extends DevHisBase {

    static { InventorySteps.useServerClock(); }

    private static final String ROUTE = "/investigation/radiology/report-delivery";

    private InventorySteps s;
    private PurchaseUi ui;
    private String testsJson = "", asked = "";

    public RadiologyReportDelivery() { super("Investigation_RadiologyReportDelivery"); }

    public static void main(String[] args) {
        RadiologyReportDelivery t = new RadiologyReportDelivery();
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
        meta("Investigation - Radiology - Radiology Report Delivery", "Investigation > Radiology > Radiology Report Delivery (" + ROUTE + ")",
                "&#9888; Marks A REAL radiology report as delivered.");
        page.onResponse(r -> {
            try { if (r.url().endsWith("/delivery/tests")) { asked = String.valueOf(r.request().postData()); testsJson = r.status() + " " + r.text(); } } catch (Exception ignore) { }
        });
        String mrn = System.getProperty("mrn", "1100339760");   // "Datin (DTN) Test_App"
        s.start("Radiology Report Delivery", ROUTE);

        choose("Select the OPD/IPD filter", "Patient Type", "All");
        choose("Select the report status filter", "Delivery Status", "Not Delivered");
        String patient = pickPatient(mrn);
        s.must("Enter MRN through the Patient Search popup", "Search Patient, MRN " + mrn + ", Search, Select", "The MRN and the patient are shown on the screen",
                page.locator("#rrMrn").inputValue().equals(mrn) && patient.contains(mrn), "MRN box: " + page.locator("#rrMrn").inputValue() + "; " + patient);
        search();
        s.check("Click Search", "Click Search (today)", "The list is searched for this MRN", testsJson.startsWith("200") && asked.contains(mrn), testsJson.split(" ")[0] + "; " + cards() + "; " + ui.toastNow());
        s.dates("rrFrom", "rrTo", 2);
        int found = search();

        String owner = "MRN " + mrn;
        if (found == 0) {   // delivered already: any other undelivered report of the last year
            page.locator("#rrMrn").fill("");
            s.dates("rrFrom", "rrTo", 12);
            found = search();
            owner = "all patients, last year";
        }
        if (found == 0) {
            s.skipped("Deliver a report", "Search Not Delivered for MRN " + mrn + " and for all patients of the last year", "An undelivered report is listed",
                    "No finalized, undelivered radiology report exists: " + cards() + " " + ui.toastNow());
            choose("Select Delivered", "Delivery Status", "Delivered");
            s.check("The delivered reports are listed", "Delivery Status Delivered, Search", "The delivered reports are listed", search() > 0, cards() + "; " + row());
            return;
        }
        s.must("Click Search again and verify records exist in Test", "Search with the dates (" + owner + ")", "At least one report is listed", !orderNo(row()).isEmpty(), cards() + "; first: " + row());

        // ---- deliver
        String orderNo = orderNo(row());
        page.locator("main ag-grid-angular").last().locator(".ag-row[row-index='0'] input[type=checkbox]").first().click();
        ui.pause(800);
        String count = PurchaseUi.clean(page.locator("main").innerText());
        s.must("Tick one record", "Tick order " + orderNo, "1 test(s) selected", count.contains("1 test(s) selected"), count.replaceFirst("^.*?(\\d+ test\\(s\\) selected).*$", "$1"));
        ui.button("Delivered").click();
        for (int i = 0; i < 16 && !s.dialogOpen(); i++) ui.pause(500);
        Locator by = page.locator("#rrBy");
        String deliveredBy = s.dialogOpen() && by.count() > 0 ? String.valueOf(by.evaluate("e => e.selectedIndex < 0 ? '' : e.options[e.selectedIndex].text.trim()")) : "";
        s.must("Click Delivered", "Click Delivered", "The popup opens with Delivered By filled", !deliveredBy.isEmpty() && !deliveredBy.contains("Select"), s.dialogOpen() ? "Delivered By: " + deliveredBy : "No popup " + ui.toastNow());
        String said = s.pressAndRead(s.dialogButton("Save"));
        s.must("Click Save and verify the success message", "Click Save", "A success message is shown", PurchaseUi.isSuccess(said) || said.toLowerCase().matches("(?s).*deliver.*") && !said.toLowerCase().matches("(?s).*(error|fail|not |please).*"),
                (said.isEmpty() ? "No message" : said) + "; server: " + s.serverSaid);

        // ---- the delivered report
        search();
        s.check("The report leaves the Not Delivered list", "Delivery Status Not Delivered, Search", "Order " + orderNo + " is not listed", testsJson.startsWith("200") && !testsJson.contains(orderNo), cards());
        choose("Select Delivered", "Delivery Status", "Delivered");
        search();
        s.check("The report is listed as Delivered", "Delivery Status Delivered, Search", "Order " + orderNo + " is listed", testsJson.contains(orderNo), cards() + "; " + row());
        addSummary("Delivered", "Order " + orderNo + " (" + owner + "), by " + deliveredBy);
    }

    private void choose(String name, String group, String caption) {
        boolean clicked = ui.option(group, caption);
        ui.pause(400);
        boolean on = Boolean.TRUE.equals(page.evaluate("([g, c]) => { const l = [...document.querySelectorAll('main [aria-label=\"' + g + '\"] label')].find(x => x.innerText.trim() === c); return !!l && l.querySelector('input').checked; }",
                java.util.List.of(group, caption)));
        s.must(name, group + " " + caption, caption + " is selected", on, clicked + "; selected: " + on);
    }

    /** Search Patient popup: MRN, Search, Select; returns the patient line of the screen. */
    private String pickPatient(String mrn) {
        page.locator("main button[aria-label='Search Patient']").click();
        page.locator("#ps-mrn").waitFor(new Locator.WaitForOptions().setTimeout(20000));
        ui.pause(800);
        page.locator("#ps-mrn").fill(mrn);
        s.dialogButton("Search").click();
        Locator select = s.dialog().locator("button[aria-label='Select " + mrn + "'], button:has-text('Select " + mrn + "')").first();
        select.waitFor(new Locator.WaitForOptions().setTimeout(30000));
        select.click();
        for (int i = 0; i < 20 && s.dialogOpen(); i++) ui.pause(500);
        ui.pause(1000);
        Locator line = page.locator("main .banner");
        return line.count() > 0 ? PurchaseUi.clean(line.first().innerText()) : "";
    }

    /** Clicks Search and returns the number of tests. */
    private int search() {
        testsJson = "";
        ui.button("Search").click();
        for (int i = 0; i < 80 && testsJson.isEmpty(); i++) ui.pause(500);
        ui.pause(2000);
        Matcher m = Pattern.compile("\\bTests (\\d+)").matcher(cards());
        return m.find() ? Integer.parseInt(m.group(1)) : 0;
    }

    private String cards() { return PurchaseUi.clean(page.locator("main .stats").first().innerText()); }

    private String row() { return PurchaseUi.clean(String.join(" ", page.locator("main ag-grid-angular").last().locator(".ag-row[row-index='0'] .ag-cell").allInnerTexts())); }

    private static String orderNo(String row) {
        Matcher m = Pattern.compile("\\bRD\\d+\\b").matcher(row);
        return m.find() ? m.group() : "";
    }
}
