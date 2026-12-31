package com.kpj.pages.Billing_page;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import com.microsoft.playwright.options.WaitForSelectorState;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Page Object for Billing &gt; CCWD Detail ({@code /billing/ccwd-detail}) on the redesigned UI.
 *
 * <p>Nothing can be saved: only GET requests reach the billing services, and while a confirmation button is pressed every
 * service call is aborted ({@link #locked}).</p>
 */
public class CCWDDetailPage extends BillingScreen {

    public CCWDDetailPage(Page page) { super(page, "/billing/ccwd-detail", "/api/billing/finance/ccwd-detail/recovery-listing"); }

    /** Run with every service call aborted; returns what the screen tried to send. */
    public List<String> locked(Runnable action) {
        int before = attempted.size();
        lockdown = true;
        try { action.run(); pause(1500); } finally { lockdown = false; }
        return new ArrayList<>(attempted.subList(before, attempted.size()));
    }

    public Locator nric() { return field("NRIC / Passport"); }
    public Locator regType(String name) { return form().getByRole(AriaRole.RADIO, new Locator.GetByRoleOptions().setName(name).setExact(true)); }
    public Locator fromDateTick() { return form().getByRole(AriaRole.CHECKBOX).first(); }

    public void tickFromDate(boolean on) {
        if (fromDateTick().isChecked() != on) press(fromDateTick());
        pause(500);
    }

    public int search() { return sendSearch(); }

    public void openTab(String name) {
        press(main().getByRole(AriaRole.TAB, new Locator.GetByRoleOptions()
                .setName(Pattern.compile("^\\s*" + literal(name), Pattern.CASE_INSENSITIVE))).first());
        pause(1500);
    }

    public void tickRow(String nricValue) {
        press(main().locator(".ag-row:visible").filter(new Locator.FilterOptions().setHasText(nricValue)).first()
                .getByRole(AriaRole.CHECKBOX).first());
        pause(500);
    }

    public Locator unblockWindow() {
        return page.locator("[role='dialog']:visible").filter(new Locator.FilterOptions().setHasText("Reason")).first();
    }

    public boolean appears(Locator locator, int millis) {
        try {
            locator.waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE).setTimeout(millis));
            return true;
        } catch (com.microsoft.playwright.TimeoutError e) {
            return false;
        }
    }

    public void closeWindows() {
        for (int i = 0; i < 3 && page.locator("[role='dialog']:visible").count() > 0; i++) {
            page.keyboard().press("Escape");
            pause(700);
        }
    }
}
