package com.kpj.tests.Ip;

/** Application Configuration > General > DMS Folder on the redesigned UI. Creates a real record. */
public class DmsFolderUiTest extends GeneralMasterUiBase {

    public DmsFolderUiTest() { super("ApplicationConfiguration_General_DmsFolder", "DMS Folder", "/config/general/dms-folders"); }

    @Override
    protected void screen() {
        if (!checkList()) return;
        String name = type("#dms-name", "Auto Folder " + stamp);
        check("Enter folder name", "Type the Folder Name", "The name is entered", name, !name.isEmpty());
        page.locator("#dms-color").fill("#3366cc");
        String colour = page.locator("#dms-color").inputValue();
        check("Select colour", "Set the colour to RGB 51,102,204", "The colour is set", colour, colour.equalsIgnoreCase("#3366cc"));
        page.locator("main input[type=radio]:visible").first().check();
        check("Select OPD / IPD", "Choose OPD", "OPD is selected", "OPD", page.locator("main input[type=radio]:visible").first().isChecked());
        submit();
        // this master has no Code: its key is the folder name
        verifyStored("Folder Name", name, "Folder Name", name, "Colour", colour, "OPD / IPD", "OPD");
    }
}
