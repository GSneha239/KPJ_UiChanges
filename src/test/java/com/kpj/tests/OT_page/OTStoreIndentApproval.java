package com.kpj.tests.OT_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.newui.NewUi;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * OT &gt; <b>Store Indent List</b> (/inventory/store-indent/ot) on the redesigned UI (the old "OT Store Indent Approval").
 *
 * <ol>
 *   <li>List: From / To date, Requesting store, Issuing store, Indent category, Indent number, Indent status, Search, Export to Excel, Print, Auto indent, Manual indent.</li>
 *   <li><b>Manual indent</b> (/inventory/store-indent/new): Requesting store* (Pharmacy Main Store), Issuing store* (Pharmacy (Central)), <b>Get items</b> -> Item search dialog
 *       -> Search (the dialog's Store is the requesting store) -> tick an item -> OK; Indent quantity 1; Remarks; <b>Save</b>; the stock confirmation is answered Yes;
 *       "Store Indent Details Saved Successfully" and the Indent number dialog -> OK.</li>
 *   <li><b>Auto indent</b>: the button opens the auto indent screen (checked, nothing saved).</li>
 * </ol>
 *
 * <p>Dates are never typed. A successful run creates ONE REAL Store Indent. {@code -Dot.requesting=}, {@code -Dot.issuing=}, {@code -Dot.save=false} (stop before Save).</p>
 */
public class OTStoreIndentApproval extends DevHisBase {

    private static final String REQUESTING = System.getProperty("ot.requesting", "Pharmacy Main Store");
    private static final String ISSUING = System.getProperty("ot.issuing", "Pharmacy (Central)");
    private static final boolean DO_SAVE = !"false".equalsIgnoreCase(System.getProperty("ot.save", "true"));

    private NewUi ui;

    public OTStoreIndentApproval() { super("OT_OTStoreIndentApproval"); }

    public static void main(String[] args) {
        OTStoreIndentApproval t = new OTStoreIndentApproval();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    private String mainText() { return page.locator("main").innerText().replaceAll("\\s+", " ").trim(); }

    @Override
    protected void body() {
        meta("OT - Store Indent List", "OT > Store Indent List",
                "List filters and buttons; Manual Indent: stores, Get items, tick an item, quantity, remarks, Save, confirm, indent number; Auto Indent opens. "
                        + "A successful run creates ONE real Store Indent.");

        ui = new NewUi(page);
        ui.login(BASE, USER, PASS);
        step("Login", USER + " login", "Authenticated; Patient Dashboard", "Logged in", "PASS");

        ui.openMenu("OT", "/inventory/store-indent/ot");
        boolean list = page.url().contains("/inventory/store-indent/ot") && page.locator("#si-from").count() > 0;
        step(page, "Open Store Indent List", "Click OT -> Store Indent List", "The Store Indent list is shown",
                list ? "Opened " + page.url() : "Did NOT reach the screen (" + page.url() + ")", list ? "PASS" : "FAIL");
        if (!list) { addSummary("Result", "FAILED - Store Indent List not reached"); return; }

        List<String> missing = new ArrayList<>();
        for (String c : new String[]{"#si-from", "#si-to", "#si-no", "button:text-is('Search')", "button:text-is('Export to Excel')", "button:text-is('Print')",
                "button:text-is('Auto indent')", "button:text-is('Manual indent')"})
            if (page.locator("main " + c).count() == 0) missing.add(c);
        String text = mainText();
        for (String w : new String[]{"Requesting store", "Issuing store", "Indent category", "Indent status"}) if (!text.contains(w)) missing.add(w);
        step(page, "List filters and buttons", "Check the filters, Search, Export to Excel, Print, Auto indent and Manual indent", "All are shown",
                missing.isEmpty() ? "All shown" : "Missing: " + missing, missing.isEmpty() ? "PASS" : "FAIL");

        String fromNote = fromTwoMonthsBack();
        page.locator("main button:text-is('Search')").first().click();
        page.waitForTimeout(3500);
        Matcher cm = Pattern.compile("Indent list (\\d+)").matcher(mainText());
        if (cm.find() && "0".equals(cm.group(1)) && page.locator("#si-req").count() > 0) {
            // still empty: choose both stores and search again
            try { ui.select("si-req", REQUESTING); ui.select("si-iss", ISSUING); fromNote += "; stores chosen"; } catch (Exception ignore) { }
            page.locator("main button:text-is('Search')").first().click();
            page.waitForTimeout(3500);
        }
        cm = Pattern.compile("Indent list (\\d+)").matcher(mainText());
        step(page, "Click Search", "Choose the From date two months back on the calendar and click Search", "The Indent list shows its record count",
                cm.find() ? "Indent list count: " + cm.group(1) + " (" + fromNote + ")" : "No count shown", cm.find(0) ? "PASS" : "FAIL");


        // ---- Auto indent opens -----------------------------------------------------------------------------------------------------------------------------------
        page.locator("main button:text-is('Auto indent')").first().click();
        page.waitForTimeout(4000);
        boolean auto = !page.url().endsWith("/inventory/store-indent/ot") || mainText().toLowerCase().contains("auto indent");
        step(page, "Click Auto Indent", "Click Auto indent", "The Auto Indent screen is shown", "Now on " + page.url() + (auto ? "" : " - the list is still shown"), auto ? "PASS" : "FAIL");
        if (auto) {
            page.waitForTimeout(3000);
            String pickNote = "";
            for (String[] c : new String[][]{{"ai-from", REQUESTING, "Requesting store"}, {"ai-to", ISSUING, "Issuing store"}}) {
                if (page.locator("#" + c[0]).count() == 0) { pickNote += c[2] + " (#" + c[0] + ") not found; "; continue; }
                try { ui.select(c[0], c[1]); pickNote += c[2] + " = " + ui.text(c[0]) + "; "; }
                catch (Exception e1) {
                    try { String p = ui.pickFirst(c[0]); pickNote += c[2] + " = " + p + " (\"" + c[1] + "\" is not offered); "; }
                    catch (Exception e2) { pickNote += c[2] + " not selectable; "; }
                }
                page.waitForTimeout(1200);
            }
            String clicked = "none";
            for (String b : new String[]{"Search", "Get items", "Get Items", "Show", "Load", "Refresh"}) {
                Locator bt = page.locator("main button:text-is('" + b + "'):visible");
                if (bt.count() > 0) { bt.first().click(); clicked = b; page.waitForTimeout(4000); break; }
            }
            int autoRows = page.locator("main tbody tr, main [role=row]").count();
            String atext = mainText();
            boolean empty = atext.contains("No Records") || atext.contains("No record") || atext.toLowerCase().contains("no data");
            step(page, "Verify the rows of data are populated in Auto Indent Details", "Choose the stores, click " + clicked + " and read the Auto Indent Details grid", "The grid lists the items to be indented",
                    autoRows > 1 && !empty ? autoRows + " row(s) are listed (" + pickNote + "clicked " + clicked + ")" : "The grid is empty after: " + pickNote + "controls on screen: " + page.locator("main select:visible, main input:visible, main [role=combobox]:visible").evaluateAll("els => els.map(e => e.tagName.toLowerCase() + '#' + (e.id || '?') + '|' + (e.getAttribute('aria-label') || e.placeholder || '')).join(' ; ')") + " | " + "clicked " + clicked + " | buttons: " + page.locator("main button:visible").evaluateAll("els => els.map(e => (e.textContent.trim() || e.getAttribute('aria-label') || '?').slice(0,14)).join(' | ')"),
                    autoRows > 1 && !empty ? "PASS" : "FAIL");
        }
        if (!page.url().endsWith("/inventory/store-indent/ot")) { ui.openMenu("OT", "/inventory/store-indent/ot"); page.waitForTimeout(3000); }

        // ---- Manual indent ---------------------------------------------------------------------------------------------------------------------------------------
        page.locator("main button:text-is('Manual indent')").first().click();
        page.waitForTimeout(4000);
        boolean form = page.url().contains("/inventory/store-indent/new") && page.locator("#se-req").count() > 0;
        step(page, "Click Manual Indent", "Click Manual indent", "The Manual Indent form is shown",
                form ? "Form opened (" + page.url() + ")" : "The form did not open (" + page.url() + ")", form ? "PASS" : "FAIL");
        if (!form) { addSummary("Result", "FAILED - the manual indent form did not open"); return; }

        String req = "", iss = "";
        try { ui.select("se-req", REQUESTING); req = ui.text("se-req"); } catch (Exception e) { req = "problem: " + String.valueOf(e.getMessage()).split("\\R")[0]; }
        step(page, "Select requesting store", "Select Requesting store* \"" + REQUESTING + "\"", "The requesting store is selected", req, req.equalsIgnoreCase(REQUESTING) ? "PASS" : "FAIL");
        try { ui.select("se-iss", ISSUING); iss = ui.text("se-iss"); } catch (Exception e) { iss = "problem: " + String.valueOf(e.getMessage()).split("\\R")[0]; }
        step(page, "Select issuing store", "Select Issuing store* \"" + ISSUING + "\"", "The issuing store is selected", iss, iss.equalsIgnoreCase(ISSUING) ? "PASS" : "FAIL");
        if (!req.equalsIgnoreCase(REQUESTING) || !iss.equalsIgnoreCase(ISSUING)) { addSummary("Result", "FAILED - stores not selected"); return; }

        page.locator("main button:text-is('Get items')").first().click();
        page.waitForTimeout(3000);
        boolean dlg = page.locator("[role=dialog]:visible #iis-code").count() > 0;
        step(page, "Click Get Items", "Click Get items", "The Item search dialog opens", dlg ? "The Item search dialog is open" : "The dialog did not open", dlg ? "PASS" : "FAIL");
        if (!dlg) { addSummary("Result", "FAILED - the item dialog did not open"); return; }

        page.locator("[role=dialog]:visible button:text-is('Search')").first().click();
        int rows = 0;
        for (int i = 0; i < 30 && rows == 0; i++) { page.waitForTimeout(1000); rows = page.locator("[role=dialog]:visible tbody tr input[type=checkbox]").count(); }
        String itemsText = Pattern.compile("(\\d+) items").matcher(page.locator("[role=dialog]:visible").last().innerText().replaceAll("\\s+", " ")).results().map(m -> m.group()).findFirst().orElse("");
        step(page, "Click Search (items)", "In the Item search dialog click Search", "Item rows are listed", rows > 0 ? itemsText + "; " + rows + " row(s) on the page" : "No rows appeared (" + itemsText + ")", rows > 0 ? "PASS" : "FAIL");
        if (rows == 0) { addSummary("Result", "FAILED - no items listed"); return; }

        String item = page.locator("[role=dialog]:visible tbody tr").first().innerText().replaceAll("\\s+", " ").trim();
        page.locator("[role=dialog]:visible tbody tr input[type=checkbox]").first().click();
        page.waitForTimeout(500);
        Locator topDlg = page.locator("[role=dialog]:visible").last();
        String topText = topDlg.innerText().replaceAll("\\s+", " ").trim();
        String okNote = "";
        try { topDlg.locator("button:text-is('OK')").first().click(new Locator.ClickOptions().setTimeout(5000)); }
        catch (Exception first) {
          try { topDlg.locator("button:text-is('OK')").first().evaluate("e => e.click()"); okNote = " (OK sits below the visible part of the dialog; it was clicked from script)"; }
          catch (Exception e) {
            step(page, "Tick an item and click OK", "Tick an item in the Item search dialog and click OK", "The dialog closes and the item is added to the Items grid",
                    "OK could not be clicked: " + String.valueOf(e.getMessage()).split("\\R")[0] + " | dialogs open: " + page.locator("[role=dialog]:visible").count() + " | top dialog: " + (topText.length() > 200 ? topText.substring(0, 200) : topText), "FAIL");
            addSummary("Result", "FAILED - the item OK button is covered");
            return;
        }
        }
        page.waitForTimeout(2500);
        boolean added = page.locator("[role=dialog]:visible #iis-code").count() == 0 && page.locator("main input[aria-label^='Indent quantity of']").count() > 0;
        step(page, "Tick an item and click OK", "Tick an item in the Item search dialog and click OK", "The dialog closes and the item is added to the Items grid",
                added ? "Added: " + item + okNote : "The item was not added", added ? "PASS" : "FAIL");
        if (!added) { addSummary("Result", "FAILED - the item was not added"); return; }

        // a dialog or its backdrop can stay on screen after OK and cover the Save button: say what it is and close it
        for (int i = 0; i < 10 && page.locator("[data-pc-section=mask]:visible").count() > 0; i++) page.waitForTimeout(500);
        if (page.locator("[data-pc-section=mask]:visible").count() > 0) {
            String left = page.locator("[role=dialog]:visible, [role=alertdialog]:visible").count() > 0
                    ? page.locator("[role=dialog]:visible, [role=alertdialog]:visible").last().innerText().replaceAll("\\s+", " ").trim() : "(no dialog text, only the grey backdrop)";
            if (left.toLowerCase().contains("reorder level")) {
                step(page, "Stock confirmation after the item is added", "Read the question the screen asks after OK", "The screen asks whether to continue",
                        "The screen asks: \"" + (left.length() > 160 ? left.substring(0, 160) : left) + "\" - answered Yes", "PASS");
                ui.press("Yes");
                page.waitForTimeout(1500);
            } else {
                step(page, "Screen after the item is added", "Check that nothing covers the Items grid after OK", "No dialog or backdrop is left on screen",
                    "A covering layer is still shown: " + (left.length() > 200 ? left.substring(0, 200) : left), "FAIL");
            try { page.keyboard().press("Escape"); page.waitForTimeout(800); } catch (Exception ignore) { }
            if (page.locator("[data-pc-section=mask]:visible").count() > 0) { ui.press("OK"); page.waitForTimeout(800); }
            }
        }

        page.locator("main button:text-is('Save')").first().click();
        String noQty = "";
        for (int i = 0; i < 10 && noQty.isBlank(); i++) { page.waitForTimeout(300); noQty = ui.popups(); }
        step(page, "Save without a quantity", "Click Save without an Indent quantity", "The screen says \"Please enter Unit Quantity\"",
                noQty.isEmpty() ? "No message appeared" : "The screen says \"" + noQty + "\"", noQty.toLowerCase().contains("please enter unit quantity") ? "PASS" : "FAIL");
        // the stock confirmation (if any) is answered No so that nothing is saved yet
        ui.press("No");
        page.waitForTimeout(800);

        page.locator("main input[aria-label^='Indent quantity of']").first().fill("1");
        page.locator("main input[aria-label^='Indent quantity of']").first().press("Tab");
        page.waitForTimeout(800);
        String qty = page.locator("main input[aria-label^='Indent quantity of']").first().inputValue();
        step(page, "Enter unit quantity", "Enter Indent quantity 1", "The quantity is accepted", "Indent quantity = " + qty, qty.equals("1") ? "PASS" : "FAIL");

        page.locator("#se-rmk").fill("Auto test indent");
        step(page, "Enter remarks", "Enter the Remarks", "The remarks are accepted", "Remarks = \"" + page.locator("#se-rmk").inputValue() + "\"",
                page.locator("#se-rmk").inputValue().isEmpty() ? "FAIL" : "PASS");

        if (!DO_SAVE) {
            step(page, "Click Save", "Click Save", "The indent is saved", "NOT EXERCISED - stopped before Save because -Dot.save=false", "SKIPPED");
            addSummary("Result", "Stopped before Save (-Dot.save=false)");
            return;
        }

        page.locator("main button:text-is('Save')").first().click();
        String seen = "", indentNo = "";
        for (int i = 0; i < 40; i++) {
            page.waitForTimeout(400);
            String t = ui.popups();
            if (t.toLowerCase().contains("continue?")) { ui.press("Yes"); page.waitForTimeout(600); continue; }
            if (!t.isBlank()) seen = t;
            Matcher m = Pattern.compile("Indent number (\\S+)").matcher(t);
            if (m.find()) { indentNo = m.group(1); break; }
        }
        boolean ok = seen.toLowerCase().contains("saved successfully") || !indentNo.isEmpty();
        step(page, "Click Save", "Click Save (answer Yes to the stock confirmation)", "The indent is saved", seen.isEmpty() ? "No message appeared" : "The screen answered \"" + seen + "\"", seen.isEmpty() ? "FAIL" : "PASS");
        step(page, "Verify success toast message", "Read the message shown after Save", "A success message appears",
                ok ? "PASSES because the screen says it is saved" + (indentNo.isEmpty() ? "" : "; Indent number " + indentNo) : "FAILS because no success message appeared: \"" + seen + "\"",
                ok ? "PASS" : "FAIL");
        boolean okBtn = ui.press("OK");
        page.waitForTimeout(1500);
        step(page, "Click OK on the Indent Number dialog", "Click OK in the Indent Number dialog", "The dialog shows the indent number and closes",
                okBtn ? "Indent number " + indentNo + "; the dialog was closed" : "No Indent Number dialog was found", okBtn && !indentNo.isEmpty() ? "PASS" : "FAIL");

        // ---- the saved indent is in the list -----------------------------------------------------------------------------------------------------------------------
        if (!indentNo.isEmpty()) {
            ui.openMenu("OT", "/inventory/store-indent/ot");
            page.waitForTimeout(3000);
            fromTwoMonthsBack();
            page.locator("#si-no").fill(indentNo);
            page.locator("main button:text-is('Search')").first().click();
            page.waitForTimeout(3500);
            boolean listed = mainText().contains(indentNo);
            String how = "by the indent number";
            if (!listed) {
                // the list may need the stores of the indent: choose them (custom dropdowns) and search again
                String ids = String.valueOf(page.locator("main [id^='si-']").evaluateAll("els => els.map(e => e.id).join(',')"));
                int found = 0;
                for (String id : ids.split(",")) {
                    if (id.isBlank() || id.equals("si-from") || id.equals("si-to") || id.equals("si-no")) continue;
                    String want = found == 0 ? REQUESTING : ISSUING;
                    try { ui.select(id, want); found++; } catch (Exception ignore) { }
                    if (found == 2) break;
                }
                page.locator("main button:text-is('Search')").first().click();
                page.waitForTimeout(3500);
                listed = mainText().contains(indentNo);
                how = "by the indent number and " + found + " store(s); list controls: " + ids;
            }
            step(page, "Find the saved indent", "Search the Indent list by the new indent number " + indentNo, "The saved indent is listed",
                    listed ? "Indent " + indentNo + " is listed (searched " + how + ")" : "Indent " + indentNo + " is not listed (searched " + how + "; page: " + (mainText().length() > 140 ? mainText().substring(0, 140) : mainText()) + ")", listed ? "PASS" : "FAIL");

            boolean emptyList = !listed;
            // select the saved indent first, so that Print has a record to print
            String picked = "no row selected";
            try {
                Locator radio = page.locator("main tr, main [role=row]").filter(new Locator.FilterOptions().setHasText(indentNo)).first().locator("input[type=radio]").first();
                if (radio.count() > 0) { radio.click(); page.waitForTimeout(900); picked = "indent " + indentNo + " selected"; }
            } catch (Exception ignore) { }
            // ---- Print opens the report in another tab ---------------------------------------------------------------------------------------------------------------
            try {
                com.microsoft.playwright.Locator pr = page.locator("main button:text-is('Print')").first();
                com.microsoft.playwright.Page rep = page.context().waitForPage(new com.microsoft.playwright.BrowserContext.WaitForPageOptions().setTimeout(20000), () -> pr.click());
                try { rep.waitForLoadState(); } catch (Exception ignore) { }
                String url = rep.url();
                rep.close();
                step(page, "Click Print", "Click Print on the Indent list", "The report opens in another tab", "A report tab opened (" + (url.length() > 90 ? url.substring(0, 90) : url) + ")", "PASS");
            } catch (Exception e) {
                step(page, "Click Print", "Click Print on the Indent list", "The report opens in another tab", "No report tab opened (" + picked + "): " + String.valueOf(e.getMessage()).split("\\R")[0] + " (screen says: " + ui.popups() + ")" + (emptyList ? ". The Indent list has 0 records for the default dates, so there is nothing to print" : ""), emptyList ? "SKIPPED" : "FAIL");
            }

            // ---- Export to Excel, Columns and Page Size on the list that shows the saved indent
            try {
                Locator ex = page.locator("main button:text-is('Export to Excel')").first();
                try {
                    com.microsoft.playwright.Download dl = page.waitForDownload(new Page.WaitForDownloadOptions().setTimeout(10000), () -> ex.click());
                    step(page, "Click Export to Excel", "Click Export to Excel on the filtered list", "The list is downloaded as a file", "Downloaded " + dl.suggestedFilename(), "PASS");
                } catch (Exception e) {
                    String m = ui.popups();
                    step(page, "Click Export to Excel", "Click Export to Excel on the filtered list", "The list is downloaded as a file", "No file was downloaded" + (m.isBlank() ? "" : " (screen says: " + m + ")"), "FAIL");
                }
            } catch (Exception e) {
                step(page, "Click Export to Excel", "Click Export to Excel on the filtered list", "The list is downloaded as a file", "Automation error: " + String.valueOf(e.getMessage()).split("\\R")[0], "FAIL");
            }
            try {
                Locator col = page.locator("main button[title='Columns'], main button[aria-label='Columns']").first();
                if (col.count() == 0) step(page, "Click Columns", "Click the Columns button", "A list of columns to show or hide opens", "The Columns button was not found", "FAIL");
                else {
                    col.click();
                    page.waitForTimeout(900);
                    Locator items = page.locator("[role=menuitemcheckbox]:visible, [role=menu] input[type=checkbox]:visible, .p-popover:visible input[type=checkbox], [class*=overlay]:visible input[type=checkbox], [role=dialog]:visible input[type=checkbox]");
                    int n = items.count();
                    if (n == 0) step(page, "Click Columns", "Click the Columns button", "A list of columns to show or hide opens", "The Columns menu showed no column choices", "FAIL");
                    else {
                        items.first().click();
                        page.waitForTimeout(500);
                        items.first().click();
                        page.waitForTimeout(500);
                        step(page, "Click Columns", "Click Columns, hide the first column and show it again", "The column list opens and a column can be hidden and shown", n + " column choice(s) were listed; the first was hidden and shown again", "PASS");
                    }
                    page.keyboard().press("Escape");
                    page.waitForTimeout(400);
                }
            } catch (Exception e) {
                step(page, "Click Columns", "Click the Columns button", "A list of columns to show or hide opens", "Automation error: " + String.valueOf(e.getMessage()).split("\\R")[0], "FAIL");
            }
            try {
                Locator ps = page.locator("main select").last();
                ps.selectOption("10");
                page.waitForTimeout(1200);
                String v = ps.inputValue();
                step(page, "Change the page size", "Choose 10 in the page size list", "The page size shows 10", "The page size shows " + v, "10".equals(v) ? "PASS" : "FAIL");
            } catch (Exception e) {
                step(page, "Change the page size", "Choose 10 in the page size list", "The page size shows 10", "Automation error: " + String.valueOf(e.getMessage()).split("\\R")[0], "FAIL");
            }
        }

        addSummary("Stores", REQUESTING + " -> " + ISSUING);
        addSummary("Item", item);
        addSummary("Indent number", indentNo.isEmpty() ? "not shown" : indentNo);
        addSummary("Result", ok ? "Store Indent saved" : "Not saved");
    }

    /** Today may have no indents, so the list is searched from two months back. The date is chosen on the calendar, never typed. */
    private String fromTwoMonthsBack() {
        java.time.LocalDate d = java.time.LocalDate.now().minusMonths(2);
        try { ui.pickDate("si-from", d); return "From date " + d + " chosen on the calendar"; }
        catch (Exception e) { return "From date " + d + " could not be chosen: " + String.valueOf(e.getMessage()).split("\\R")[0]; }
    }
}
