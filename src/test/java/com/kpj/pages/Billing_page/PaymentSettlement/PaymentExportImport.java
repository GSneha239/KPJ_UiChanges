package com.kpj.pages.Billing_page.PaymentSettlement;

import com.kpj.pages.Billing_page.BillingPageScreen;
import com.microsoft.playwright.Download;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.FilePayload;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/** Billing &gt; Payment Export Import of the redesigned nHIS UI (heading "Payment export import"). */
public class PaymentExportImport extends BillingPageScreen {

    public static final String HEADER = "Payor Name,Date,Bank Transaction No,Receipt Amount,Invoice No,Total Bill Amount,Bill Balance Before Settlement,Amount to be settled,Paymode,Remark";
    private static final Pattern INVOICE = Pattern.compile("\"tranno\"\\s*:\\s*\"([^\"]*)\"");

    /** The one invoice whose payment may be sent; "" = none. */
    private String allowed = "";
    /** The bills in the last payment that this test stopped; -1 when Save sent nothing. */
    public int stoppedBills = -1;
    /** The name and the lines of the last exported file. */
    public String exportName = "";
    public List<String> exported = List.of();

    public PaymentExportImport(Page page) { super(page, "", "Payment Export Import", "/billing/payment-export-import"); }

    /** Save records real payments at once, without a question. The browser stops that request unless it holds only the allowed invoice. */
    public void guardPayments() {
        page.route("**/payment-export-import/save**", r -> {
            String body = String.valueOf(r.request().postData());
            Matcher m = INVOICE.matcher(body);
            int bills = 0, others = 0;
            while (m.find()) { bills++; if (!m.group(1).equals(allowed)) others++; }
            if (!allowed.isEmpty() && bills == 1 && others == 0) { System.out.println("PaymentExportImport: payment sent for " + allowed); r.resume(); return; }
            stoppedBills = bills;
            System.out.println("PaymentExportImport: a payment request with " + bills + " bill(s) was stopped");
            r.abort();
        });
    }

    public void allow(String invoice) { allowed = invoice; }

    public String payor(String name) { return option("pei-payor", name, "Receivable"); }

    public String paymode(String name) { return option("pei-paymode", name, "PayMode"); }

    /** Clicks Display and waits for the bills; the message shown, "" when none. */
    public String display() { return tapAndWait("Display", 3000); }

    /** The number of bills the screen says it shows, -1 when it does not say. */
    public int billCount() { return number("Bills (\\d+) row"); }

    public String cell(String column, String bill) { return inRow("[col-id='" + column + "']", bill).innerText(new Locator.InnerTextOptions().setTimeout(5000)).replaceAll("\\s+", " ").trim(); }

    public double amount(String column, String bill) {
        try { return Double.parseDouble(cell(column, bill).replace(",", "")); } catch (NumberFormatException e) { return -1; }
    }

    /** Clicks Export to Excel and reads the file; false when none was produced. */
    public boolean export() {
        begin();
        exported = List.of();
        exportName = "";
        try {
            Download file = page.waitForDownload(new Page.WaitForDownloadOptions().setTimeout(30000), () -> click(button("Export to Excel"), "Export to Excel"));
            exportName = file.suggestedFilename();
            exported = new String(Files.readAllBytes(file.path()), StandardCharsets.UTF_8).replace("\uFEFF", "").lines().filter(l -> !l.isBlank()).toList();
            return true;
        } catch (Exception e) { System.out.println("PaymentExportImport.export: " + e.getMessage()); problems.add("no file was downloaded"); return false; }
    }

    /** One line of the import file, in the order of {@link #HEADER}. */
    public static List<String> line(String payor, String date, String bankNo, String receipt, String invoice, String total, String balance, String settle, String paymode, String remark) {
        return List.of(payor, date, bankNo, receipt, invoice, total, balance, settle, paymode, remark);
    }

    public static String csv(String header, List<String> line) { return header + "\n" + "\"" + String.join("\",\"", line) + "\"\n"; }

    /** Chooses the file and clicks Import From Excel; the message shown, "" when none. */
    public String importFile(String name, byte[] content) {
        String type = name.endsWith(".csv") ? "text/csv" : "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
        page.locator("#pei-file").setInputFiles(new FilePayload(name, type, content));
        String said = tapAndWait("Import From Excel", 6000);
        page.waitForTimeout(500);
        page.evaluate("() => { const r = document.querySelector('main .ag-row'); if (r) r.scrollIntoView({ block: 'center' }); }"); // so that the picture of the step shows the imported bill
        page.waitForTimeout(400);
        return said;
    }

    public String importCsv(String name, String content) { return importFile(name + ".csv", content.getBytes(StandardCharsets.UTF_8)); }

    /** The same file as an Excel workbook with one sheet. */
    public static byte[] workbook(String header, List<String> line) {
        String ns = "http://schemas.openxmlformats.org/", rel = ns + "officeDocument/2006/relationships", main = ns + "spreadsheetml/2006/main", xml = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>";
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(out)) {
            put(zip, "[Content_Types].xml", xml + "<Types xmlns=\"" + ns + "package/2006/content-types\"><Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/><Default Extension=\"xml\" ContentType=\"application/xml\"/>"
                    + "<Override PartName=\"/xl/workbook.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml\"/><Override PartName=\"/xl/worksheets/sheet1.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/></Types>");
            put(zip, "_rels/.rels", xml + "<Relationships xmlns=\"" + ns + "package/2006/relationships\"><Relationship Id=\"rId1\" Type=\"" + rel + "/officeDocument\" Target=\"xl/workbook.xml\"/></Relationships>");
            put(zip, "xl/workbook.xml", xml + "<workbook xmlns=\"" + main + "\" xmlns:r=\"" + rel + "\"><sheets><sheet name=\"Sheet1\" sheetId=\"1\" r:id=\"rId1\"/></sheets></workbook>");
            put(zip, "xl/_rels/workbook.xml.rels", xml + "<Relationships xmlns=\"" + ns + "package/2006/relationships\"><Relationship Id=\"rId1\" Type=\"" + rel + "/worksheet\" Target=\"worksheets/sheet1.xml\"/></Relationships>");
            put(zip, "xl/worksheets/sheet1.xml", xml + "<worksheet xmlns=\"" + main + "\"><sheetData>" + row(1, List.of(header.split(","))) + row(2, line) + "</sheetData></worksheet>");
        } catch (IOException e) { throw new IllegalStateException(e); }
        return out.toByteArray();
    }

    private static String row(int n, List<String> values) {
        StringBuilder s = new StringBuilder("<row r=\"" + n + "\">");
        for (int i = 0; i < values.size(); i++) s.append("<c r=\"").append((char) ('A' + i)).append(n).append("\" t=\"inlineStr\"><is><t>").append(values.get(i).replace("&", "&amp;").replace("<", "&lt;")).append("</t></is></c>");
        return s.append("</row>").toString();
    }

    private static void put(ZipOutputStream zip, String name, String text) throws IOException {
        zip.putNextEntry(new ZipEntry(name));
        zip.write(text.getBytes(StandardCharsets.UTF_8));
        zip.closeEntry();
    }
}
