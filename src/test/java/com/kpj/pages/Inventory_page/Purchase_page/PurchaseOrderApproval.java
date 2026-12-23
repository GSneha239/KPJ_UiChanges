package com.kpj.pages.Inventory_page.Purchase_page;

import com.kpj.pages.BasePage;
import com.kpj.pages.newui.PurchaseUi;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Inventory &gt; Purchase &gt; POApprove List in the new nHIS UI: dates, Search, Modify an order, then Approve it.
 * Only orders dated today (made by the Purchase Order test) are modified or approved.
 */
public class PurchaseOrderApproval extends BasePage {

    private static final String ROUTE = "/inventory/purchase-order/approve";

    private final PurchaseUi ui;

    public PurchaseOrderApproval(Page page) { super(page); this.ui = new PurchaseUi(page); }

    public final List<String> scanHits = new ArrayList<>();
    public String lastMenu = "", lastRoute = "", lastScan = "", lastRowModify = "", lastDeliveryPlace = "",
            lastPlannedDeliveryDate = "", lastItemFields = "", lastSaveDiagnostics = "", lastApprovedPoTick = "",
            lastApproveDiagnostics = "", lastApproveHttp = "";
    private String modifiedPo = "", tickedPo = "", approveReport = "", approveToast = "";
    private boolean rowModified, dateOk, fieldsOk, modifyDone, approveTicked, approveDone, confirmed;

    private static String today() { return LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")); }

    /** Dated today, or tomorrow: the server clock is ahead of this machine. */
    private static boolean datedNow(String poDate) {
        return poDate.startsWith(today())
                || poDate.startsWith(LocalDate.now().plusDays(1).format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));
    }

    public boolean navigateViaMenu(String baseUrl) {
        boolean ok = ui.open(ROUTE);
        lastRoute = ROUTE;
        lastMenu = ui.menuDump();
        return ok && ui.ready("Approve");
    }

    public String describeControls() { return ui.describe(); }

    public String enterDateRange(String from, String to) {
        return "From = " + ui.pickDate("pal-from", from) + ", To = " + ui.pickDate("pal-to", to);
    }

    public boolean datesEntered(String from, String to) {
        return page.locator("#pal-from").inputValue().equals(from) && page.locator("#pal-to").inputValue().equals(to);
    }

    /** Store and approval level are needed for the list to answer. */
    public String clickSearch() {
        if (ui.chosen("pal-store").matches("(?i)^-*\\s*select.*")) ui.choose("pal-store", 0, System.getProperty("store", "Pharmacy Main Store"));
        if (ui.chosen("pal-lv").matches("(?i)^-*\\s*select.*")) ui.choose("pal-lv", 0, "Level 1");
        return "clicked Search — " + ui.search() + " row(s) for " + ui.chosen("pal-store") + ", " + ui.chosen("pal-lv");
    }

    public boolean rowsFound() { return ui.listRows().count() > 0; }

    public String tickAllPoFilter() { return filter("All"); }

    public String tickPendingPoFilter() { return filter("Pending"); }

    private String filter(String name) {
        try { ui.button(name).click(); ui.pause(600); return "chose \"" + name + "\""; }
        catch (Exception e) { return "no \"" + name + "\" button"; }
    }

    public String selectSearchStoreAt(int k) {
        String s = ui.choose("pal-store", k);
        return s.isEmpty() ? "(no store " + k + ")" : s;
    }

    public String scanAllStores() {
        scanHits.clear();
        lastScan = "the other stores are not scanned";
        return lastScan;
    }

    public String selectSearchStoreByName(String name) { return ui.choose("pal-store", 0, name); }

    public String describeRows() {
        Locator rows = ui.listRows();
        StringBuilder out = new StringBuilder(rows.count() + " row(s)");
        for (int i = 0; i < Math.min(5, rows.count()); i++)
            out.append("; ").append(ui.cell(rows.nth(i), "PO no.")).append(" ").append(ui.cell(rows.nth(i), "PO date"));
        return out.toString();
    }

