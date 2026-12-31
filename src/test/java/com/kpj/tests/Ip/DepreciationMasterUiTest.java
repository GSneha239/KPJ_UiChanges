package com.kpj.tests.Ip;

import com.microsoft.playwright.Locator;

/** Application Configuration > Inventory > Depreciation Master on the redesigned UI. Creates a real depreciation type. */
public class DepreciationMasterUiTest extends GeneralMasterUiBase {

    public DepreciationMasterUiTest() { super("ApplicationConfiguration_Inventory_DepreciationMaster", "Depreciation Master List", "/inventory/config/depreciation", "Inventory Configuration"); }

    private void addName(String name) {
        choose(0, name);
        page.locator("main button:text-is('Add depreciation')").click();
        page.waitForTimeout(600);
    }

    private void key(String label) {
        page.locator("main button[aria-label='" + label + "']").first().click();
        page.waitForTimeout(400);
    }

    @Override
    protected void screen() {
        page.waitForTimeout(2000);
        boolean list = page.locator("main input[type=search]:visible").count() > 0;
        check("List screen", "Look at the list and its search box", "The list is shown", list ? page.locator("main .ag-row, main tbody tr").filter(new Locator.FilterOptions().setHasNotText("found")).count() + " row(s) shown" : "No list", list);
        if (!list || !openAdd("#dm-code")) return;
        String code = type("#dm-code", "DP" + stamp), name = type("#dm-desc", "Auto depreciation " + stamp);
        check("Enter code and description", "Type the Code and Description", "Both are entered", code + " / " + name, !code.isEmpty() && !name.isEmpty());
        key("Open bracket");
        addName("Asset cost");
        key("Minus");
        addName("Residual Value");
        key("Close bracket");
        key("Divide");
        addName("Useful life of the asset");
        String body = mainText();
        String formula = body.substring(body.lastIndexOf("Formula"), Math.min(body.length(), body.lastIndexOf("Formula") + 200));
        check("Build the formula", "(Asset cost - Residual Value) / Useful life, using Add depreciation and the symbol keys", "The formula shows the three names and the symbols",
                formula + " | " + page.locator("main input, main textarea").evaluateAll("e => e.map(x => x.value).join(' ; ')"),
                (formula + page.locator("main input, main textarea").evaluateAll("e => e.map(x => x.value).join(' ')")).contains("Residual"));
        submit();
        verifyStored("Code", code, "Code", code, "Description", name, "Formula", "(Asset cost-Residual Value)/Useful life of the asset");
    }
}
