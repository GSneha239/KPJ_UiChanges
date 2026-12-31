package com.kpj.tests.Ip;

/** Application Configuration > General > Country on the redesigned UI. Creates a real record. */
public class CountryUiTest extends GeneralMasterUiBase {

    public CountryUiTest() { super("ApplicationConfiguration_General_Country", "Country", "/masters/common/country"); }

    @Override
    protected void screen() {
        if (!checkList()) return;
        boolean form = page.locator("#cm-code").count() > 0 && page.locator("#cm-desc").count() > 0;
        check("Form has the expected fields", "Look for Country Code and Description", "The form carries Code and Description", form ? "Code and Description are on the screen" : "A field is missing", form);
        if (!form) return;
        String code = type("#cm-code", "Z" + stamp), name = type("#cm-desc", "Auto Country " + stamp);
        check("Enter code and description", "Type the Country Code and Description", "Both are entered", code + " / " + name, !code.isEmpty() && !name.isEmpty());
        submit();
        verifyStored("Code", code, "Code", code, "Description", name);
    }
}
