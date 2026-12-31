package com.kpj.tests.Investigation_page.Lab_page.HistoPathology_page;

import com.google.gson.JsonObject;

import java.util.List;

/** Search the histology orders, issue the blocks and slides of one test, and check that the issue is stored. */
public class IssueBlockAndSlide extends HistoFlow {

    private com.kpj.pages.Investigation_page.Lab_page.HistoPathology_page.IssueBlockAndSlide issue;

    public IssueBlockAndSlide() { super("Investigation_Lab_Issue Block And Slide"); }

    public static void main(String[] args) {
        IssueBlockAndSlide t = new IssueBlockAndSlide();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Investigation - Lab - Issue Block And Slide", "Investigation > Lab > Histopathology > Issue Block And Slide",
                "Search the histology orders, issue the blocks and slides of one test, and check that the issue is stored.");
        issue = new com.kpj.pages.Investigation_page.Lab_page.HistoPathology_page.IssueBlockAndSlide(page);
        if (!begin(issue)) return;
        asks("Issue without a test", "Issue", "Click Issue with no test selected", "A message asks to select a test", "select");
        patientSteps("ibMrn");
        String filter = issue.enterFilter();
        boolean answered = issue.searchOrders();
        JsonObject order = searchStep(filter, answered, "Select the order and the test, Issue, select Gross and Slide, OK, verify the message and verify entered data is stored");
        if (order != null) { exports("CSV", "Excel", "PDF"); issueOne(); }
        summary();
    }

    /** Takes the first order of our own patients that was not issued before. */
    private void issueOne() {
        for (JsonObject order : List.copyOf(issue.ownOrders())) {
            issue.closeWindow();
            if (issue.selectOrder(order) == 0 || !openIssue() || issue.issuedBefore()) continue;
            issue.closeWindow();
            issue.fresh();
            if (!orderStep(order)) return;
            if (!result("Open the Issue window", "Select the test in Test Details and click Issue", "The window Issue Block And Slide opens", openIssue(), "The window opened: " + issue.windowTitle(), "The window did not open.")) return;
            String entered = issue.fillIssue();
            if (!result("Enter the details", "Select Gross and Slide; Issue By is filled in by the screen", "All details are entered", issue.ok(), entered, "Not all details could be entered.")) return;
            int selected = issue.selectedBoxes();
            if (!saveStep("Issue", "OK")) return;
            issue.closeWindow();
            boolean open = issue.selectOrder(order) > 0 && openIssue();
            int now = open ? issue.selectedBoxes() : 0;
            issue.fresh();
            result("Verify entered data is stored", "Select the same order and test again and click Issue", "The blocks and slides are shown as issued", now == selected && issue.issuedBefore(), "Stored: " + now + " block(s) and slide(s) are issued",
                    !open ? "The window did not open again." : now + " of " + selected + " block(s) and slide(s) are shown as issued.");
            return;
        }
        issue.fresh();
        manual("Issue", "Select an order that was not issued before and click Issue", "The blocks and slides are issued", "Not tested: every listed order of our test patients was issued before, or its window does not open.");
    }

    private boolean openIssue() { return issue.selectTest() && issue.tap("Issue") && issue.windowOpens(); }
}
