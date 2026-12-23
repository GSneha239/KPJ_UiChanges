package com.kpj.tests.AncillaryServices_page.CSSD_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.AncillaryServices_page.CSSD_page.CssdScreen;
import com.kpj.pages.LoginPage;
import com.kpj.pages.PdfReport;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Ancillary Services &gt; CSSD &gt; <b>Store Indent</b>: <b>Manual Indent</b> (stores, Get Items, the item with the most available stock that can be
 * indented with a quantity of 1, Unit Quantity, Remarks, Save, message, indent number, report) and <b>Auto Indent</b> (stores, Search, one row,
 * Unit Quantity, Remarks, Save Indent, message, report).
 *
 * <p>Everything before Save only fills an unsaved form. <b>Each Save creates a real Store Indent</b> and runs only when the write steps are
 * approved (-Dcssd.allowWrites=true or CSSD_ALLOW_WRITES=true); otherwise it is reported NOT RUN.</p>
 *
 * <p>Options: {@code -Dsi.only=manual|auto}, {@code -Dsi.requesting=}, {@code -Dsi.issuing=}, {@code -Dsi.dialogStore=}, {@code -Dsi.firstCode=},
 * {@code -Dsi.qty=}.</p>
 */
public class StoreIndent extends DevHisBase {

    public StoreIndent() { super("AncillaryServices_CSSD_StoreIndent"); }

