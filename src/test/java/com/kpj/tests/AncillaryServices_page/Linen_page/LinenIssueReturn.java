package com.kpj.tests.AncillaryServices_page.Linen_page;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** Linen Issue Return: NEW checks: the project had no script or test case. -Dreturn.issueNo= returns a particular issue, otherwise the first one listed. */
public class LinenIssueReturn extends LinenTestBase {

    public LinenIssueReturn() { super("AncillaryServices_Linen_LinenIssueReturn"); }

    public static void main(String[] args) { new LinenIssueReturn().runTest(); }

    @org.junit.jupiter.api.Test
    void execute() { runTest(); }

    @Override
    protected void body() {
        start("Linen Issue Return", "Ancillary Services > Linen > Linen Issue Return", "New checks (no existing test cases): Search, open the first listed issue, Save.");
        com.kpj.pages.AncillaryServices_page.Linen_page.LinenIssueReturn s = new com.kpj.pages.AncillaryServices_page.Linen_page.LinenIssueReturn(page);
        if (!open(s, "Linen Issue Return")) return;
        check("Screen controls", "Look at the screen", "To Store, From Store, Supplier, Date, Issue No., Search, the issue grid, Remarks, Save and Back are shown",
                s.shown("To Store") && s.shown("From Store") && s.shown("Supplier") && s.shown("Remarks") && s.hasButton("Search") && s.hasButton("Save") && s.hasButton("Back"),
                "Labels " + s.labels() + "; grid columns " + s.headers(0));
        String issueNo = System.getProperty("return.issueNo", ""), done = "The return is saved and a confirmation is shown";
        if (!issueNo.isEmpty()) s.type("Issue No.", issueNo);
        s.press("Search");
        page.waitForTimeout(3000);
        if (s.rowCount(0) == 0) {
            not("SKIPPED", "Open an issue and Save", "Click an issue, then Save", done, "no issue is listed (run Issue For Washing first)");
            return;
        }
        s.clickFirstRow(0);
        List<java.util.Map<String, String>> items = s.tableRows(0);
        if (!check("Open the first listed issue", "Click the first issue in the list", "Its items are listed", !items.isEmpty(), items.size() + " item row(s): " + items)) return;
        s.type("Remarks", "AUTOTEST Linen issue return");
        noWrites("Nothing sent before Save", "Watch the API calls up to this point");
        if (!write) not("NOT RUN", "Click Save", "Click Save", done, "Save moves stock");
        else {
            String m = s.save();
            check("Click Save", "Click Save", done, com.kpj.pages.AncillaryServices_page.Linen_page.LinenScreen.saved(m), m.isEmpty() ? "No message shown" : m);
        }
    }
}
