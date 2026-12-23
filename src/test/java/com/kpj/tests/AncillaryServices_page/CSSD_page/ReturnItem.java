package com.kpj.tests.AncillaryServices_page.CSSD_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.AncillaryServices_page.CSSD_page.CssdScreen;
import com.kpj.pages.LoginPage;
import com.kpj.pages.PdfReport;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Ancillary Services &gt; CSSD &gt; <b>Return Item</b>: New, the two stores, Get Issue, Search, one issue and its item, OK, Return Qty, Type of
 * Return, Remarks, Save, message, report. Options: -Drt.from= -Drt.to= -Drt.type= -Drt.qty=
 *
 * <p>Everything before Save only fills an unsaved form. <b>Save moves real stock</b> and runs only when the write steps are approved
 * (-Dcssd.allowWrites=true or CSSD_ALLOW_WRITES=true); otherwise it is NOT RUN.</p>
 */
public class ReturnItem extends DevHisBase {

    public ReturnItem() { super("AncillaryServices_CSSD_ReturnItem"); }

    public static void main(String[] args) {
        ReturnItem t = new ReturnItem();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    private static final DateTimeFormatter DMY = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private final boolean write = CssdScreen.writesApproved();
    private final List<String> attempted = new ArrayList<>();

    private static double num(String s) {
        try { return Double.parseDouble(String.valueOf(s).replace(",", "").trim()); } catch (Exception e) { return Double.NaN; }
    }

    @Override
    protected void body() {
        start("Return Item", "Ancillary Services > CSSD > Return Item");
        final String fromStore = System.getProperty("rt.from", "Pharmacy (Central)"), toStore = System.getProperty("rt.to", "Pharmacy Main Store");
        final String type = System.getProperty("rt.type", "By Mistake"), qty = System.getProperty("rt.qty", "1");

        com.kpj.pages.AncillaryServices_page.CSSD_page.CssdReturnItem rt = new com.kpj.pages.AncillaryServices_page.CSSD_page.CssdReturnItem(page);
        String why = rt.open();
        if (!check("Open Return Item", "Click Ancillary Services -> CSSD -> Return Item", "The Return Item list is shown", why.isEmpty(), why.isEmpty() ? "Opened " + rt.route() : why)) return;

        boolean opened = rt.openNew();
        if (!check("Click New", "Click New (opens the Return Item form)", "The Return Item form is shown", opened, opened ? "Form opened" : "Form did not open")) return;

        why = rt.pick("Return from store", fromStore);
        if (!check("Select From Store", "Select Return From Store \"" + fromStore + "\"", "The store is selected", why.isEmpty(), why.isEmpty() ? "Selected" : why)) return;
        why = rt.pick("Return to store", toStore);
        if (!check("Select To Store", "Select Return To Store \"" + toStore + "\"", "The store is selected", why.isEmpty(), why.isEmpty() ? "Selected" : why)) return;

        boolean dialog = rt.openDialog("Get issue");
        if (!check("Click Get Issue", "Click Get Issue", "The Issue Item Search dialog opens", dialog,
                dialog ? "Opened (From store " + rt.dialogBox("From store") + ", To store " + rt.dialogBox("To store") + ")" : "The dialog did not open")) return;

        List<Map<String, String>> issues = rt.dialogSearch();
        if (!check("Click Search", "In the Issue Item Search dialog click Search", "The issues are listed in Issue Item List", !issues.isEmpty(), issues.size() + " issue(s) listed")) return;

        int issue = -1, line = -1;
        List<Map<String, String>> batches = List.of();
        for (int i = 0; i < Math.min(issues.size(), 16) && line < 0; i++) {
            batches = rt.dialogSelectRow(i);
            if (i == 0) check("Click on one of the rows in Issue Item List", "Click one of the rows of Issue Item List", "The issue is selected", true,
                    "Clicked " + issues.get(0).get("transfernumber"));
            for (int j = 0; j < batches.size() && line < 0; j++) {
                String pending = batches.get(j).get("pendingreturnqty");
                if (pending == null || num(pending) >= 1) { issue = i; line = j; }
            }
        }
        if (!check("Verify the selected row appears in Selected Item", "Verify the items of the selected issue are listed (otherwise select another issue)",
                "Selected Item lists the item(s) of the selected issue", line >= 0,
                line >= 0 ? "Item batch list of " + issues.get(issue).get("transfernumber") + ": " + batches.get(line).get("name") : "No issue has a returnable item")) return;

        String item = batches.get(line).get("name");
        if (!check("Tick the checkbox to select it", "Tick the checkbox of the item", "The item is ticked", rt.dialogTick(line), item)) return;

        boolean added = rt.dialogOk();
        List<Map<String, String>> form = added ? rt.rows(0) : List.of();
        int row = -1;
        for (int i = 0; i < form.size(); i++) if (item.equals(form.get(i).get("name"))) row = i;
        if (!check("Click OK", "Click OK in the Issue Item Search dialog", "The dialog closes and the item is added to the form", row >= 0,
                row >= 0 ? "Item added to the unsaved form" : "The item was not added")) return;
        String totals = page.locator("main").innerText();
        if (totals.contains("NaN")) check("Return totals are numbers", "Click OK in the Issue Item Search dialog", "The dialog closes and the item is added to the form",
                false, "DEFECT: the form's Total / Disc amount show NaN after the item is added");

        String box = rt.enterReturnQuantity(row, qty);
        if (!check("Enter return quantity", "Enter Current Return Qty " + qty, "The quantity is accepted", num(box) == num(qty), "Current Return Qty \"" + box + "\"")) return;
        why = rt.pick("Type of return", type);
        if (!check("Select type of return", "Select Type Of Return \"" + type + "\"", "The type is selected", why.isEmpty(), why.isEmpty() ? "Selected" : why)) return;
        String remarks = "QA auto remarks - CSSD Return Item " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("ddMMyy HHmmss"));
        if (!check("Enter remarks", "Enter Remarks (" + remarks + ")", "The remarks are accepted", remarks.equals(rt.enterRemarks(remarks)), "Entered")) return;
        finish(rt, "The item is returned");
        if (!attempted.isEmpty()) addSummary("Calls aborted by the read-only guard", String.join(", ", attempted));
    }

