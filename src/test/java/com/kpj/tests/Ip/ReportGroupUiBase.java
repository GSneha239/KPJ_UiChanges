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
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * One group of Report &gt; Report Console on the new UI, the flow of the old report tests: pick each report, fill its date
 * and mandatory filters, Show Report, check the report. Read only. "No Data Available" passes (user rule
 * 2026-12-30); an error, a blank report or no report fails.
 * Options: -Dfr.only=name,name with _ for spaces (default: all of the test's reports), -Dfr.from, -Dfr.to (dd/MM/yyyy).
 */
abstract class ReportGroupUiBase extends IpUiBase {

    private static final String NO_DATA = "No Data Available";
    private static final String TO = System.getProperty("fr.to", LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));

    /** Reports whose printed heading words the menu name slightly differently; any other difference fails. */
    private static final Map<String, String> HEADING = Map.of("IPD New & Follow Up Patient Count Report", "IPD New & Follow Up Report", "New-Old Patient Count Age Wise", "Patient Count Age-Wise Report",
            "GRN Items Details", "GRN Items Detail Report", "GRN Return Summary", "GRN Return Report Summary", "GRN Return Details", "GRN Return Report Detail",
            "Item Sales/Issue by consultant", "Item Sales/Issue Report by Consultant", "Near To Expiry", "Expiry Items List",
            "National Antibiotic Non-ICU", "National Antibiotic Usage Surveillance Report on Adult Patients (Except for ICU)",
            "National Antibiotic Usage ICU", "National Antibiotic Usage Surveillance Report on Adult Patients (ICU)");

    private final String group, from;
    private final List<String> reports;

    /** The group as the console names it; no reports named = every report the group lists. */
    protected ReportGroupUiBase(String id, String group, List<String> reports, String from) {
        super(id, "Report Console", "/reports/console");
        this.group = group;
        this.reports = reports;
        this.from = System.getProperty("fr.from", from);
    }

    @Override
    protected String area() { return "Report"; }

    @Override
    protected String description() { return "Report > Report Console > " + group; }

    @Override
    protected void screen() {
        page.setViewportSize(1700, 1000);
        if (System.getProperty("ip.debug") != null) page.context().onResponse(r -> {
            if (r.status() < 400) return;
            String body;
            try { body = r.text(); } catch (Exception gone) { body = "(no body)"; }
            System.out.println("HTTP " + r.status() + " " + r.request().method() + " " + r.url().replaceAll("\\?.*", "") + " " + body.substring(0, Math.min(600, body.length())));
        });
        ReportConsolePage rc = new ReportConsolePage(page);
        String only = System.getProperty("fr.only", "");
        List<String> all = rc.group(group);
        if (Boolean.getBoolean("fr.list")) { all.forEach(n -> System.out.println("LISTED " + n)); return; }
        List<String> wanted = only.isBlank() ? (reports.isEmpty() ? all : reports) : Arrays.stream(only.split(",")).map(x -> x.replace('_', ' ').trim()).toList();
        check("Open the group", "Click " + group, "Its reports are listed", all.size() + " report(s) listed; tested here: " + String.join(", ", wanted.stream().filter(all::contains).toList()), !all.isEmpty());
        for (String r : wanted) {
            if (all.contains(r)) {
                section(r, () -> report(rc, r));
                if (r.equals("Invoice Summary")) section(r + " - all doctors", () -> allDoctors(rc, r));
                continue;
            }
            check(r + " - Pick the report", "Look for " + r + " in the " + group + " list", "It is listed", "NOT in the list of " + all.size() + " reports; closest: " + String.join(", ", rc.searchReports(r.split(" ")[0])), false);
            rc.searchReports("");
            addSummary(r, "Not listed for this login");
        }
        addSummary("Dates", from + " - " + TO + " (a report with one date uses " + TO + ")");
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

    /** Letters only, with Payer = Payor, so "All Payer Combine" matches "All Payor Combine"; Turn Around Time = TAT. */
    private static String same(String t) { return t.toLowerCase().replace("payer", "payor").replaceAll("[^a-z]", "").replace("turnaroundtime", "tat"); }

    /** The value wanted for a filter; empty takes the first entry. */
    private static String prefer(String report, String filter) {
        if (filter.equals("User") || filter.equals("Submitted By")) return USER;
        if (filter.equals("Patient")) return System.getProperty("fr.mrn", "PRN-01-1340454");       // Sarah Test
        if (report.equals("Invoice Summary") && filter.equals("Doctor")) return "Doctor/Doctor 1;Doctor 11;Doctor 100;Doctor 111;Demo Doctor";
        if (report.equals("Invoice Summary") && filter.equals("Nationality")) return "Malaysia (MYS);";
        if (filter.equals("Cluster")) return "*";
        if (filter.equals("Store")) return "Pharmacy Main Store";
        return "";
    }

    /** Doctor and Nationality are mandatory, so "every doctor" means ticking the app's own Select box. */
    private void allDoctors(ReportConsolePage rc, String name) {
        rc.report(name);
        page.waitForTimeout(2500);
        for (String f : List.of("From Date_To Date", "Receivable", "Doctor", "Nationality")) rc.fill(f, from, TO, f.equals("Doctor") ? "Doctor/*" : f.equals("Nationality") ? "*" : "");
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
        DateTimeFormatter day = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        boolean ahead = name.equals("Near To Expiry");       // its popup takes only today up to three months ahead and blanks any other date
        String from = ahead ? LocalDate.now().format(day) : this.from, to = ahead ? LocalDate.now().plusMonths(3).format(day) : TO;
        String[] chosen = {""};
        Response parameters = page.waitForResponse(r -> r.url().endsWith("/parameters"), () -> chosen[0] = rc.report(name));
        List<String> must = mandatory(parameters), filters = rc.filters();
        check(name + " - Pick the report", "Click " + name, "It is selected and offers its filters", chosen[0] + "; filters: " + filters + "; mandatory: " + must, chosen[0].equals(name) && !filters.isEmpty() && filters.containsAll(must));

        List<String> want = new ArrayList<>(must);
        if (want.stream().noneMatch(f -> f.contains("Date"))) filters.stream().filter(f -> f.contains("Date")).findFirst().ifPresent(f -> want.add(0, f));
        if (want.isEmpty()) want.add(filters.get(0));       // no mandatory filter and no date: still give it one
        List<String> got = new ArrayList<>();
        boolean filled = true;
        for (String f : want) {
            String v = rc.fill(f, from, to, prefer(name, f));
            got.add(f + " = " + (v.isEmpty() ? "NO VALUE" : v.length() > 90 ? v.substring(0, 90) + "..." : v));
            filled &= !v.isEmpty() && !v.contains("No value") && (!f.contains("Date") || v.contains(to));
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
            step(tab, name + " - Title and date", "Read the first page", "It is headed \"" + name + "\" with the date " + to, paper.substring(0, Math.min(330, paper.length())),
                    same(paper).contains(same(HEADING.getOrDefault(name, name).replaceAll("(?i) reports?$", ""))) && paper.contains(to) && !paper.contains("{@") && !paper.contains("undefined") ? "PASS" : "FAIL");
            if (System.getProperty("ip.debug") != null) System.out.println("PAPER " + name + ": " + paper.substring(0, Math.min(Integer.getInteger("fr.chars", 1200), paper.length())));
            int amounts = 0;
            for (Matcher x = Pattern.compile("(?<![\\d.])-?\\d[\\d,]*\\.\\d\\d\\b").matcher(paper); x.find(); ) amounts++;
            int patients = 0;                    // a census has no amounts, only MRNs
            for (Matcher x = Pattern.compile("\\b(PRN-\\d\\d-\\d+|1\\d{8} ?\\d)\\b").matcher(paper); amounts == 0 && x.find(); ) patients++;
            int lines = 0;                       // some lists have neither, only numbered lines after the headings
            for (int at = paper.indexOf("No."); amounts + patients == 0 && at >= 0 && (at = paper.indexOf(" " + (lines + 1) + " ", at)) >= 0; ) lines++;
            int counts = 0;                      // a count table: rows of whole numbers, or two numbers and an item code
            for (Matcher x = Pattern.compile("(?<!\\S)\\d[\\d,]*(?:(?: \\d[\\d,]*){4,}| \\d[\\d,]* [A-Z]{2,}\\d{6,})(?!\\S)").matcher(paper); amounts + patients == 0 && x.find(); ) counts++;
            step(tab, name + " - Records", "Read the first page's records", "It lists records", amounts > 0 ? amounts + " amount(s) on the first page" : patients > 0 ? patients + " MRN(s) on the first page" : counts > lines ? counts + " row(s) of counts on the first page" : lines + " numbered line(s) on the first page", amounts + patients + lines + counts > 0 ? "PASS" : "FAIL");
            if (name.equals("New-Old Patient Count Age Wise")) ageTotals(tab, name, paper);
            addSummary(name, pages + " page(s), " + seconds + " s");
        } finally {
            for (Page p : new ArrayList<>(page.context().pages())) if (p != page) p.close();
            page.bringToFront();
            rc.clear();
        }
    }

    /** Each age group's four counts must add up to its Total. */
    private void ageTotals(Page tab, String name, String paper) {
        List<String> wrong = new ArrayList<>();
        int rows = 0;
        for (Matcher m = Pattern.compile("(Child|Adolescent|Adult|Senior \\w+|Total) ([\\d,]+) ([\\d,]+) ([\\d,]+) ([\\d,]+) ([\\d,]+)").matcher(paper); m.find(); rows++) {
            int sum = 0;
            for (int i = 2; i <= 5; i++) sum += Integer.parseInt(m.group(i).replace(",", ""));
            if (sum != Integer.parseInt(m.group(6).replace(",", ""))) wrong.add(m.group(1) + " adds up to " + sum + " but shows " + m.group(6));
        }
        step(tab, name + " - Totals", "Add up the four counts of each row", "Every row adds up to its Total", wrong.isEmpty() ? rows + " row(s) add up" : String.join("; ", wrong), rows > 0 && wrong.isEmpty() ? "PASS" : "FAIL");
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
        check(name + " - Title and date", "Read the first lines", "It is headed \"" + name + "\" with " + from + " and " + TO, top, same(top).contains(same(name)) && top.contains(from) && top.contains(TO));
        // the file can hold several tables; each has its own heading line starting "Sr No"
        List<List<String>> heads = rows.stream().filter(r -> r.get(0).equals("Sr No")).toList();
        long records = rows.stream().filter(r -> !heads.isEmpty() && r.size() == heads.get(0).size() && r.get(0).matches("\\d+")).count();
        check(name + " - Records", "Count the numbered lines", "At least one record under the headings", records + " record(s) in " + heads.size() + " table(s); " + (heads.isEmpty() ? "no headings" : heads.get(0).size() + " columns: " + String.join(", ", heads.get(0))), records > 0);
        addSummary(name, "CSV, " + records + " record(s)");
    }
}
