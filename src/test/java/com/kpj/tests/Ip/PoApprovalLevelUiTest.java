package com.kpj.tests.Ip;

/** Application Configuration > Inventory > PO Approval Level Master on the redesigned UI. These amount bands route real approvals, so it re-saves one band exactly as it is instead of adding one. */
public class PoApprovalLevelUiTest extends GeneralMasterUiBase {

    public PoApprovalLevelUiTest() { super("ApplicationConfiguration_Inventory_PoApprovalLevel", "PO Approval Level Master", "/inventory/config/po-approval-level", "Inventory Configuration"); }

    @Override
    protected void screen() {
        page.waitForTimeout(3000);
        com.microsoft.playwright.Locator rows = page.locator("main .ag-row, main tbody tr");
        int before = rows.count();
        check("List of levels", "Look at the list of approval level bands", "The bands are listed", before + " band(s)", before > 0);
        com.microsoft.playwright.Locator row = rows.filter(new com.microsoft.playwright.Locator.FilterOptions().setHasText("Approval Level 5"));
        if (row.count() == 0) return;
        String[] cells = row.first().innerText().trim().split("\\s*[\\t\\n]\\s*");
        String min = cells[1], max = cells[2];
        row.first().locator("button:has-text('Edit'), [aria-label^='Edit']").first().click();
        page.waitForTimeout(2000);
        String shown = page.locator("#al-min").inputValue() + " to " + page.locator("#al-max").inputValue();
        check("Open the band for editing", "Click Edit on Approval Level 5", "The form shows its Min and Max", shown, !page.locator("#al-min").inputValue().isEmpty());
        submit("Update");
        page.waitForTimeout(2000);
        verifyStored("PO Approval Level", "Approval Level 5", "Level", "Approval Level 5", "Min", min, "Max", max);
        page.locator("main input[type=search]:visible").first().fill("");
        page.waitForTimeout(2000);
        check("No extra band added", "Count the bands again", "Still " + before, rows.count() + " band(s)", rows.count() == before);
    }
}
