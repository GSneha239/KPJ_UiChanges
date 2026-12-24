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
 * Ancillary Services &gt; CSSD &gt; <b>Receive Return Item</b>: New, date one month back, Received From / To, one waiting return, Received Quantity,
 * Remarks, Save, message, report. Options: -Drr.from= -Drr.to= -Drr.months= -Drr.qty=
 *
 * <p>Everything before Save only fills an unsaved form. <b>Save moves real stock</b> and runs only when the write steps are approved
 * (-Dcssd.allowWrites=true or CSSD_ALLOW_WRITES=true); otherwise it is NOT RUN.</p>
 */
public class ReceiveReturnItem extends DevHisBase {

    public ReceiveReturnItem() { super("AncillaryServices_CSSD_ReceiveReturnItem"); }

    public static void main(String[] args) {
        ReceiveReturnItem t = new ReceiveReturnItem();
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
        start("Receive Return Item", "Ancillary Services > CSSD > Receive Return Item");
        final LocalDate target = LocalDate.now().minusMonths(Integer.getInteger("rr.months", 1));
        final String fromStore = System.getProperty("rr.from", "Pharmacy Main Store"), toStore = System.getProperty("rr.to", "Pharmacy (Central)");
        final String override = System.getProperty("rr.qty", "");

        com.kpj.pages.AncillaryServices_page.CSSD_page.CssdReceiveReturnItem rr = new com.kpj.pages.AncillaryServices_page.CSSD_page.CssdReceiveReturnItem(page);
        String why = rr.open();
        if (!check("Open Receive Return Item", "Click Ancillary Services -> CSSD -> Receive Return Item", "The Receive Return Item list is shown",
                why.isEmpty(), why.isEmpty() ? "Opened " + rr.route() : why)) return;

        boolean opened = rr.openNew();
        if (!check("Click New", "Click New", "The Receive Return Item form is shown", opened, opened ? "Form opened" : "Form did not open")) return;

        String held = rr.date("Return from date", target.format(DMY));
        if (!check("Enter received date", "Enter a Received Date at least one month before the current date (" + target.format(DMY) + ")", "The date is entered",
                held.equals(target.format(DMY)), "The redesigned form has a Return from date; it holds \"" + held + "\"")) return;

        why = rr.pick("Received from store", fromStore);
        if (!check("Select Received From", "Select Received From \"" + fromStore + "\"", "The store is selected", why.isEmpty(), why.isEmpty() ? "Selected" : why)) return;
        why = rr.pick("Received to store", toStore);
        List<Map<String, String>> returns = why.isEmpty() ? rr.search() : List.of();
        if (!check("Select Received To", "Select Received To \"" + toStore + "\"", "The store is selected and the returns waiting to be received are listed",
                why.isEmpty() && !returns.isEmpty(), why.isEmpty() ? "Selected; Search clicked (the redesigned form does not search by itself); " + returns.size() + " return(s)" : why)) return;

        int row = -1;
        List<Map<String, String>> items = List.of();
        for (int i = 0; i < Math.min(returns.size(), 8) && row < 0; i++) {
            items = rr.selectRow(i);
            boolean usable = !items.isEmpty();
            for (Map<String, String> it : items) usable &= num(it.get("pendingtransitqty")) > 0;
            if (usable) row = i;
        }
        if (!check("Click on one of the rows (Return Number column)", "Click the Return Number of one of the returns in the grid", "The return is selected and its items are listed below",
                row >= 0, row >= 0 ? returns.get(row).get("returnnumber") + ": " + items.size() + " item(s)" : "No return with a quantity in transit on each item")) return;

        List<String> entered = new ArrayList<>();
        boolean ok = true;
        for (int i = 0; i < items.size(); i++) {
            double pending = num(items.get(i).get("pendingtransitqty"));
            String qty = !override.isEmpty() ? override : pending == Math.rint(pending) ? String.valueOf((long) pending) : String.valueOf(pending);
            String box = rr.enterQuantity(i, qty);
            entered.add(items.get(i).get("name") + " = " + box);
            ok &= num(box) == num(qty);
        }
        if (!check("Enter received quantity", "Enter the Received Quantity of each item", "The quantity is accepted", ok, entered.toString())) return;

        String remarks = "QA auto remarks - CSSD Receive Return Item " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("ddMMyy HHmmss"));
        if (!check("Enter remarks", "Enter Remarks (" + remarks + ")", "The remarks are accepted", remarks.equals(rr.enterRemarks(remarks)), "Entered")) return;
        finish(rr, "The return is received");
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