    public static void main(String[] args) {
        StoreIndent t = new StoreIndent();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    private final String requesting = System.getProperty("si.requesting", "Pharmacy (Central)");
    private final String issuing = System.getProperty("si.issuing", "Pharmacy Main Store");
    private final String qty = System.getProperty("si.qty", "1");
    private final boolean write = CssdScreen.writesApproved();
    private final List<String> attempted = new ArrayList<>();

    private static double num(String s) {
        try { return Double.parseDouble(String.valueOf(s).replace(",", "").trim()); } catch (Exception e) { return Double.NaN; }
    }

    @Override
    protected void body() {
        meta("Ancillary Services - CSSD - Store Indent", "Ancillary Services > CSSD > Store Indent",
                write ? "&#9888; Creates REAL Store Indents (one manual, one auto)." : "Read-only run: both forms are filled but Save is NOT RUN.");
        addSummary("Environment", BASE);
        addSummary("Write steps (Save)", write ? "RUN (approved)" : "NOT RUN");

        final String only = System.getProperty("si.only", "").toLowerCase();

        new LoginPage(page).login(BASE, USER, PASS);
        if (!write) CssdScreen.installReadOnlyGuard(ctx, attempted::add);
        step("Login", USER + " login", "Authenticated; Patient Dashboard", "Logged in", "PASS");

        com.kpj.pages.AncillaryServices_page.CSSD_page.CssdStoreIndent si = new com.kpj.pages.AncillaryServices_page.CSSD_page.CssdStoreIndent(page);

        String why = si.open();
        if (!check("Open Store Indent", "Click Ancillary Services -> CSSD -> Store Indent", "The Store Indent screen is shown",
                why.isEmpty(), why.isEmpty() ? "Opened " + si.route() : why)) return;

        if (!"auto".equals(only)) manualIndent(si);
        if (!"manual".equals(only)) autoIndent(si);
        if (!attempted.isEmpty()) addSummary("Write calls aborted by the read-only guard", String.join(", ", attempted));
    }

    private void manualIndent(com.kpj.pages.AncillaryServices_page.CSSD_page.CssdStoreIndent si) {
        final String dialogStore = System.getProperty("si.dialogStore", issuing);
        final String firstCode = System.getProperty("si.firstCode", "");

        boolean opened = si.openManualIndent();
        if (!check("Click Manual Indent", "Add a new tab - Manual Indent; click Manual Indent", "The Manual Indent form is shown", opened,
                opened ? "The screen has no separate tab - Manual indent is a button; the form opened at " + si.route() : "The form did not open")) return;

        String why = si.pick("Requesting store", requesting);
        if (!check("Select requesting store", "Select Requesting Store \"" + requesting + "\"", "The requesting store is selected", why.isEmpty(),
                why.isEmpty() ? "Selected \"" + requesting + "\"" : why)) return;
        why = si.pick("Issuing store", issuing);
        if (!check("Select issuing store", "Select Issuing Store \"" + issuing + "\"", "The issuing store is selected", why.isEmpty(),
                why.isEmpty() ? "Selected \"" + issuing + "\"" : why)) return;

        boolean dialog = si.openItemSearch();
        if (!check("Click Get Items", "Click Get Items", "The Item Search dialog opens", dialog, dialog ? "The Item search dialog opened" : "No dialog")) return;

        String ds = si.dialogStore();
        check("Select store", "In the Item Search dialog select the Store* \"" + dialogStore + "\"", "The store is selected", ds.equals(dialogStore),
                ds.equals(dialogStore) ? "Store \"" + ds + "\"" : "The redesigned dialog's Store box is read-only and holds \"" + ds + "\" (the requesting store); \""
                        + dialogStore + "\" cannot be chosen. To be confirmed whether this change is intended");

        List<Map<String, String>> items = si.searchItems();
        if (!check("Click Search", "Click Search (choosing the store does not list items)", "The items of the store are listed", !items.isEmpty(),
                items.isEmpty() ? "No items were listed" : items.size() + " item(s) on the first page")) return;

        List<Map<String, String>> candidates = new ArrayList<>(items);
        candidates.removeIf(i -> !(num(i.get("availablestockfrom")) > 0));
        candidates.sort(Comparator.comparingDouble((Map<String, String> i) -> num(i.get("availablestockfrom"))).reversed());
        if (!firstCode.isEmpty()) candidates.sort(Comparator.comparing((Map<String, String> i) -> !firstCode.equalsIgnoreCase(i.get("itemcode"))));

        List<String> attempts = new ArrayList<>();
        Map<String, String> row = null;
        int idx = -1;
        for (int attempt = 0; attempt < Math.min(8, candidates.size()) && row == null; attempt++) {
            Map<String, String> item = candidates.get(attempt);
            String name = item.get("name");
            if (attempt > 0) {
                if (!si.openItemSearch() || si.searchItems().isEmpty()) break;
            }
            String asked = si.takeItem(name);
            if (attempt == 0) {
                check("Tick the checkbox of the row with the most available stock", "Tick the checkbox of the item with the most Available Stock", "The row is ticked", true,
                        "Ticked " + item.get("itemcode") + " " + name + " (available stock " + item.get("availablestockfrom") + ", most on the first page)"
                                + (asked.isEmpty() ? "" : "; the screen asked: " + asked + " - answered Yes"));
            }
            List<Map<String, String>> grid = si.formRows();
            for (int i = 0; i < grid.size(); i++) if (name.equals(grid.get(i).get("name"))) idx = i;
            if (attempt == 0 && !check("Click OK", "Click OK in the Item Search dialog", "The dialog closes and the item is added to the grid", idx >= 0,
                    idx >= 0 ? "The grid lists " + grid.size() + " item(s)" : "The item is not in the grid")) return;
            if (idx < 0) break;
            double min = num(grid.get(idx).get("minimumindentqty"));
            if (Double.isNaN(min) || min <= 1) {
                row = grid.get(idx);
                attempts.add(name + " accepted (Minimum Indent Quantity \"" + grid.get(idx).get("minimumindentqty") + "\")");
            } else {
                si.deleteRow(idx);
                attempts.add(name + " rejected (Minimum Indent Quantity " + grid.get(idx).get("minimumindentqty") + "), deleted from the unsaved grid");
                idx = -1;
            }
        }
        if (!check("Check the indent quantity of the item", "Check the item in the grid: Minimum Indent Quantity allows a Unit Quantity of 1; otherwise delete it and take another (loop)",
                "The grid holds an item that can be indented with a quantity of 1", row != null, "Attempts: " + attempts)) return;
        String name = row.get("name");

        boolean ticked = si.tickRow(name);
        if (!check("Tick the checkbox to select the item row", "Tick the Select checkbox of the item row", "The item row is selected", ticked,
                ticked ? "Row " + (idx + 1) + " (" + name + ") ticked" : "Could not tick the row")) return;

        String held = si.enterQuantity("Indent quantity of " + name, qty);
        List<Map<String, String>> grid = si.formRows();
        String converted = grid.size() > idx ? grid.get(idx).get("indentqtyafterconversion") : "";
        if (!check("Enter unit quantity", "Enter Unit Quantity " + qty, "The quantity is accepted and the Indent Quantity becomes " + qty + " or more",
                num(held) == num(qty) && num(converted) >= num(qty), "Quantity box holds \"" + held + "\"; Indent qty after conversion \"" + converted + "\"")) return;

        String remarks = "QA auto indent remarks - CSSD Store Indent " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("ddMMyy HHmmss"));
        String typed = si.enterRemarks(remarks);
        if (!check("Enter remarks", "Enter Remarks (" + remarks + ")", "The remarks are accepted", remarks.equals(typed), "Remarks box holds \"" + typed + "\"")) return;

        addSummary("[Manual] Requesting / Issuing store", requesting + " / " + issuing);
        addSummary("[Manual] Item / quantity", name + " / " + qty);

        if (!write) {
            notRun("Click Save", "Click Save", "The indent is saved");
            notRun("Verify success toast message", "Read the toast shown after Save", "A success toast appears");
            notRun("Click OK in the Indent Number dialog", "Click OK in the Indent Number dialog popup", "The dialog shows the indent number and closes");
            notRun("Verify report generated in another tab", "Check a report opened in another tab", "A non-blank report is generated");
            return;
        }
        int tabs = ctx.pages().size();
        verifySaved("", "Save", si.save("Save"));
        String number = si.takeIndentNumberDialog();
        check("Click OK in the Indent Number dialog", "Click OK in the Indent Number dialog popup", "The dialog shows the indent number and closes",
                !number.isEmpty() && !number.contains("no OK"), number.isEmpty() ? "No indent number dialog appeared" : number);
        report("", tabs);
    }

