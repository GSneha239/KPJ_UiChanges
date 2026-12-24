package com.kpj.pages.ApplicationConfiguration_page.SDM_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

import java.time.LocalDate;

/**
 * Application Configuration &gt; SDM &gt; <b>Standard Data Code Management</b> in the redesigned nHIS UI: requests for new
 * master codes. Requests are only submitted here; Approve and Decline are never used, because an approved code is
 * shared by every hospital.
 */
public class StandardDataCodeManagement extends MasterScreen {

    private static final String REASON = "Automation test request, please ignore";

    private final String master = System.getProperty("sdm.master", "Unit Master");

    public StandardDataCodeManagement(Page page) { super(page, "Standard Data Code Management", "/config/sdm-codes"); }

    private Locator dialog() { return page.locator(".p-dialog:has(#nr-desc)"); }

    private Locator similarItems() { return page.locator(".p-confirmdialog:visible"); }

    /** Opens the New request form. */
    @Override
    public boolean clickAdd() {
        problems.clear();
        try {
            button("Add request").click(new Locator.ClickOptions().setTimeout(8000));
            page.locator("#nr-desc").waitFor(new Locator.WaitForOptions().setTimeout(15000));
            page.waitForTimeout(800);
        } catch (Exception e) { problems.add("the New request form did not open"); }
        return ok();
    }

    /** Enters a new, unique request; returns what was entered. */
    public String fillDetails() {
        problems.clear();
        newCodeAndRemark("SD", "Zyqor");
        select(dialog().locator("p-select").first(), master, new Locator.FilterOptions().setHasText(master), "Master type");
        type("nr-code", lastCode, "Code");
        type("nr-desc", lastRemark, "Description");
        type("nr-reason", REASON, "Request reason");
        page.waitForTimeout(2500); // the form looks for similar existing items
        return "Master type = " + master + ", Code = " + lastCode + ", Description = " + lastRemark + ", Request reason = " + REASON;
    }

    /** Submits the request and, when the screen says similar items exist, confirms that the new one is wanted. */
    @Override
    public String submit(String buttonText) {
        problems.clear();
        lastToast = "";
        toastPng = null;
        try {
            dialog().locator("button").filter(new Locator.FilterOptions().setHasText(buttonText)).last().click(new Locator.ClickOptions().setTimeout(8000));
            similarItems().or(message()).first().waitFor(new Locator.WaitForOptions().setTimeout(20000));
            if (similarItems().count() > 0) similarItems().locator("button").filter(new Locator.FilterOptions().setHasText("Yes, add it")).click();
            message().waitFor(new Locator.WaitForOptions().setTimeout(20000));
            lastToast = message().innerText().replaceAll("\\s+", " ").trim();
            toastPng = page.screenshot();
        } catch (Exception e) { problems.add("no message appeared after clicking " + buttonText); }
        return lastToast;
    }

    /** Searches one year of requests by master and code; returns the matching row, or "" when it is not listed. */
    @Override
    public String findSavedRow() {
        problems.clear();
        pickDate("sd-from", LocalDate.now().minusYears(1), "From date");
        select("sd-mt", master, "Master");
        type("sd-code", lastCode, "Code");
        for (int i = 0; ok() && i < 5; i++) {
            try { button("Search").click(new Locator.ClickOptions().setTimeout(8000)); }
            catch (Exception e) { problems.add("the Search button could not be clicked"); return ""; }
            page.waitForTimeout(2500);
            for (String row : tableRows())
                if (row.contains(master) && row.contains(lastCode) && row.contains(lastRemark) && row.contains("Submitted")) return row;
        }
        return "";
    }
}
