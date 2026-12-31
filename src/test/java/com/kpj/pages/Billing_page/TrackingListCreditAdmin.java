package com.kpj.pages.Billing_page;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Response;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.ByteArrayInputStream;
import java.nio.file.Path;

/** Billing &gt; Tracking List For Credit Admin of the redesigned nHIS UI (heading "Tracking list for credit admin (self pay)"). */
public class TrackingListCreditAdmin extends BillingPageScreen {

    public static final String NEW = "Tracking for credit admin", TRACKED = "Tracking list";

    /** One bill of the last search; {@code person} is the number of the person who follows it up, 0 when nobody does. */
    public record Bill(String number, String mrn, String patient, String date, double total, double concession, double tax, double net, double self, double payor, double balance, long person) {}

    /** The two lists of the last search. */
    public List<Bill> bills = List.of(), tracked = List.of();
    /** What the last search asked for. */
    public String asked = "";
    /** The save requests that this test stopped, newest last. */
    public final List<String> stopped = new ArrayList<>();
    /** Saving is only let through while this is true: when the test checks what happens with missing details, it is false. */
    public boolean saving = false;

    public TrackingListCreditAdmin(Page page) { super(page, "", "Tracking List For Credit Admin", "/billing/credit-admin-tracking"); }

    /** Stops every save (follow-up, remark, letters) unless {@link #saving} is on. An e-mail is always stopped. */
    public void guard() {
        page.route("**/credit-admin-tracking/**", r -> {
            String url = r.request().url();
            if (r.request().method().equals("GET") || url.endsWith("/search") || (saving && url.endsWith("/save"))) { r.resume(); return; }
            stopped.add(String.valueOf(r.request().postData()));
            System.out.println("TrackingListCreditAdmin: stopped " + url + " " + r.request().postData());
            r.abort();
        });
    }

    /** Clicks Search and reads both lists; false when the search did not answer. */
    public boolean searchBills() {
        bills = List.of(); tracked = List.of(); asked = "";
        List<Response> answers = new ArrayList<>();
        java.util.function.Consumer<Response> listen = r -> { if (r.url().endsWith("/credit-admin-tracking/search")) answers.add(r); };
        page.onResponse(listen);
        try {
            if (!tap("Search")) return false;
            for (int i = 0; i < 120 && answers.isEmpty(); i++) page.waitForTimeout(250);
            if (answers.isEmpty()) { problems.add("the search did not answer within 30 seconds"); return false; }
            asked = answers.get(0).request().postData();
            JsonObject all = JsonParser.parseString(answers.get(0).text()).getAsJsonObject();
            bills = read(all, "bills");
            tracked = read(all, "tracking");
        } catch (RuntimeException e) { System.out.println("TrackingListCreditAdmin.searchBills: " + e.getMessage()); problems.add("the answer of the search could not be read"); return false; }
        finally { page.offResponse(listen); }
        waitLoaded(30);
        page.waitForTimeout(800);
        return true;
    }

    private static List<Bill> read(JsonObject all, String list) {
        List<Bill> found = new ArrayList<>();
        for (JsonElement e : all.getAsJsonArray(list)) {
            JsonObject o = e.getAsJsonObject();
            found.add(new Bill(text(o, "tranno"), text(o, "mrno"), text(o, "PatientFullInfo"), text(o, "date"), amount(o, "totalbillamount"), amount(o, "totalconcessionamount"), amount(o, "totaltaxamount"),
                    amount(o, "netbillamount"), amount(o, "selfamount"), amount(o, "nonselfamount"), amount(o, "balanceamountself"), (long) amount(o, "AssignToID")));
        }
        return found;
    }

    private static String text(JsonObject o, String key) { return !o.has(key) || o.get(key).isJsonNull() ? "" : o.get(key).getAsString().trim(); }

    private static double amount(JsonObject o, String key) { return text(o, key).isEmpty() ? 0 : o.get(key).getAsDouble(); }

    public int count(String tab) { return number(tab + " (\\d+)"); }

    /** Selects the first record of a bill on the open tab. */
    public boolean select(String bill) {
        Locator box = inRow("input[type=checkbox]", bill);
        try { if (!box.isChecked()) box.click(new Locator.ClickOptions().setTimeout(8000)); page.waitForTimeout(500); return box.isChecked(); }
        catch (Exception e) { problems.add("bill " + bill + " could not be selected"); return false; }
    }

    public int selected() { inRow("input[type=checkbox]", ""); return page.locator("main .ag-row input[type=checkbox]:checked").count(); }

