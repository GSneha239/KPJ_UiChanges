package com.kpj.tests.Ip;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.kpj.pages.newui.ReportConsolePage;
import com.kpj.pages.newui.ReportConsolePage.Viewer;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Response;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Report &gt; Report Console &gt; Financial Report on the new UI, the flow of the old FinancialReportsTest: pick the report, fill its date
 * and mandatory filters, Show Report, check the report. Read only. "No Data Available" passes (user rule
 * 2026-12-30); an error, a blank report or no report fails.
 * Options: -Dfr.batch=1 to 7 (which reports; each batch has its own HTML report), -Dfr.only=name,name with _ for spaces (default: the whole batch), -Dfr.from, -Dfr.to (dd/MM/yyyy).
 */
public class FinancialReportsUiTest extends IpUiBase {

    private static final String GROUP = "Financial Report", NO_DATA = "No Data Available";
    private static final List<String> FIRST_FIVE = List.of("Ageing Details All Payor Combine", "Ageing Summary All Payor Combine", "Allocation Report", "AR Ageing Details", "AR Ageing Summary");
    private static final List<String> NEXT_EIGHT = List.of("Authorized User Discount Analysis Report", "Batching Report", "Bill Status Report", "Bill Submission Tracking Report", "Bill vs E-Bill Submission",
            "Cancellation Report", "Cash Desk User Summary", "CCWD Recovery Report");
    private static final List<String> NEXT_ELEVEN = List.of("Collection Report for Payor (Ageing)", "Corporate Sales Report", "Credit Note Debit Note Report", "Credit Note Report", "Daily Collection Report - Consolidated",
            "Daily Collection Report - User", "Debit Note Report", "Deposit Allocation Report", "Discharge TAT for a Period", "Doctor Charge Detail", "Doctor Charge Summary");
    private static final List<String> FOURTH = List.of("Doctor Fee Details", "Doctor Fee Summary", "Doctor Revenue Detail", "Doctor Revenue Summary", "Drug Revenue Analysis", "E-Bill Output Submission Audit Trail",
            "E-Bill Submission Summary Report", "Financial Year-Wise: Doctor Revenue vs Discount", "Group-Sub Group Details", "Group-Sub Group Summary", "Individual Invoice Outstanding Report");
    private static final List<String> FIFTH = List.of("Insurance Topup Report", "Invoice Summary", "Maximum Limit Monitoring Report", "Outstanding Deposit", "Outstanding Doctor Payment", "P/L reports",
            "Patient Census Report", "Patient Ledger Report", "Pending Batching Report", "Periodic Planned Admission Cashless Status Report", "PM Care Report");
    private static final List<String> SIXTH = List.of("Profit Margin Report", "Refund Report", "Report for Estimates vs Actual", "Revenue Breakdown Analysis", "Revenue Performance by Category",
            "Revenue Performance by Week", "Self Outstanding Report", "Selfpay Worklist Report", "Statement Of Account", "Top Up Selfpay Report", "Unallocated Deposit Report");
    private static final List<String> LAST_THREE = List.of("AUC Report", "Unbilled Report - Detail", "Unbilled Report - Summary");
    private static final List<List<String>> BATCHES = List.of(FIRST_FIVE, NEXT_EIGHT, NEXT_ELEVEN, FOURTH, FIFTH, SIXTH, LAST_THREE);
    private static final int BATCH = Integer.getInteger("fr.batch", 1);
    private static final String FROM = System.getProperty("fr.from", "01/06/2026");
    private static final String TO = System.getProperty("fr.to", LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));

    public FinancialReportsUiTest() { super("Report_FinancialReport" + (BATCH == 1 ? "" : "_" + BATCH), "Report Console", "/reports/console"); }

    @Override
    protected String area() { return "Report"; }

    @Override
    protected String description() { return "Report > Report Console > " + GROUP; }

    @Override
    protected void screen() {
        page.setViewportSize(1700, 1000);
        ReportConsolePage rc = new ReportConsolePage(page);
        String only = System.getProperty("fr.only", "");
        List<String> wanted = only.isBlank() ? BATCHES.get(BATCH - 1) : Arrays.stream(only.split(",")).map(x -> x.replace('_', ' ').trim()).toList();
        List<String> all = rc.group(GROUP);
        check("Open the group", "Click " + GROUP, "Its reports are listed", all.size() + " report(s) listed; tested here: " + String.join(", ", wanted.stream().filter(all::contains).toList()), !all.isEmpty());
        for (String r : wanted) {
            if (all.contains(r)) {
                section(r, () -> report(rc, r));
                if (r.equals("Invoice Summary")) section(r + " - all doctors", () -> allDoctors(rc, r));
                continue;
            }
            check(r + " - Pick the report", "Look for " + r + " in the " + GROUP + " list", "It is listed", "NOT in the list of " + all.size() + " reports; closest: " + String.join(", ", rc.searchReports(r.split(" ")[0])), false);
            rc.searchReports("");
            addSummary(r, "Not listed for this login");
        }
        addSummary("Dates", FROM + " - " + TO + " (a report with one date uses " + TO + ")");
    }

    /** The names of the mandatory filters, by the order the server gives them (the screen renames Debtor to Payor). */
    private static List<String> mandatory(Response parameters) {
        List<String> out = new ArrayList<>();
        for (JsonElement e : JsonParser.parseString(parameters.text()).getAsJsonArray()) {
            JsonObject o = e.getAsJsonObject();
            if (o.get("isCompulsory").getAsBoolean()) out.add(o.get("name").getAsString().replace("Debtor", "Payor"));
        }
        return out;
    }

    /** Letters only, with Payer = Payor, so "All Payer Combine" matches "All Payor Combine". */
    private static String same(String t) { return t.toLowerCase().replace("payer", "payor").replaceAll("[^a-z]", ""); }

    /** The value wanted for a filter; empty takes the first entry. */
    private static String prefer(String report, String filter) {
        if (filter.equals("User")) return USER;
        if (filter.equals("Patient")) return System.getProperty("fr.mrn", "PRN-01-1340454");       // Sarah Test
        if (report.equals("Invoice Summary") && filter.equals("Doctor")) return "Doctor/Doctor 1;Doctor 11;Doctor 100;Doctor 111;Demo Doctor";
        if (report.equals("Invoice Summary") && filter.equals("Nationality")) return "Malaysia (MYS);";
        return "";
    }

    /** Doctor and Nationality are mandatory, so "every doctor" means ticking the app's own Select box. */
    private void allDoctors(ReportConsolePage rc, String name) {
        rc.report(name);
        page.waitForTimeout(2500);
        for (String f : List.of("From Date_To Date", "Receivable", "Doctor", "Nationality")) rc.fill(f, FROM, TO, f.equals("Doctor") ? "Doctor/*" : f.equals("Nationality") ? "*" : "");
        Viewer v = rc.showInViewer(60);
        try {
            String text = "";
            for (int i = 0; v.tab() != null && i < 60 && !text.contains(NO_DATA) && !text.contains("Too Large") && !text.matches(".*\\b[1-9]\\d* pages? .*Page of [1-9].*"); i++) {
                v.tab().waitForTimeout(1000);
                try { text = v.tab().locator("body").innerText().replaceAll("\\s+", " "); } catch (Exception loading) { /* still loading */ }
            }
            step(v.tab() == null ? page : v.tab(), name + " - Show Report for every doctor", "Tick Select (all) in Doctor and in Nationality, then Show Report", "The report opens, or says \"" + NO_DATA + "\"",
                    v.tab() == null ? "No tab; message: " + v.messages() : "The tab shows: " + text.substring(0, Math.min(200, text.length())), text.contains(NO_DATA) || text.contains("Page of") && !text.contains("Page of 0") ? "PASS" : "FAIL");
        } finally {
            for (Page p : new ArrayList<>(page.context().pages())) if (p != page) p.close();
            page.bringToFront();
            rc.clear();
        }
    }

    private void report(ReportConsolePage rc, String name) {
        String[] chosen = {""};
        Response parameters = page.waitForResponse(r -> r.url().endsWith("/parameters"), () -> chosen[0] = rc.report(name));
        List<String> must = mandatory(parameters), filters = rc.filters();
        check(name + " - Pick the report", "Click " + name, "It is selected and offers its filters", chosen[0] + "; filters: " + filters + "; mandatory: " + must, chosen[0].equals(name) && !filters.isEmpty() && filters.containsAll(must));

        List<String> want = new ArrayList<>(must);
        if (want.stream().noneMatch(f -> f.contains("Date"))) filters.stream().filter(f -> f.contains("Date")).findFirst().ifPresent(f -> want.add(0, f));
        List<String> got = new ArrayList<>();
        boolean filled = true;
        for (String f : want) {
            String v = rc.fill(f, FROM, TO, prefer(name, f));
            got.add(f + " = " + (v.isEmpty() ? "NO VALUE" : v.length() > 90 ? v.substring(0, 90) + "..." : v));
            filled &= !v.isEmpty() && !v.contains("No value") && (!f.contains("Date") || v.contains(TO));
        }
        check(name + " - Fill the filters", "Add " + String.join(", ", want) + " with a value", "Every filter shows its value", String.join("; ", got), filled);

        long start = System.currentTimeMillis();
        Viewer v = rc.showInViewer(120);
        try {
            if (v.file() != null) { csv(name, v); return; }
            if (v.tab() == null) {
                check(name + " - Show Report", "Click Show Report", "The report opens in another tab", v.messages().isEmpty() ? "No tab and no message" : "No tab; message: " + v.messages(), false);
                return;
            }
            Page tab = v.tab();
            String text = "";
            // "Page of 0" is shown while the data loads
            for (int i = 0; i < 150 && !text.contains(NO_DATA) && !text.endsWith(" Retry") && !text.contains("Too Large") && !text.matches(".*\\b[1-9]\\d* pages? .*Page of [1-9].*"); i++) {
                tab.waitForTimeout(1000);
                try { text = tab.locator("body").innerText().replaceAll("\\s+", " "); } catch (Exception loading) { /* still loading */ }
            }
            long seconds = (System.currentTimeMillis() - start) / 1000;
            Matcher m = Pattern.compile("(\\d+) pages? ").matcher(text);
            int pages = m.find() ? Integer.parseInt(m.group(1)) : 0;
            int bar = text.indexOf("Excel");
            String paper = bar < 0 ? "" : text.substring(bar + 5).trim();
            if (text.contains(NO_DATA)) {        // user rule 2026-12-30: this is a pass
                step(tab, name + " - Show Report", "Click Show Report", "The report opens in another tab with records, or says \"" + NO_DATA + "\"", "Opened; it says \"" + NO_DATA + "\" for " + String.join("; ", got), "PASS");
                addSummary(name, NO_DATA);
                return;
            }
            step(tab, name + " - Show Report", "Click Show Report", "The report opens in another tab without an error", pages + " page(s) after " + seconds + " s" + (v.messages().isEmpty() ? "" : "; message: " + v.messages())
                    + (paper.isEmpty() || pages == 0 ? "; the tab shows: " + (paper.isEmpty() ? text : paper).substring(0, Math.min(300, (paper.isEmpty() ? text : paper).length())) : ""), pages > 0 && !paper.isEmpty() ? "PASS" : "FAIL");
            if (pages == 0) {                    // an error page: nothing further to read
                addSummary(name, "ERROR: " + paper.substring(0, Math.min(150, paper.length())));
                return;
            }
            // the closing word "Report" may be missing on the page; any other difference, or an unfilled placeholder such as {@header}, fails
            step(tab, name + " - Title and date", "Read the first page", "It is headed \"" + name + "\" with the date " + TO, paper.substring(0, Math.min(330, paper.length())),
                    same(paper).contains(same(name.replaceAll("(?i) reports?$", ""))) && paper.contains(TO) && !paper.contains("{@") ? "PASS" : "FAIL");
            if (System.getProperty("ip.debug") != null) System.out.println("PAPER " + name + ": " + paper.substring(0, Math.min(Integer.getInteger("fr.chars", 1200), paper.length())));
            int amounts = 0;
            for (Matcher x = Pattern.compile("(?<![\\d.])-?\\d[\\d,]*\\.\\d\\d\\b").matcher(paper); x.find(); ) amounts++;
            int patients = 0;                    // a census has no amounts, only MRNs
            for (Matcher x = Pattern.compile("\\b(PRN-\\d\\d-\\d+|1\\d{9})\\b").matcher(paper); amounts == 0 && x.find(); ) patients++;
            step(tab, name + " - Records", "Read the first page's records", "It lists records with amounts or patients", amounts > 0 ? amounts + " amount(s) on the first page" : patients + " MRN(s) on the first page", amounts + patients > 0 ? "PASS" : "FAIL");
            addSummary(name, pages + " page(s), " + seconds + " s");
        } finally {
            for (Page p : new ArrayList<>(page.context().pages())) if (p != page) p.close();
            page.bringToFront();
            rc.clear();
        }
    }

    /** A report marked CSV is downloaded instead of opened; only its headings and row count are written down. */
    private void csv(String name, Viewer v) {
        List<List<String>> rows = ReportConsolePage.csv(v.file().text());
        check(name + " - Show Report", "Click Show Report", "A CSV file is downloaded without an error", "File " + v.file().fileName() + (v.messages().isEmpty() ? "" : "; message: " + v.messages()), v.file().fileName().toLowerCase().endsWith(".csv") && !rows.isEmpty());
        page.waitForTimeout(1500);
        String question = dialogText();
        closeDialog();        // answers No
        check(name + " - Print question", "Answer No to the question after the download", "The app asks whether to print, and No closes it", question.isEmpty() ? "No question" : question, question.contains("print it now") && dialog().count() == 0);
        if (rows.isEmpty()) return;
        String top = rows.stream().limit(5).map(r -> String.join(" ", r).replaceAll("[=\"]", "")).collect(java.util.stream.Collectors.joining(" | "));
        check(name + " - Title and date", "Read the first lines", "It is headed \"" + name + "\" with " + FROM + " and " + TO, top, same(top).contains(same(name)) && top.contains(FROM) && top.contains(TO));
        // the file can hold several tables; each has its own heading line starting "Sr No"
        List<List<String>> heads = rows.stream().filter(r -> r.get(0).equals("Sr No")).toList();
        long records = rows.stream().filter(r -> !heads.isEmpty() && r.size() == heads.get(0).size() && r.get(0).matches("\\d+")).count();
        check(name + " - Records", "Count the numbered lines", "At least one record under the headings", records + " record(s) in " + heads.size() + " table(s); " + (heads.isEmpty() ? "no headings" : heads.get(0).size() + " columns: " + String.join(", ", heads.get(0))), records > 0);
        addSummary(name, "CSV, " + records + " record(s)");
    }
}
