package com.kpj.pages.AncillaryServices_page.Equipment_page;

import com.kpj.pages.AncillaryServices_page.MaintenanceScreen;
import com.microsoft.playwright.Page;

/** Ancillary Services &gt; Equipment Asset &gt; Complaint Details on L2 (/ancillary/equipment-complaint). */
public class ComplaintDetails extends MaintenanceScreen {

    public ComplaintDetails(Page page) { super(page); }

    @Override protected String routePath() { return "/ancillary/equipment-complaint"; }

    @Override protected String menuGroup() { return "Equipment Asset"; }

    public void pause(int ms) { page.waitForTimeout(ms); }

    /** Ticks "Is Down" and types the date into the last date box of the form (the Down date). */
    public String enterDown(String date) {
        try {
            com.microsoft.playwright.Locator tick = main().getByLabel("Is Down").first();
            if (!tick.isChecked()) tick.check();
            com.microsoft.playwright.Locator box = main().locator("input[placeholder='dd/mm/yyyy']").last();
            box.click(click());
            box.press("Control+a");
            box.pressSequentially(date, new com.microsoft.playwright.Locator.PressSequentiallyOptions().setDelay(30));
            box.press("Tab");
            page.keyboard().press("Escape");
            return box.inputValue();
        } catch (Exception e) { return ""; }
    }

    public String downTime(String hhmm) { return time(main().locator("input[type=time]").last(), hhmm); }

    /** Lines in the form's "Complaint Details" table (the second table). */
    public int addedRows() { return dataRows(1); }
}
