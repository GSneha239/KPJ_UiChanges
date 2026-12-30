package com.kpj.tests.Ip;

import com.kpj.pages.newui.ReportConsolePage;
import com.kpj.pages.newui.ReportConsolePage.Shown;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Report &gt; Report Console &gt; Master Report &gt; "Admission - Admission Type" on the new UI. Same flow as section "admissiontype" of
 * the old Master_Report script: filter Location, Show Report, a CSV with records is downloaded. Read only. An empty report fails.
 */
public class MasterReportAdmissionTypeUiTest extends IpUiBase {

    private static final String GROUP = "Master Report", REPORT = "Admission - Admission Type";
    private static final List<String> HEADER = List.of("Admission Type ID", "Code", "Description", "Status");

    public MasterReportAdmissionTypeUiTest() { super("Report_MasterReport_AdmissionAdmissionType", "Report Console", "/reports/console"); }

    @Override
    protected String area() { return "Report"; }

    @Override
    protected String description() { return "Report > Report Console > " + GROUP + " > " + REPORT; }

    private static String got(Shown s) { return (s.fileName().isEmpty() ? "No file" : "File " + s.fileName()) + (s.messages().isEmpty() ? "" : "; message: " + s.messages()); }

    @Override
    protected void screen() {
        page.setViewportSize(1700, 1000);
        ReportConsolePage rc = new ReportConsolePage(page);
        List<String> all = rc.group(GROUP);
        check("Open the group", "Click " + GROUP, "Its reports are listed, with " + REPORT, all.size() + " report(s) listed" + (all.contains(REPORT) ? ", " + REPORT + " is one" : ""), all.contains(REPORT));
        List<String> found = rc.searchReports("Admission Type");
        check("Search reports", "Type \"Admission Type\"", "Only matching reports stay", String.join("; ", found), found.contains(REPORT) && found.size() < all.size());
        String chosen = rc.report(REPORT);
        List<String> filters = rc.filters();
        check("Pick the report", "Click " + REPORT, "It is selected and offers the Location filter", chosen + "; filters: " + filters, chosen.equals(REPORT) && filters.contains("Location"));

        rc.addFilter("Location");
        Shown s = rc.show(8);
        check("Show Report without a value", "Add the Location filter, leave it empty, Show Report", "\"Please add value\" is shown, no file", got(s), s.fileName().isEmpty() && s.messages().contains("Please add value"));

        List<String> locations = rc.openValues();
        check("List the locations", "Click Add value", "The Location popup lists the locations", locations.toString(), !locations.isEmpty());
        rc.chooseValue(0);
        String card = rc.filterCard();
        check("Choose the location", "Tick " + locations.get(0) + ", OK", "The filter shows the location", card, card.contains("1 / 1 with value") && card.contains(locations.get(0)));

        s = rc.show(120);
        check("Show Report", "Click Show Report", "A CSV named after the report is downloaded, no error message", got(s),
                s.fileName().matches("(?i).*admission\\W*_?type.*\\.csv") && !s.messages().matches("(?i).*(error|fail).*"));
        List<List<String>> rows = ReportConsolePage.csv(s.text());
        List<String> header = rows.isEmpty() ? List.of() : rows.get(0);
        check("Verify the columns", "Read the CSV's first line", String.join(", ", HEADER), header.isEmpty() ? "The file is empty" : String.join(", ", header), header.equals(HEADER));
        List<List<String>> records = rows.size() < 2 ? List.of() : rows.subList(1, rows.size());
        check("Verify the records", "Read the CSV's records", "At least one record", records.isEmpty() ? "The report is EMPTY" : records.size() + " record(s): "
                + String.join("; ", records.stream().limit(15).map(r -> String.join(" / ", r)).toList()), !records.isEmpty());
        if (records.isEmpty()) return;
        Set<String> codes = new HashSet<>();
        List<String> bad = records.stream().filter(r -> r.size() != HEADER.size() || r.stream().anyMatch(String::isEmpty) || !r.get(3).matches("(?i)active|inactive|deactive") || !codes.add(r.get(1))).map(r -> String.join(" / ", r)).toList();
        check("Verify each record", "Check every record", "ID, code, description and status are filled; no code is repeated", bad.isEmpty() ? "All " + records.size() + " are complete, codes are unique" : "Wrong: " + String.join("; ", bad), bad.isEmpty());

        rc.clear();
        card = rc.filterCard();
        check("Clear", "Click Clear", "The chosen location is removed", card, !card.contains(locations.get(0)));
        addSummary("Report", REPORT + ": " + records.size() + " record(s)");
    }
}
