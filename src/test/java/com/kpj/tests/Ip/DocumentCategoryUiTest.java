package com.kpj.tests.Ip;

/** Application Configuration > General > Document Category on the redesigned UI. Creates a real record. */
public class DocumentCategoryUiTest extends GeneralMasterUiBase {

    public DocumentCategoryUiTest() { super("ApplicationConfiguration_General_DocumentCategory", "Document Category", "/masters/common/document-category"); }

    @Override
    protected void screen() {
        if (!checkList()) return;
        boolean form = page.locator("#cm-code").count() > 0 && page.locator("#cm-desc").count() > 0;
        check("Form has the expected fields", "Look for Document Category Code and Description", "The form carries Code and Description", form ? "Code and Description are on the screen" : "A field is missing", form);
        if (!form) return;
        String code = type("#cm-code", "DC" + stamp), name = type("#cm-desc", "Auto Doc Category " + stamp);
        check("Enter code and description", "Type the Code and Description", "Both are entered", code + " / " + name, !code.isEmpty() && !name.isEmpty());
        submit();
        verifyStored("Code", code, "Code", code, "Description", name);
    }
}
