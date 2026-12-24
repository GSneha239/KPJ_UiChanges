package com.kpj.pages.Inventory_page.Purchase_page;

import com.kpj.pages.BasePage;
import com.kpj.pages.newui.PurchaseUi;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

/**
 * Inventory &gt; Purchase &gt; Purchase Request Approved in the new nHIS UI: dates, requesting store, approval level,
 * Search, open a request, Approve PR, then Reject PR on another one.
 * Only requests made by the Purchase Request test (remark contains "automation") are approved or rejected.
 */
public class PurchaseRequestApproval extends BasePage {

    private static final String ROUTE = "/inventory/purchase-request/approved";
    private static final String OURS = "automation";

    private final PurchaseUi ui;

    public PurchaseRequestApproval(Page page) { super(page); this.ui = new PurchaseUi(page); }

    public String lastMenu = "", lastRoute = "", lastPickerSearch = "", lastSaveDiagnostics = "",
            lastRejectDiagnostics = "", lastApproveTick = "", lastRejectTick = "";
    private String lastStore = "", lastLevel = "", openedPr = "", rejectPr = "";
    private boolean opened, approveTicked, approveDone, rejectOpened, rejectTickedOk, rejectDone;

    public boolean navigateViaMenu(String baseUrl) {
        boolean ok = ui.open(ROUTE);
        lastRoute = ROUTE;
        lastMenu = ui.menuDump();
        return ok && ui.ready("Approve PR");
    }

    public String describeControls() { return ui.describe(); }

    public String enterDateRange(String from, String to) {
        return "From = " + ui.pickDate("pra-from", from) + ", To = " + ui.pickDate("pra-to", to);
    }

    public boolean datesEntered(String from, String to) {
        return page.locator("#pra-from").inputValue().equals(from) && page.locator("#pra-to").inputValue().equals(to);
    }

    /** Requesting store and approval level. Supplier stays empty: the automation's requests have none. */
    public String selectSearchFilters() {
        lastStore = ui.choose("pra-store", 0, System.getProperty("store", "Pharmacy Main Store"));
        lastLevel = ui.choose("pra-lvl", 0, "Level 1");
        return "Requesting store = " + lastStore + ", PR approval level = " + lastLevel;
    }

    public boolean searchFiltersSelected() { return !lastStore.isEmpty() && !lastLevel.isEmpty(); }

    public String clickSearch() { return "clicked Search — " + ui.search() + " row(s)"; }

    public int rowCount() { return ui.listRows().count(); }

    public String selectRequestingStoreAt(int k) {
        String s = ui.choose("pra-store", k);
        return s.isEmpty() ? "(no store " + k + ")" : s;
    }

    public String clearSearchFilters() {
        return "filters kept: the new screen has no clear button; store = " + ui.chosen("pra-store");
    }

    public String describeRows() {
        StringBuilder out = new StringBuilder(rowCount() + " row(s)");
        Locator rows = ui.listRows();
        for (int i = 0; i < Math.min(5, rows.count()); i++)
            out.append("; ").append(ui.cell(rows.nth(i), "PR no.")).append(" ").append(ui.cell(rows.nth(i), "PR date"))
               .append(" \"").append(ui.cell(rows.nth(i), "Purchase request remark")).append("\"");
        return out.toString();
    }

    /** The first pending request made by the automation, other than {@code skip}. */
    private Locator ourPendingRow(String kind, String skip) {
        Locator rows = ui.listRows();
        for (int i = 0; i < rows.count(); i++) {
            Locator row = rows.nth(i);
            Locator box = row.locator("input[aria-label^='" + kind + " ']");
            if (box.count() == 0 || !box.first().isEnabled() || box.first().isChecked()) continue;
            if (!ui.cell(row, "Purchase request remark").toLowerCase().contains(OURS)) continue;
            String pr = ui.cell(row, "PR no.");
            if (!skip.isEmpty() && pr.equals(skip)) continue;
            return row;
        }
        return null;
    }

    private String open(Locator row) {
        String pr = ui.cell(row, "PR no.");
        // a click on the row (its date cell) loads the items; the PR number opens the status window
        row.locator("td").nth(1).click();
        ui.pause(3000);
        row.locator("td").first().locator("button").first().click();
        ui.pause(2000);
        return pr;
    }

    private int itemLines() {
        return page.locator("main table").nth(1).locator("tbody tr").filter(
                new Locator.FilterOptions().setHasText(java.util.regex.Pattern.compile("\\d"))).count();
    }

