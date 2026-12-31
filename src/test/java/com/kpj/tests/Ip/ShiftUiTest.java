package com.kpj.tests.Ip;

/** Application Configuration > General > Shift on the redesigned UI. Creates a real record. */
public class ShiftUiTest extends GeneralMasterUiBase {

    public ShiftUiTest() { super("ApplicationConfiguration_General_Shift", "Shift", "/config/general/shifts"); }

    @Override
    protected void screen() {
        if (!checkList() || !openAdd("#sh-code")) return;
        String code = type("#sh-code", "SH" + stamp), name = type("#sh-desc", "Auto shift " + stamp);
        check("Enter code and description", "Type the Code and Description", "Both are entered", code + " / " + name, !code.isEmpty() && !name.isEmpty());
        page.locator("#sh-from").fill("08:00");
        page.locator("#sh-to").fill("16:00");
        String times = page.locator("#sh-from").inputValue() + " to " + page.locator("#sh-to").inputValue();
        check("Enter from time and to time", "Enter 08:00 and 16:00", "Both times are entered", times, times.equals("08:00 to 16:00"));
        page.locator("#sh-cell").fill("#3b7dd8");
        page.locator("#sh-font").fill("#ffffff");
        check("Select cell colour", "Set the Cell Colour and Font Colour", "The colours are set", page.locator("#sh-cell").inputValue() + " / " + page.locator("#sh-font").inputValue(), page.locator("#sh-cell").inputValue().equalsIgnoreCase("#3b7dd8"));
        com.microsoft.playwright.Locator nurse = page.getByLabel("Nurse", new com.microsoft.playwright.Page.GetByLabelOptions().setExact(true));
        nurse.check();
        check("Select Applicable For", "Choose Nurse", "Nurse is selected", "Nurse", nurse.isChecked());
        submit();
        verifyStored("Code", code, "Code", code, "Description", name, "From Time", "8:00AM", "To Time", "4:00PM", "Applicable For", "Nurse", "Font Colour", "#ffffff", "Cell Colour", "#3b7dd8");
    }
}
