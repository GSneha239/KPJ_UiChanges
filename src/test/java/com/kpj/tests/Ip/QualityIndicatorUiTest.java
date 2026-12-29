package com.kpj.tests.Ip;

/** Application Configuration > General > Quality Indicator on the redesigned UI. Creates a real record. */
public class QualityIndicatorUiTest extends GeneralMasterUiBase {

    public QualityIndicatorUiTest() { super("ApplicationConfiguration_General_QualityIndicator", "Quality Indicator", "/masters/common/quality-indicator"); }

    @Override
    protected void screen() {
        page.waitForTimeout(3000);
        String body = mainText();
        boolean refused = body.contains("is not registered");
        check("Screen can save records", "Read the screen for warnings", "Records can be saved on this screen",
                refused ? "The screen says: " + body.substring(body.indexOf("This master"), Math.min(body.length(), body.indexOf("This master") + 160)) : "No warning", !refused);
        if (page.locator("#cm-code").count() == 0) return;
        String code = type("#cm-code", "QI" + stamp), name = type("#cm-desc", "Auto Quality Indicator " + stamp);
        check("Enter code and remark", "Type the Code and Remark", "Both are entered", code + " / " + name, !code.isEmpty() && !name.isEmpty());
        if (!page.locator("main button:visible:text-is('Submit')").first().isEnabled()) {
            check("Click Submit & success message", "Click Submit; wait for the message", "A success message appears", "Submit is disabled", false);
            return;
        }
        submit();
        verifyStored("Code", code, "Code", code, "Remark", name);
    }
}