    public String clickModifyTab() { return "no separate tab; each row has its own Modify button"; }

    public String clickModifyOnRow() {
        Locator rows = ui.listRows();
        for (int i = 0; i < rows.count(); i++) {
            Locator row = rows.nth(i);
            if (!datedNow(ui.cell(row, "PO date"))) continue;
            if (ui.cell(row, "PO status").matches("(?i)approved|completed|cancelled")) continue;
            Locator modify = row.locator("button:text-is('Modify')");
            if (modify.count() == 0 || !modify.first().isEnabled()) continue;
            modifiedPo = ui.cell(row, "PO no.");
            modify.first().click();
            try {
                page.locator("#pa-pdd").waitFor(new Locator.WaitForOptions().setTimeout(20000));
                ui.pause(2000);
                rowModified = true;
                lastRowModify = modifiedPo;
                return "clicked Modify on " + modifiedPo;
            } catch (Exception e) {
                return "Modify on " + modifiedPo + " did not open the order: " + PurchaseUi.firstLine(e);
            }
        }
        return "no open purchase order dated " + today() + " is listed — run Purchase Order first"
                + " (other people's orders are not changed)";
    }

    public boolean rowModifyClicked() { return rowModified; }

    public String selectDeliveryPlace() {
        lastDeliveryPlace = ui.choose("pa-dp", 0, System.getProperty("deliveryPlace", ""));
        if (ui.chosen("pa-pt").matches("(?i)^-*\\s*select.*")) ui.choose("pa-pt", 0, "Inventory");
        return lastDeliveryPlace.isEmpty() ? "(no Delivery Place could be selected)" : lastDeliveryPlace;
    }

    public boolean deliveryPlaceSelected() { return !lastDeliveryPlace.isEmpty(); }

    public String enterPlannedDeliveryDate(String date) {
        lastPlannedDeliveryDate = ui.pickDate("pa-pdd", date);
        dateOk = lastPlannedDeliveryDate.equals(date);
        return "Planned delivery date = " + lastPlannedDeliveryDate;
    }

    public boolean plannedDeliveryDateEntered() { return dateOk; }

    public String enterItemFields(String poQty, String freeQty, String unitPrice, String netUnitPrice) {
        String q = ui.fill(ui.line("PO quantity"), poQty);
        String f = ui.fill(ui.line("Free quantity"), freeQty);
        String u = ui.fill(ui.line("Unit price"), unitPrice);
        Locator netBox = ui.line("Net unit");
        String n = netBox.count() > 0 && netBox.isEditable() ? ui.fill(netBox, netUnitPrice)
                : netBox.count() > 0 ? netBox.inputValue() : "(no-field)";
        fieldsOk = !q.isEmpty() && !q.startsWith("(") && !u.isEmpty() && !u.startsWith("(") && !n.startsWith("(");
        lastItemFields = "PO Quantity=[" + q + "], Free Qty=[" + f + "], Unit Price=[" + u + "], Net Unit Price=[" + n + "]";
        return lastItemFields;
    }

    public boolean itemFieldsEntered() { return fieldsOk; }

    public String clickModifyAndGetToast() {
        modifyDone = ui.button("Modify").count() > 0;
        if (!modifyDone) return "";
        String toast = ui.submit(ui.button("Modify"));
        lastSaveDiagnostics = ui.lastDiagnostics;
        // back to the list for the Approve part
        if (!page.url().endsWith("/approve")) ui.open(ROUTE);
        return toast;
    }

    public boolean modifyClicked() { return modifyDone; }

    public String clickApprovePoTab() { return "no separate tab; \"Approve\" is a button on the list"; }