    private void autoIndent(com.kpj.pages.AncillaryServices_page.CSSD_page.CssdStoreIndent si) {
        final String P = "[Auto Indent] ";

        if (!si.onList()) {
            String why = si.open();
            if (!check(P + "Return to the Store Indent list", "Click Ancillary Services -> CSSD -> Store Indent", "The Store Indent list is shown",
                    why.isEmpty(), why.isEmpty() ? "Opened " + si.route() : why)) return;
        }

        boolean opened = si.openAutoIndent();
        if (!check(P + "Click Auto Indent", "Add another tab - Auto Indent; click Auto Indent", "The Auto Indent screen is shown", opened,
                opened ? "Auto indent is a button, not a tab; the screen opened at " + si.route() : "The screen did not open")) return;

        String why = si.pick("Requesting store", requesting);
        if (!check(P + "Select requesting store", "Select Requesting Store* \"" + requesting + "\"", "The requesting store is selected", why.isEmpty(),
                why.isEmpty() ? "Selected \"" + requesting + "\"" : why)) return;
        why = si.pick("Issuing store", issuing);
        if (!check(P + "Select issuing store", "Select Issuing Store* \"" + issuing + "\"", "The issuing store is selected", why.isEmpty(),
                why.isEmpty() ? "Selected \"" + issuing + "\"" : why)) return;

        List<Map<String, String>> rows = si.searchAutoItems();
        if (!check(P + "Click Search", "Click Search", "Records are listed in Auto Indent Details", !rows.isEmpty(),
                rows.isEmpty() ? "No items were listed" : rows.size() + " item(s) listed")) return;

        int idx = -1;
        for (int i = 0; i < rows.size() && idx < 0; i++) {
            double min = num(rows.get(i).get("minimumindentquantity"));
            if (!"true".equals(rows.get(i).get("boxdisabled")) && (Double.isNaN(min) || min <= 1)) idx = i;
        }
        if (!check(P + "Tick the checkbox to select one of the rows", "Tick the checkbox of one row", "A row is selected", idx >= 0 && si.tickRow(rows.get(idx).get("name")),
                idx >= 0 ? "Row " + (idx + 1) + " ticked: " + rows.get(idx).get("name") : "No row can take a Unit Quantity of 1 among the " + rows.size() + " listed")) return;

        String name = rows.get(idx).get("name"), before = rows.get(idx).get("indentquantity");
        String held = si.enterQuantity("Unit quantity of " + name, qty);
        List<Map<String, String>> after = si.formRows();
        String now = after.size() > idx ? after.get(idx).get("indentquantity") : "";
        if (!check(P + "Enter unit quantity", "Enter Unit Quantity " + qty, "The quantity is accepted and the row's Indent Quantity follows it",
                num(held) == num(qty) && num(now) >= num(qty), "Unit quantity box holds \"" + held + "\"; Indent Quantity \"" + now + "\" (was \"" + before + "\")")) return;

        String remarks = "QA auto indent remarks - CSSD Auto Indent " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("ddMMyy HHmmss"));
        String typed = si.enterRemarks(remarks);
        if (!check(P + "Enter remark", "Enter Remarks (" + remarks + ")", "The remarks are accepted", remarks.equals(typed), "Remarks box holds \"" + typed + "\"")) return;

