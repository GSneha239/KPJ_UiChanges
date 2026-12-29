package com.kpj.tests.Ip;

/** Application Configuration > Inventory > Purchase Expense on the redesigned UI. Creates a real record. */
public class PurchaseExpenseUiTest extends GeneralMasterUiBase {

    public PurchaseExpenseUiTest() { super("ApplicationConfiguration_Inventory_PurchaseExpense", "Purchase Expense", "/inventory/config/purchase-expense", "Inventory Configuration"); }

    @Override
    protected void screen() {
        page.waitForTimeout(3000);
        if (!checkList()) return;
        String code = type("#cm-code", "PEX" + stamp), name = type("#cm-desc", "Auto purchase expense " + stamp);
        check("Enter code and description", "Type the Code and Description", "Both are entered", code + " / " + name, !code.isEmpty() && !name.isEmpty());
        submit();
        verifyStored("Code", code, "Code", code, "Description", name);
    }
}
