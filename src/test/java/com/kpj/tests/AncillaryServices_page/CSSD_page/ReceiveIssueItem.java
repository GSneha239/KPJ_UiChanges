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
 * Ancillary Services &gt; CSSD &gt; <b>Receive Issue Item</b>: list Search and Print; New, Transfer From Date one month back, the two stores,
 * Search, one waiting transfer, Current Received Qty, Remarks, Save, message, report. Options: -Dri.from= -Dri.to= -Dri.months=
 *
 * <p>Everything before Save only fills an unsaved form. <b>Save moves real stock</b> and runs only when the write steps are approved
 * (-Dcssd.allowWrites=true or CSSD_ALLOW_WRITES=true); otherwise it is NOT RUN.</p>
 */
public class ReceiveIssueItem extends DevHisBase {

    public ReceiveIssueItem() { super("AncillaryServices_CSSD_ReceiveIssueItem"); }

    public static void main(String[] args) {
        ReceiveIssueItem t = new ReceiveIssueItem();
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
        start("Receive Issue Item", "Ancillary Services > CSSD > Receive Issue Item");
        final LocalDate today = LocalDate.now(), target = today.minusMonths(Integer.getInteger("ri.months", 1));
        final String fromStore = System.getProperty("ri.from", "Pharmacy Main Store"), toStore = System.getProperty("ri.to", "CSSD");

        com.kpj.pages.AncillaryServices_page.CSSD_page.ReceiveIssueItem ri = new com.kpj.pages.AncillaryServices_page.CSSD_page.ReceiveIssueItem(page);
        String why = ri.open();
        if (!check("Open Receive Issue Item", "Click Ancillary Services -> CSSD -> Receive Issue Item", "The Receive Issue Item list is shown",
                why.isEmpty(), why.isEmpty() ? "Opened " + ri.route() : why)) return;

        ri.date("From date", target.format(DMY));
        List<Map<String, String>> received = ri.search();
        check("List: Search", "On the list screen, click Search", "The transfers already received are listed", !received.isEmpty(),
                received.size() + " record(s) from " + target.format(DMY));

        int printRow = -1;
        for (int i = 0; i < Math.min(received.size(), 8) && printRow < 0; i++) if (!ri.selectRow(i).isEmpty()) printRow = i;
        if (printRow < 0) {
            check("List: Print", "Select a received row and click Print", "A non-blank report of the received transfer is generated", false, "No row with items to print");
        } else {
            int tabs = ctx.pages().size();
            String url = page.url();
            ri.print();
            PdfReport.Result pdf = ri.report(tabs, url, 20000);
            check("List: Print", "Select a received row and click Print", "A non-blank report of the received transfer is generated",
                    !pdf.url.isEmpty() && !pdf.blank && !ri.signedOut(), ri.signedOut() ? "The application returned to the sign-in page after Print" : pdf.diagnostics);
            if (ri.signedOut()) new LoginPage(page).login(BASE, USER, PASS);
            why = ri.open();
            if (!why.isEmpty()) { check("Return to the list", "Open the screen again from the menu", "The list is shown", false, why); return; }
        }

        boolean opened = ri.openNew();
        if (!check("Click New", "Click New", "The Receive Issue Item form is shown", opened, opened ? "Form opened" : "Form did not open")) return;

        String held = ri.date("Transfer from date", target.format(DMY));
        if (!check("Enter received date", "Enter a Transfer From Date at least one month before the current date (" + target.format(DMY) + ")", "The date is entered",
                held.equals(target.format(DMY)), "Transfer from date holds \"" + held + "\"")) return;

        // the redesigned form requires both stores before Search
        why = ri.pick("Transferred from store", fromStore);
        if (!check("Select Transferred From", "Select Transferred From \"" + fromStore + "\"", "The store is selected", why.isEmpty(),
                why.isEmpty() ? "Selected (the redesigned form needs it before Search)" : why)) return;
        why = ri.pick("Received to store", toStore);
        if (!check("Select Received To", "Select Received To \"" + toStore + "\"", "The store is selected", why.isEmpty(),
                why.isEmpty() ? "Selected (the redesigned form needs it before Search)" : why)) return;

        List<Map<String, String>> transfers = ri.search();
        if (!check("Click Search", "Click Search", "The transfers waiting to be received are listed", !transfers.isEmpty(), transfers.size() + " transfer(s)")) return;

        int row = -1;
        List<Map<String, String>> items = List.of();
        for (int i = 0; i < Math.min(transfers.size(), 8) && row < 0; i++) {
            items = ri.selectRow(i);
            for (Map<String, String> it : items) if (num(it.get("pendingtransitqty")) >= 1) row = i;
        }
        if (!check("Click on one of the rows to select it", "Select one of the transfers in the grid", "The transfer is selected and its items are listed below",
                row >= 0, row >= 0 ? transfers.get(row).get("transfernumber") + ": " + items.size() + " item(s)" : "No transfer with a pending item")) return;

        List<String> entered = new ArrayList<>();
        boolean ok = true;
        for (int i = 0; i < items.size(); i++) {
            double pending = num(items.get(i).get("pendingtransitqty"));
            if (!(pending >= 1)) continue;
            String qty = pending == Math.rint(pending) ? String.valueOf((long) pending) : String.valueOf(pending);
            String box = ri.enterQuantity(i, qty);
            entered.add(items.get(i).get("name") + " = " + box);
            ok &= num(box) == pending;
        }
        if (!check("Enter Current Received Qty", "Enter the Current Received Qty of every item still pending", "The quantities are accepted", ok && !entered.isEmpty(),
                entered.toString())) return;

        String remarks = "QA auto remarks - CSSD Receive Issue Item " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("ddMMyy HHmmss"));
        if (!check("Enter remarks", "Enter Remarks (" + remarks + ")", "The remarks are accepted", remarks.equals(ri.enterRemarks(remarks)), "Entered")) return;
        finish(ri, "The transfer is received");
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