        addSummary("[Auto] Requesting / Issuing store", requesting + " / " + issuing);
        addSummary("[Auto] Item / quantity", name + " / " + qty);

        if (!write) {
            notRun(P + "Click Save Indent", "Click Save Indent", "The indent is saved");
            notRun(P + "Verify success toast message", "Read the toast shown after Save Indent", "A success toast appears");
            notRun(P + "Verify report generated in another tab", "Check a report opened in another tab", "A non-blank report is generated");
            return;
        }
        int tabs = ctx.pages().size();
        verifySaved(P, "Save Indent", si.save("Save indent"));
        report(P, tabs);
    }

    private void verifySaved(String prefix, String buttonName, String message) {
        step(page, prefix + "Click " + buttonName, "Click " + buttonName, "The indent is saved", buttonName + " clicked", "PASS");
        String m = message.toLowerCase();
        check(prefix + "Verify success toast message", "Read the toast shown after " + buttonName, "A success toast appears",
                m.contains("success") || m.contains("saved"), message.isEmpty() ? "No message appeared" : message);
    }

    private void report(String prefix, int tabsBefore) {
        PdfReport.Result pdf = PdfReport.capture(page, tabsBefore, 20000);
        boolean ok = !pdf.url.isEmpty() && !pdf.blank;
        String name = prefix + "Verify report generated in another tab";
        if (pdf.png != null && pdf.png.length > 0) step(pdf.png, name, "Check a report opened in another tab", "A non-blank report is generated", pdf.diagnostics, ok ? "PASS" : "FAIL");
        else step(page, name, "Check a report opened in another tab", "A non-blank report is generated", pdf.diagnostics, ok ? "PASS" : "FAIL");
    }

    private void notRun(String name, String desc, String expected) {
        step(name, desc, expected, "NOT RUN - saving creates a real Store Indent", "NOT RUN");
    }

    private boolean check(String name, String desc, String expected, boolean ok, String actual) {
        step(page, name, desc, expected, actual, ok ? "PASS" : "FAIL");
        return ok;
    }
}
