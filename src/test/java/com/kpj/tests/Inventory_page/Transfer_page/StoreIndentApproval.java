package com.kpj.tests.Inventory_page.Transfer_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.newui.InventorySteps;
import com.kpj.pages.newui.PurchaseUi;
import com.microsoft.playwright.Locator;

/** Inventory &gt; Transfer &gt; Store Indent Approval on the new UI. APPROVES A REAL INDENT. */
public class StoreIndentApproval extends DevHisBase {

    static { InventorySteps.useServerClock(); }

    private InventorySteps s;
    private PurchaseUi ui;

    public StoreIndentApproval() { super("Inventory_Transfer_StoreIndentApproval"); }

    public static void main(String[] args) { StoreIndentApproval t = new StoreIndentApproval(); try { t.run(); } finally { t.stop(); } }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        s = new InventorySteps(this);
        ui = s.ui;
        s.run(this::steps);
    }

    private void steps() {
        meta("Inventory - Transfer - Store Indent Approval", "Inventory > Transfer > Store Indent Approval (/inventory/store-indent/approval)", "&#9888; APPROVES a real store indent.");
        s.start("Store Indent Approval", "/inventory/store-indent/approval");
        s.dates("si-from", "si-to", 12);
        int n = 0;
        String used = "";
        for (String[] pair : new String[][]{ {InventorySteps.MAIN, InventorySteps.CENTRAL}, {InventorySteps.CENTRAL, InventorySteps.MAIN} }) {
            used = ui.choose("si-req", 0, pair[0]) + " <- " + ui.choose("si-iss", 0, pair[1]);
            s.radio("Pending for approval").click();
            n = s.clickSearch();
            if (n == 0) { s.radio("Overdue").click(); n = s.clickSearch(); used += " (Overdue)"; }
            if (n > 0) break;
        }
        s.must("Select stores and click Search", "Requesting / Issuing store, one year, Pending for approval, Search", "Indents waiting for approval are listed", n > 0, n + " indent(s) for " + used + "; " + s.lastSearch);

        // prefer an indent these scripts made themselves
        Locator row = s.rows(0).filter(new Locator.FilterOptions().setHasText("Employee 1301"));
        if (row.count() == 0) row = s.rows(0);
        Locator chosen = row.first();
        Locator number = chosen.locator("td").nth(3);
        String indentNo = PurchaseUi.clean(number.innerText());
        s.selectAndVerify(chosen);
        s.report("Click Print; report opens in a new tab", "Print");
        s.save("Click Approve and verify the success message", "Approve", false);

        s.radio("Approved").click();
        s.clickSearch();
        boolean listed = s.rows(0).filter(new Locator.FilterOptions().setHasText(indentNo)).count() > 0;
        s.check("Verify the approved indent is listed under Approved", "Select Approved, Search", "Indent " + indentNo + " is listed", listed, listed ? indentNo + " is listed" : indentNo + " is not among " + s.rows(0).count() + " row(s)");
    }
}