    public String tickApprovedPoCheckboxes() {
        Locator rows = ui.listRows();
        for (int i = 0; i < rows.count(); i++) {
            Locator row = rows.nth(i);
            String po = ui.cell(row, "PO no.");
            boolean ours = po.equals(modifiedPo) || (modifiedPo.isEmpty() && datedNow(ui.cell(row, "PO date")));
            Locator box = row.locator("input[aria-label^='Approve ']");
            if (!ours || box.count() == 0 || !box.first().isEnabled() || box.first().isChecked()) continue;
            try { box.first().check(); ui.pause(600); approveTicked = box.first().isChecked(); }
            catch (Exception e) { return "could not tick: " + PurchaseUi.firstLine(e); }
            tickedPo = po;
            lastApprovedPoTick = "ticked Approve for " + po;
            return lastApprovedPoTick;
        }
        return "no pending order dated " + today() + " can be ticked — other people's orders are not approved";
    }

    public boolean approvedPoTicked() { return approveTicked; }

    public String clickApproveAndVerifyReportGeneration() {
        if (ui.button("Approve").count() == 0) return "the Approve button was not found";
        int before = page.context().pages().size();
        page.onceDialog(d -> d.accept());
        ui.button("Approve").click();
        for (int i = 0; i < 10; i++) {
            ui.pause(400);
            String t = ui.popups();
            if (!t.isEmpty()) { approveToast = t; break; }
        }
        approveDone = true;
        int after = page.context().pages().size();
        approveReport = "clicked \"Approve\" for " + tickedPo + "; "
                + (after > before ? "a report opened in a new tab" : "no new report tab was seen");
        return approveReport;
    }

    public boolean approveClicked() { return approveDone; }

    private Locator confirmButton() { return ui.confirmYes(); }

    public boolean confirmationDialogOpen() { return confirmButton().count() > 0; }

    public String clickOkInConfirmationDialog() {
        try {
            approveToast = ui.submit(confirmButton().first());
            lastApproveHttp = ui.lastHttp;
            confirmed = true;
            return "clicked OK in the confirmation dialog";
        } catch (Exception e) {
            return "OK could not be clicked: " + PurchaseUi.firstLine(e);
        }
    }

    public boolean confirmOkClicked() { return confirmed; }

    public String waitForApproveToast() {
        for (int i = 0; i < 60 && !approveToast.toLowerCase().matches(".*(success|approved|fail|error|please|cannot).*"); i++) {
            ui.pause(400);
            String t = ui.popups();
            if (!t.isEmpty()) approveToast = t;
        }
        lastApproveDiagnostics = approveReport;
        return approveToast;
    }

    public static boolean isSuccess(String toast) { return PurchaseUi.isSuccess(toast); }

    public String lastCancelPo = "", lastCancelHttp = "";

    /**
     * This screen has no Reject button; Cancel PO with a remark is how an order is refused. Only the order this run has
     * ticked itself is cancelled. Returns the message, or "" with the reason in lastCancelPo.
     */
    public String cancelOwnPo(String remark) {
        lastCancelPo = "";
        if (tickedPo.isEmpty()) { lastCancelPo = "no order of these scripts is open"; return ""; }
        clickSearch();
        Locator box = page.locator("main tbody input[aria-label='Cancel " + tickedPo + "']").first();
        if (box.count() == 0 || !box.isEnabled() || box.isChecked()) { lastCancelPo = tickedPo + " cannot be cancelled any more"; return ""; }
        box.click();
        Locator d = ui.dialog("#pal-rm");
        try { d.waitFor(new Locator.WaitForOptions().setTimeout(10000)); }
        catch (Exception e) { return "the remark dialog did not open " + ui.popups(); }
        ui.fill(page.locator("#pal-rm"), remark);
        String toast = ui.submit(d.locator("button:text-is('OK')").first());
        lastCancelHttp = ui.lastHttp;
        if (d.count() > 0) { d.locator("button:text-is('Cancel')").first().click(); ui.pause(800); }
        return toast.isEmpty() ? "no message appeared" : toast;
    }

    public String cancelTarget() { return tickedPo; }
}
