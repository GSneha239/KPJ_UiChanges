package com.kpj.tests.Ip;

/**
 * Application Configuration > General > Drug Admin Route on the redesigned UI: the menu now calls it "Route Master" and opens the common
 * master /masters/common/route (the other "Route Master", /config/general/routes, is the RouteMaster script's screen). Creates a real record.
 */
public class DrugAdminRouteUiTest extends GeneralMasterUiBase {

    public DrugAdminRouteUiTest() { super("ApplicationConfiguration_General_DrugAdminRoute", "Route Master", "/masters/common/route"); }

    @Override
    protected void screen() {
        if (!checkList()) return;
        boolean form = page.locator("#cm-code").count() > 0 && page.locator("#cm-desc").count() > 0;
        check("Form has the expected fields", "Look for Route Code and Remark", "The form carries Code and Remark", form ? "Code and Remark are on the screen" : "A field is missing", form);
        if (!form) return;
        String code = type("#cm-code", "DR" + stamp), remark = type("#cm-desc", "Auto drug admin route " + stamp);
        check("Enter code and remark", "Type the Route Code and Remark", "Both are entered", code + " / " + remark, !code.isEmpty() && !remark.isEmpty());
        submit();
        verifyListed(remark);
        String row = mainText();
        check("Verify the code in the row", "Look at the found row", "The row shows the entered Code too", row.contains(code) ? code + " / " + remark : "The code " + code + " is not shown", row.contains(code));
    }
}
