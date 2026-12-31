package com.kpj.tests.Ip;

/** Application Configuration > General > SDM User Email Configuration Master on the redesigned UI: a read-only list (no old script). */
public class SdmUserEmailUiTest extends GeneralMasterUiBase {

    public SdmUserEmailUiTest() { super("ApplicationConfiguration_General_SdmUserEmail", "SDM User Email Configuration", "/config/general/sdm-user-email"); }

    @Override
    protected void screen() {
        page.waitForTimeout(3000);
        String body = mainText();
        boolean headers = body.toUpperCase().contains("MASTER TYPE") && body.toUpperCase().contains("EMAIL TO ADDRESS") && body.toUpperCase().contains("EMAIL CC ADDRESS");
        check("List columns", "Look at the table headings", "Master Type, Email To Address and Email CC Address are shown", headers ? "All three headings are shown" : "A heading is missing", headers);
        int rows = page.locator("main tbody tr:visible").count();
        check("List rows", "Look at the recipients listed", "Each master type is listed with its recipients", rows + " rows", rows > 0);
        boolean readOnly = body.contains("maintained by SDM");
        check("Read-only note", "Read the note on the screen", "The screen says who maintains the recipients", readOnly ? "Email recipients are maintained by SDM (no Add or Edit on this screen)" : "No note", readOnly);
    }
}