    public String clickFirstRow() {
        Locator row = ourPendingRow("Approve", "");
        if (row == null) return "no pending request made by the automation is listed — run Purchase Request first"
                + " (other people's requests are not approved)";
        openedPr = open(row);
        opened = itemLines() > 0;
        return (opened ? "opened its items: " : "no items shown for: ") + openedPr;
    }

    public boolean rowClicked() { return opened; }

    public String closeStatusModalIfOpen() {
        Locator close = page.locator("[role=dialog]:visible button:text-is('Close')");
        if (close.count() == 0) return "no status window opened";
        close.first().click();
        ui.pause(800);
        return "closed the status window";
    }

    public boolean getItemsButtonPresent() { return ui.button("Get items").count() > 0; }

    public String clickGetItems() { return ui.openPicker(); }

    public boolean itemPickerOpen() { return ui.pickerOpen(); }

    public String clickSearchAndVerifyRowsInPicker() { lastPickerSearch = ui.pickerSearch(); return lastPickerSearch; }

    public boolean pickerRowsFound() { return ui.pickerRowCount() > 0; }

    public String clickApprovePrTab() { return "no separate tab; \"Approve PR\" is a button on the list"; }

    public String tickApprovedPrCheckboxes() {
        Locator box = page.locator("main input[aria-label='Approve " + openedPr + "']").first();
        try { box.check(); ui.pause(500); approveTicked = box.isChecked(); }
        catch (Exception e) { return "could not tick: " + PurchaseUi.firstLine(e); }
        lastApproveTick = "ticked Approve for " + openedPr;
        return lastApproveTick;
    }

    public boolean approvedPrTicked() { return approveTicked; }

    public String clickApprovePrAndGetToast() {
        approveDone = ui.button("Approve PR").count() > 0;
        if (!approveDone) return "";
        String toast = ui.submit(ui.button("Approve PR"));
        lastSaveDiagnostics = ui.lastDiagnostics;
        return toast;
    }

    public boolean approvePrClicked() { return approveDone; }

    public String clickRejectPrTab() { return "no separate tab; \"Reject PR\" is a button on the list"; }

    public String clickAnotherPendingRow(String approvedPr) {
        Locator row = ourPendingRow("Reject", approvedPr.isEmpty() ? openedPr : approvedPr);
        if (row == null) return "no second pending request made by the automation is listed — run Purchase Request"
                + " twice before this test (other people's requests are not rejected)";
        rejectPr = open(row);
        rejectOpened = itemLines() > 0;
        return (rejectOpened ? "opened its items: " : "no items shown for: ") + rejectPr;
    }

    public boolean rejectRowClicked() { return rejectOpened; }

    public String tickRejectCheckbox(String approvedPr) {
        Locator box = page.locator("main input[aria-label='Reject " + rejectPr + "']").first();
        try { box.check(); ui.pause(500); rejectTickedOk = box.isChecked(); }
        catch (Exception e) { return "could not tick: " + PurchaseUi.firstLine(e); }
        // a rejection may ask for a reason on the row
        Locator reason = page.locator("main input[aria-label*='emark'][aria-label*='" + rejectPr + "'], main textarea[aria-label*='" + rejectPr + "']");
        if (reason.count() > 0 && reason.first().isEditable()) ui.fill(reason.first(), "Rejected by automation");
        lastRejectTick = "ticked Reject for " + rejectPr;
        return lastRejectTick;
    }

    public boolean rejectTicked() { return rejectTickedOk; }

    public String clickRejectPrAndGetToast() {
        rejectDone = ui.button("Reject PR").count() > 0;
        if (!rejectDone) return "";
        ui.button("Reject PR").click();
        // the app asks for a required reason ("Is cancel" window) before it rejects
        Locator window = page.locator("[role=dialog]:visible").filter(new Locator.FilterOptions().setHas(page.locator("textarea"))).last();
        window.waitFor(new Locator.WaitForOptions().setTimeout(10000));
        window.locator("textarea").first().fill("Rejected by automation");
        String toast = ui.submit(window.locator("button").filter(new Locator.FilterOptions().setHasText("Save")).first());
        lastRejectDiagnostics = ui.lastDiagnostics;
        return toast;
    }

    public boolean rejectPrClicked() { return rejectDone; }

    public static boolean isSuccess(String toast) { return PurchaseUi.isSuccess(toast); }
}
