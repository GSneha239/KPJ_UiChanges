package com.kpj.pages.Billing_page;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.microsoft.playwright.Download;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Response;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipInputStream;

/** Billing &gt; Accounting Data of the redesigned nHIS UI (heading "Accounting data"). */
public class AccountingDataPage extends BillingPageScreen {

    /** One ledger line of the last search. */
    public record Line(String ledger, double debit, double credit, String number, String date, String type, String visit) {}

    /** The ledger lines of the last search, without the lines of dashes that separate the transactions. */
    public List<Line> lines = new ArrayList<>();
    /** The number of lines in the last Save that this test stopped; -1 when Save sent nothing. */
    public int stopped = -1;

    public AccountingDataPage(Page page) { super(page, "", "Accounting Data", "/billing/accounting-data"); }

    /** Save sends every listed line to the accounting records at once, without a question. The browser stops that request. */
    public void neverSave() {
        page.route("**/accounting-data/save**", r -> {
            stopped = String.valueOf(r.request().postData()).split("\"ledgername\"", -1).length - 1;
            System.out.println("AccountingDataPage: a Save with " + stopped + " line(s) was stopped");
            r.abort();
        });
    }

    public String dates(LocalDate from, LocalDate to) { return "From Date " + enterDate("acc-from", from, "From Date") + ", To Date " + enterDate("acc-to", to, "To Date"); }

    /** 0 = OPD, 1 = IPD, 2 = All. */
    public boolean patientType(int n) {
        page.locator("#acc-pt-" + n).click(new Locator.ClickOptions().setForce(true).setTimeout(8000));
        page.waitForTimeout(400);
        for (int i = 0; i < 3; i++) if (page.locator("#acc-pt-" + i).isChecked() != (i == n)) return false;
        return true;
    }

    /** Clicks Search and waits until the ledger lines have arrived; the message shown, "" when none. */
    public String searchLedger() {
        lines = new ArrayList<>();
        List<Response> answers = new ArrayList<>();
        java.util.function.Consumer<Response> listen = r -> { if (r.url().endsWith("/accounting-data/search")) answers.add(r); };
        page.onResponse(listen);
        try {
            if (!tap("Search")) return "";
            for (int i = 0; i < 240 && answers.isEmpty(); i++) {
                if (message().count() > 0) { keepMessage(); return lastToast; }
                page.waitForTimeout(250);
            }
            if (answers.isEmpty()) { problems.add("the search did not answer within 60 seconds"); return ""; }
            JsonElement all = JsonParser.parseString(answers.get(0).text());
            if (all.isJsonArray()) for (JsonElement e : all.getAsJsonArray()) {
                JsonObject o = e.getAsJsonObject();
                if (!text(o, "ledgername").matches("-{5,}")) lines.add(new Line(text(o, "ledgername"), amount(o, "debit"), amount(o, "credit"), text(o, "transno"), text(o, "transdate"), text(o, "transtype"), text(o, "visittype")));
            }
        } finally { page.offResponse(listen); }
        page.waitForTimeout(1500);
        if (message().count() > 0) keepMessage();
        waitLoaded(30);
        return lastToast;
    }

    private static String text(JsonObject o, String key) { return !o.has(key) || o.get(key).isJsonNull() ? "" : o.get(key).getAsString().trim(); }

    private static double amount(JsonObject o, String key) { return !o.has(key) || o.get(key).isJsonNull() ? 0 : o.get(key).getAsDouble(); }

    /** The number of records the list says it shows, -1 when it does not say. */
    public int records() { return number("Accounting Detail List ([\\d,]+) record"); }

    public void searchInList(String text) { fill("main input[placeholder='Search in list']", text); }

    public void filter(String heading, String text) { fill("main input[aria-label='" + heading + " Filter Input']", text); }

    private void fill(String css, String text) {
        begin();
        try { page.locator(css).first().fill(text, new Locator.FillOptions().setTimeout(8000)); } catch (Exception e) { problems.add("the search box could not be filled"); }
        page.waitForTimeout(1500);
    }

    /** Clicks a button that downloads a file; the text of the file, or null when none was produced. */
    public String fileText(String button) {
        begin();
        try {
            Download file = page.waitForDownload(new Page.WaitForDownloadOptions().setTimeout(60000), () -> click(button(button), button));
            byte[] all = Files.readAllBytes(file.path());
            if (all.length < 2 || all[0] != 'P' || all[1] != 'K') return new String(all, StandardCharsets.UTF_8);
            StringBuilder text = new StringBuilder(); // an Excel file is a zip of texts
            try (ZipInputStream zip = new ZipInputStream(Files.newInputStream(file.path()))) { while (zip.getNextEntry() != null) text.append(new String(zip.readAllBytes(), StandardCharsets.UTF_8)); }
            return text.toString();
        } catch (IOException | RuntimeException e) { System.out.println("AccountingDataPage.fileText " + button + ": " + e.getMessage()); problems.add("no file was downloaded"); return null; }
    }
}