    private void start(String title, String path) {
        meta("Ancillary Services - CSSD - " + title, path, write ? "&#9888; Moves REAL stock." : "Read-only run: the form is filled but Save is NOT RUN.");
        addSummary("Environment", BASE);
        addSummary("Write steps (Save)", write ? "RUN (approved)" : "NOT RUN");
        new LoginPage(page).login(BASE, USER, PASS);
        if (!write) CssdScreen.installReadOnlyGuard(ctx, attempted::add);
        step("Login", USER + " login", "Authenticated; Patient Dashboard", "Logged in", "PASS");
    }

    private boolean check(String name, String desc, String expected, boolean ok, String actual) {
        step(page, name, desc, expected, actual, ok ? "PASS" : "FAIL");
        return ok;
    }

    /** Save, the message and the report tab - or all three NOT RUN. */
    private void finish(com.kpj.pages.AncillaryServices_page.CSSD_page.CssdStockScreen s, String done) {
        if (!write) {
            step("Click Save", "Click Save", done, "NOT RUN - Save moves real stock", "NOT RUN");
            step("Verify success toast message", "Read the toast shown after Save", "A success toast appears", "NOT RUN - Save was not clicked", "NOT RUN");
            step("Verify report generated in another tab", "Check a report opened in another tab", "A non-blank report is generated", "NOT RUN - Save was not clicked", "NOT RUN");
            return;
        }
        int tabs = ctx.pages().size();
        String url = page.url();
        String message = s.save();
        step(page, "Click Save", "Click Save", done, "Save clicked", "PASS");
        String m = message.toLowerCase();
        check("Verify success toast message", "Read the toast shown after Save", "A success toast appears", m.contains("success") || m.contains("saved"),
                message.isEmpty() ? "No message appeared" : message);
        PdfReport.Result pdf = s.report(tabs, url, 20000);
        check("Verify report generated in another tab", "Check a report opened in another tab", "A non-blank report is generated",
                !pdf.url.isEmpty() && !pdf.blank, pdf.diagnostics);
    }
}
