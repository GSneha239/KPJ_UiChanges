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
 * Ancillary Services &gt; CSSD &gt; <b>Transfer</b> (menu "Issue To Store List"): search a one-year range, double-click a record, Print; New, stores,
 * Get Indent, Search, tick an indent, an item and its batch, OK, Current Transfer Qty, Save.
 *
 * <p>Everything before Save only fills an unsaved form. <b>Save creates a real store transfer</b> and runs only when the write steps are
 * approved (-Dcssd.allowWrites=true or CSSD_ALLOW_WRITES=true); otherwise it is NOT RUN. Stores: -DissuingStore= / -DrequestingStore=
 * (the redesigned dialog no longer swaps them, so the defaults are the direction that holds pending indents).</p>
 */
public class Transfer extends DevHisBase {

    public Transfer() { super("AncillaryServices_CSSD_Transfer"); }

    public static void main(String[] args) {
        Transfer t = new Transfer();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    private final List<String> attempted = new ArrayList<>();

    private static double num(String s) {
        try { return Double.parseDouble(String.valueOf(s).replace(",", "").trim()); } catch (Exception e) { return Double.NaN; }
    }

    @Override
    protected void body() {
        final boolean write = CssdScreen.writesApproved();
        meta("Ancillary Services - CSSD - Transfer", "Ancillary Services > CSSD > Transfer",
                write ? "&#9888; Creates a REAL store transfer." : "Read-only run: the form is filled but Save is NOT RUN.");
        addSummary("Environment", BASE);
        addSummary("Write steps (Save)", write ? "RUN (approved)" : "NOT RUN");

        final String issuing = System.getProperty("issuingStore", "Pharmacy Main Store");
        final String requesting = System.getProperty("requestingStore", "Pharmacy (Central)");

        new LoginPage(page).login(BASE, USER, PASS);
        if (!write) CssdScreen.installReadOnlyGuard(ctx, attempted::add);
        step("Login", USER + " login", "Authenticated; Patient Dashboard with the navigation menu", "Logged in", "PASS");

        com.kpj.pages.AncillaryServices_page.CSSD_page.Transfer xfer = new com.kpj.pages.AncillaryServices_page.CSSD_page.Transfer(page);

        String why = xfer.open();
        if (!check("Open CSSD Transfer screen", "Click Ancillary Services -> CSSD -> Issue To Store List", "The Transfer list screen is shown",
                why.isEmpty(), why.isEmpty() ? "Opened " + xfer.route() : why)) return;

        DateTimeFormatter dmy = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        String from = LocalDate.now().minusYears(1).format(dmy), to = LocalDate.now().format(dmy);
        String[] held = xfer.dates(from, to);
        List<Map<String, String>> list = xfer.searchList();
        check("List · Enter date range and Search", "Enter From Date " + from + " / To Date " + to + ", click Search", "Records in that range are displayed in the table",
                !list.isEmpty(), "Date boxes hold " + held[0] + " - " + held[1] + "; " + list.size() + " record(s) on the first page");

        if (!list.isEmpty()) {
            List<Map<String, String>> details = xfer.openFirstTransfer();
            boolean ok = !details.isEmpty() && xfer.printButton().isVisible();
            check("List · Double-click a record", "Double-click the first row", "An inline detail grid expands with a Print button", ok,
                    "Redesigned screen: the items appear in the \"Item details\" panel below the list (" + details.size() + " row(s)); Print is at the top of the screen");
            int tabs = ctx.pages().size();
            String url = page.url();
            xfer.print();
            PdfReport.Result report = PdfReport.capture(page, tabs, 15000);
            if (report.url.isEmpty()) report = PdfReport.captureCurrentTab(page, url, 3000);
            boolean printed = !report.url.isEmpty() && !report.blank && !xfer.signedOut();
            check("List · Click Print", "Click Print", "The report opens in a new tab", printed,
                    xfer.signedOut() ? "The application returned to the sign-in page after Print" : report.diagnostics);
            if (xfer.signedOut()) new LoginPage(page).login(BASE, USER, PASS);
            why = xfer.open();
            if (!why.isEmpty()) { check("Return to the Transfer list", "Open the screen again from the menu", "The Transfer list is shown", false, why); return; }
        }

        boolean formOpen = xfer.openNew();
        if (!check("Click New", "Click New", "The add-transfer form opens (Get Indent / Get Items visible)", formOpen, formOpen ? "Form opened" : "Form did not open")) return;

        why = xfer.pick("Issuing store", issuing);
        boolean alert = xfer.closeUrgentAlert();
        if (why.isEmpty()) why = xfer.pick("Requesting store", requesting);
        alert |= xfer.closeUrgentAlert();
        if (!check("Select Issuing Store and Requesting Store", "Select Issuing Store \"" + issuing + "\", Requesting Store \"" + requesting + "\"",
                "Both stores are selected (an 'Urgent Indent(s) Received' alert, if any, is dismissed)", why.isEmpty(),
                why.isEmpty() ? "Both selected" + (alert ? "; urgent indent alert closed" : "") : why)) return;

        boolean modal = xfer.openGetIndent();
        if (!check("Click Get Indent", "Click Get Indent", "The Item Search modal opens", modal, modal ? "The Item search dialog opened" : "The dialog did not open")) return;

        List<Map<String, String>> indents = xfer.searchIndents();
        if (!check("Click Search (in the popup)", "Click Search", "The Selected Item list shows matching indent(s)", !indents.isEmpty(),
                indents.size() + " indent(s) listed")) return;

        // walk the indents and their items until one has a batch
        String indent = "", item = "";
        List<Map<String, String>> items = List.of(), batches = List.of();
        boolean storeCleared = false;
        for (int i = 0; i < Math.min(3, indents.size()) && batches.isEmpty(); i++) {
            indent = indents.get(i).get("indentnumber");
            items = xfer.tickIndent(indent, true);
            if (!items.isEmpty() && !issuing.equals(xfer.dialogIssuingStore())) {
                storeCleared = true;
                xfer.pickDialogIssuingStore(issuing);
            }
            for (int j = 0; j < Math.min(5, items.size()) && batches.isEmpty(); j++) {
                item = items.get(j).get("name");
                batches = xfer.tickItem(item, true);
                if (batches.isEmpty()) xfer.tickItem(item, false);
            }
            if (batches.isEmpty()) xfer.tickIndent(indent, false);
        }
        if (!check("Selected Item · Select a record", "Tick a Selected Item (indent) row", "The record populates in Indent Item List", !items.isEmpty(),
                "Indent " + indent + ": " + items.size() + " item(s)")) return;
        check("Dialog keeps the Issuing Store after ticking the indent", "Tick a Selected Item (indent) row", "The record populates in Indent Item List",
                !storeCleared, storeCleared ? "DEFECT: ticking the indent cleared the dialog's Issuing store, so no batch can be loaded; the store was selected again to continue"
                        : "Issuing store kept");
        if (!check("Indent Item List · Select a record", "Tick a record in Indent Item List (walking to a different one if a given one leaves Item Batch List empty)",
                "The record populates in Item Batch List and Selected Item", !batches.isEmpty(),
                batches.isEmpty() ? "No item of the first indents listed a batch" : item + ": " + batches.size() + " batch(es)")) return;

        List<Map<String, String>> selected = xfer.useSelected(item);
        boolean closed = !selected.isEmpty() && xfer.clickOk();
        if (!check("Selected Item · Select the record and click OK", "Ensure the batch is selected in Selected Item, click OK",
                "The modal closes and the item is added to the main Transfer form", closed,
                closed ? "Dialog closed; batch " + selected.get(0).get("batchcode") : "The dialog did not close (Selected item rows: " + selected.size() + ")")) return;

        List<Map<String, String>> form = xfer.formItems();
        String qty = System.getProperty("transferQty", "1");
        double indentQty = form.isEmpty() ? Double.NaN : num(form.get(0).get("indentqty"));
        String typed = form.isEmpty() ? "" : xfer.enterTransferQty(item, qty);
        if (!check("Enter Current Transfer Qty", "Enter Current Transfer Qty = " + qty, "The quantity is entered on the item row, less than Indent Qty",
                num(typed) == num(qty) && !(num(qty) >= indentQty), "Current Transfer Qty \"" + typed + "\"; Indent Qty \"" + (form.isEmpty() ? "" : form.get(0).get("indentqty")) + "\"")) return;

        xfer.enterRemarks("QA auto remarks - CSSD Transfer " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("ddMMyy HHmmss")));
        addSummary("Issuing / Requesting Store", issuing + " / " + requesting);
        addSummary("Indent / Item / Qty", indent + " / " + item + " / " + qty);

        if (!write) {
            step("Click Save & success toast", "Click Save", "'... saved successfully' toast, then the report is generated",
                    "NOT RUN - Save creates a real store transfer", "NOT RUN");
        } else {
            int tabs = ctx.pages().size();
            String url = page.url();
            String message = xfer.save();
            PdfReport.Result report = PdfReport.capture(page, tabs, 15000);
            if (report.url.isEmpty()) report = PdfReport.captureCurrentTab(page, url, 5000);
            String m = message.toLowerCase();
            check("Click Save & success toast", "Click Save", "'... saved successfully' toast, then the report is generated",
                    (m.contains("success") || m.contains("saved")) && !report.blank && !report.url.isEmpty(), "Message: \"" + message + "\"; " + report.diagnostics);
        }
        if (!attempted.isEmpty()) addSummary("Calls aborted by the read-only guard", String.join(", ", attempted));
    }

    private boolean check(String name, String desc, String expected, boolean ok, String actual) {
        step(page, name, desc, expected, actual, ok ? "PASS" : "FAIL");
        return ok;
    }
}