    /** Selects the second record of the open tab. */
    public void selectSecond() { inRow("input[type=checkbox]", ""); page.locator("main .ag-row[row-index='1'] input[type=checkbox]").first().click(new Locator.ClickOptions().setTimeout(8000)); page.waitForTimeout(500); }

    /** The person in Follow-up assigned to of a bill. */
    public String person(String bill) {
        try { return String.valueOf(inRow("select", bill).evaluate("e => e.selectedOptions[0] ? e.selectedOptions[0].text : ''")).trim(); } catch (Exception e) { return ""; }
    }

    public String assign(String bill, String name) {
        try { inRow("select", bill).selectOption(new com.microsoft.playwright.options.SelectOption().setLabel(name)); page.waitForTimeout(400); } catch (Exception e) { problems.add(name + " is not in the list Follow-up assigned to"); }
        return person(bill);
    }

    /** Opens the Remark, Reminder letter or Demand letter window of a bill. */
    public boolean open(String title, String bill) {
        begin();
        if (!select(bill)) return false;
        click(rowButton(title, bill), title);
        for (int i = 0; i < 20 && windowText().isEmpty(); i++) page.waitForTimeout(250);
        page.waitForTimeout(600);
        return !windowText().isEmpty();
    }

    /** Writes in the open window: the remark, or the text of the letter. */
    public void write(String text) {
        begin();
        try {
            Locator remark = dialog().locator("#cat-remark");
            if (remark.count() > 0) { remark.fill(text); return; }
            dialog().locator("[contenteditable=true]").first().click();
            page.keyboard().press("Control+A");
            page.keyboard().type(text);
        } catch (Exception e) { problems.add("the text could not be entered"); }
    }

    public String written() {
        Locator remark = dialog().locator("#cat-remark");
        return (remark.count() > 0 ? remark.inputValue() : dialog().locator("[contenteditable=true]").first().innerText()).trim();
    }

    /** Clicks Save in the window without waiting for a message that may not come; the message shown, or "". */
    public String saveEmpty() {
        begin();
        for (int i = 0; i < 40 && message().count() > 0; i++) page.waitForTimeout(250);
        click(dialogButton("Save"), "Save");
        for (int i = 0; i < 12; i++) { if (message().count() > 0) { keepMessage(); break; } page.waitForTimeout(250); }
        return lastToast;
    }

