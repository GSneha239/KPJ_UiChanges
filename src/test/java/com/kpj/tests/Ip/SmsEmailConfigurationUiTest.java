package com.kpj.tests.Ip;

import com.microsoft.playwright.Locator;

/**
 * Application Configuration > General > SMS E-mail Configuration on the redesigned UI. Creates a real configuration that would send messages
 * when its event happens, so it uses a staff-only recipient and switches the new row to Inactive afterwards.
 */
public class SmsEmailConfigurationUiTest extends GeneralMasterUiBase {

    public SmsEmailConfigurationUiTest() { super("ApplicationConfiguration_General_SmsEmailConfiguration", "SMS E-mail Configuration", "/config/general/sms-email-configuration"); }

    private static final String[] EVENTS = {"TATExceed", "Patient Analysis", "Purchase Request Verification", "Purchase Order Verification"};

    /** Types {@code text} into the list's search box and returns the rows left. */
    private Locator filtered(String text) {
        page.locator("main input[type=search]:visible").first().fill(text);
        page.waitForTimeout(2500);
        return page.locator("main .ag-row");
    }

    @Override
    protected void screen() {
        page.waitForTimeout(2500);
        String location = choose(0, null);
        check("Select location", "In the search panel, choose the Location", "The location is selected", location.isEmpty() ? "No location offered" : location, !location.isEmpty());
        if (location.isEmpty()) return;
        page.waitForTimeout(3000);
        String event = "";
        for (String e : EVENTS) if (filtered(e).count() == 0) { event = choose(1, e); if (!event.isEmpty()) break; }
        filtered("");
        check("Select event", "Choose an event that has no configuration yet", "The event is selected", event.isEmpty() ? "None of the test events is free" : event, !event.isEmpty());
        if (event.isEmpty()) return;
        String sms = choose(2, null), mail = choose(3, null);
        check("Select SMS and E-mail", "Choose the SMS template and the E-mail template", "Both are selected", sms + " / " + mail, !sms.isEmpty() && !mail.isEmpty());
        page.locator("main p-multiselect").first().click();
        Locator who = page.locator("li[role=option]:visible").filter(new Locator.FilterOptions().setHasText("QCManager")).first();
        who.click();
        page.keyboard().press("Escape");
        page.waitForTimeout(800);
        String to = page.locator("main p-multiselect").first().innerText().trim();
        check("Select SMS E-mail To", "Choose QCManager", "The recipient is selected", to, to.contains("QCManager"));
        submit("Save");
        page.waitForTimeout(2000);
        // this list has no Code: its key is the event name
        verifyStored("Event Name", event, "Event", event, "SMS Template", sms, "E-mail Template", mail, "SMS E-mail To", "QCManager");
        if (page.locator("main .ag-row").filter(new Locator.FilterOptions().setHasText(event)).count() == 0) return;
        // switch it off again so the test server does not start sending messages for this event
        Locator active = page.locator("main input[type=checkbox][aria-label^='Active'][aria-label*='" + event + "']").first();
        if (active.count() == 0) { step(page, "Set the new configuration Inactive", "Untick Active on the new row", "It is Inactive", "The Active checkbox of the row was not found: set it Inactive by hand", "MANUAL"); return; }
        active.click();
        page.waitForTimeout(1500);
        Locator yes = page.locator("[role=dialog]:visible button:text-is('Yes'), [role=alertdialog]:visible button:text-is('Yes')");
        if (yes.count() > 0) yes.first().click();
        page.waitForTimeout(3000);
        boolean off = !active.isChecked();
        check("Set the new configuration Inactive", "Untick Active on the new row", "It is Inactive", (off ? "Inactive. " : "Still Active. ") + said(), off);
    }
}
