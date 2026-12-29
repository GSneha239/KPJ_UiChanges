package com.kpj.tests.Ip;

/** Application Configuration > General > Holiday Master on the redesigned UI. Creates a real holiday. */
public class HolidayMasterUiTest extends GeneralMasterUiBase {

    public HolidayMasterUiTest() { super("ApplicationConfiguration_General_HolidayMaster", "Holiday Master", "/config/general/holidays"); }

    @Override
    protected void screen() {
        if (!checkList() || !openAdd("#ho-code")) return;
        long seed = Long.parseLong(stamp);
        String code = type("#ho-code", "HM" + stamp), desc = type("#ho-desc", "Auto holiday " + stamp);
        String date = pickDate("#ho-date", 2 + (int) (seed % 9), 1 + (int) (seed % 27));
        check("Enter code and date", "Type the Code and Description and pick a future date", "They are entered", code + " / " + date + " / " + desc, !code.isEmpty() && !date.isEmpty());
        submitDialog("Submit");
        verifyStored("Code", code, "Code", code, "Description", desc, "Holiday Date", date);
    }
}