    public boolean windowTab(String name) {
        try { dialog().locator("button").filter(new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*" + name + "\\s*\\d*\\s*$"))).first().click(); page.waitForTimeout(1000); return true; } catch (Exception e) { problems.add(name + " could not be opened"); return false; }
    }

    public String mrn(String value) { page.locator("#cat-mrn").fill(value); return value; }

    /** Empties Assign to or Assign by. */
    public void clear(String id) {
        Locator x = page.locator("p-select").filter(new Locator.FilterOptions().setHas(page.locator("#" + id))).locator(".p-select-clear-icon");
        if (x.count() > 0) { x.first().click(); page.waitForTimeout(400); }
    }

    /** Clicks Export to Excel; the records of the file, or null when no file was produced. */
    public List<List<String>> export() {
        begin();
        try {
            byte[] file = Files.readAllBytes(page.waitForDownload(new Page.WaitForDownloadOptions().setTimeout(40000), () -> click(button("Export to Excel"), "Export to Excel")).path());
            String sheet = "", shared = "";
            try (ZipInputStream zip = new ZipInputStream(new java.io.ByteArrayInputStream(file))) {
                for (ZipEntry e; (e = zip.getNextEntry()) != null; ) {
                    if (e.getName().endsWith("sheet1.xml")) sheet = new String(zip.readAllBytes(), StandardCharsets.UTF_8);
                    if (e.getName().endsWith("sharedStrings.xml")) shared = new String(zip.readAllBytes(), StandardCharsets.UTF_8);
                }
            }
            List<String> texts = new ArrayList<>();
            for (Matcher m = Pattern.compile("(?s)<si>(.*?)</si>").matcher(shared); m.find(); ) texts.add(plain(m.group(1)));
            List<List<String>> rows = new ArrayList<>();
            for (Matcher r = Pattern.compile("(?s)<row[^>]*>(.*?)</row>").matcher(sheet); r.find(); ) {
                List<String> row = new ArrayList<>();
                for (Matcher c = Pattern.compile("(?s)<c([^>]*?)(?:/>|>(.*?)</c>)").matcher(r.group(1)); c.find(); ) {
                    String value = c.group(2) == null ? "" : plain(c.group(2));
                    row.add(c.group(1).contains("t=\"s\"") && !value.isEmpty() ? texts.get(Integer.parseInt(value)) : value);
                }
                rows.add(row);
            }
            return rows;
        } catch (Exception e) { System.out.println("TrackingListCreditAdmin.export: " + e.getMessage()); problems.add("no readable file was downloaded"); return null; }
    }

    private static String plain(String xml) { return xml.replaceAll("<[^>]*>", "").replace("&lt;", "<").replace("&gt;", ">").replace("&amp;", "&").trim(); }

    /** Clicks Patient help desk of a bill; the text of the new tab, "" when none opened. */
    public String helpDesk(String bill) {
        begin();
        if (!select(bill)) return "";
        Locator button = inRow("button:has-text('Patient help desk')", bill);
        Page tab = null;
        try {
            tab = page.context().waitForPage(new com.microsoft.playwright.BrowserContext.WaitForPageOptions().setTimeout(15000), button::click);
            tab.locator("text=/Name :/").first().waitFor(new Locator.WaitForOptions().setTimeout(20000));
            toastPng = tab.screenshot();
            return tab.locator("main").last().innerText().replaceAll("\\s+", " ").trim();
        } catch (Exception e) { System.out.println("helpDesk: " + e.getMessage()); problems.add("the page of the patient did not open"); return ""; }
        finally { if (tab != null) tab.close(); page.bringToFront(); }
    }

    /** The first worksheet as rows of cell texts (blank rows left out). Throws when the file is not a readable .xlsx. */
    public static List<List<String>> readXlsx(Path file) throws Exception {
        byte[] shared = null, sheet = null;
        try (ZipInputStream zip = new ZipInputStream(Files.newInputStream(file))) {
            for (ZipEntry e = zip.getNextEntry(); e != null; e = zip.getNextEntry()) {
                if (e.getName().equals("xl/sharedStrings.xml")) shared = zip.readAllBytes();
                else if (e.getName().equals("xl/worksheets/sheet1.xml")) sheet = zip.readAllBytes();
            }
        }
        if (sheet == null) throw new IllegalStateException("not an Excel workbook: it has no first worksheet");
        DocumentBuilderFactory f = DocumentBuilderFactory.newInstance();
        f.setNamespaceAware(true);
        f.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        List<String> strings = new ArrayList<>();
        if (shared != null) {
            NodeList items = f.newDocumentBuilder().parse(new ByteArrayInputStream(shared)).getElementsByTagNameNS("*", "si");
            for (int i = 0; i < items.getLength(); i++) strings.add(textOf((Element) items.item(i)));
        }
        List<List<String>> rows = new ArrayList<>();
        NodeList rowNodes = f.newDocumentBuilder().parse(new ByteArrayInputStream(sheet)).getElementsByTagNameNS("*", "row");
        for (int i = 0; i < rowNodes.getLength(); i++) {
            List<String> row = new ArrayList<>();
            NodeList cells = ((Element) rowNodes.item(i)).getElementsByTagNameNS("*", "c");
            for (int k = 0; k < cells.getLength(); k++) {
                Element c = (Element) cells.item(k);
                int column = columnOf(c.getAttribute("r"), row.size());
                while (row.size() < column) row.add("");
                String type = c.getAttribute("t");
                NodeList v = c.getElementsByTagNameNS("*", "v");
                String value = "inlineStr".equals(type) ? textOf(c) : v.getLength() == 0 ? "" : v.item(0).getTextContent();
                if ("s".equals(type) && !value.isEmpty()) value = strings.get(Integer.parseInt(value.trim()));
                row.add(value.trim());
            }
            if (row.stream().anyMatch(s -> !s.isEmpty())) rows.add(row);
        }
        return rows;
    }

    private static String textOf(Element e) {
        StringBuilder b = new StringBuilder();
        NodeList t = e.getElementsByTagNameNS("*", "t");
        for (int i = 0; i < t.getLength(); i++) {
            Node n = t.item(i);
            b.append(n.getTextContent());
        }
        return b.toString();
    }

    private static int columnOf(String ref, int fallback) {
        int c = 0, i = 0;
        while (i < ref.length() && Character.isLetter(ref.charAt(i))) c = c * 26 + (Character.toUpperCase(ref.charAt(i++)) - 'A' + 1);
        return c == 0 ? fallback : c - 1;
    }
}
