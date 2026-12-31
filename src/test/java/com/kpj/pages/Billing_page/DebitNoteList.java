package com.kpj.pages.Billing_page;

import com.google.gson.JsonObject;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

import java.util.List;

/** Billing &gt; Debit Note List of the redesigned nHIS UI, and the form "OP/IP debit note" that its Add button opens. */
public class DebitNoteList extends BillingPageScreen {

    public DebitNoteList(Page page) { super(page, "", "Debit Note List", "/billing/debit-notes"); }

    public List<JsonObject> notes(String button) { return records(button, "/debit-notes/list"); }

    /** Selects Verify, Reject, Approve or Decline on a debit note; true when its Confirm button can be clicked afterwards. */
    public boolean choose(String note, String choice) {
        try {
            inRow("label:has-text('" + choice + "') input", note).check(new Locator.CheckOptions().setTimeout(6000));
            page.waitForTimeout(500);
            return confirm(note, choice).isEnabled();
        } catch (Exception e) { problems.add(choice + " could not be selected on " + note); return false; }
    }

    public Locator confirm(String note, String choice) { return inRow(".dn-dec:has(label:has-text('" + choice + "')) button", note); }

    /** True when Verify, Reject, Approve or Decline can still be selected on this note. */
    public boolean open(String note, String choice) { return inRow("label:has-text('" + choice + "') input", note).isEnabled(); }

    /** Clicks Confirm and returns the message. */
    public String confirmChoice(String note, String choice) {
        begin();
        if (!click(confirm(note, choice), "Confirm")) return "";
        for (int i = 0; i < 60 && lastToast.isEmpty(); i++) { if (message().count() > 0) keepMessage(); else page.waitForTimeout(250); }
        page.waitForTimeout(1500);
        return lastToast;
    }

    // ---- the form OP/IP debit note --------------------------------------------------------------

    public List<JsonObject> bills() { return records("Find patient", "/op-ip-debit-note/bills"); }

    /** The number of lines in the list of services. */
    public int lines() { return Math.max(0, number("Services (\\d+)")); }

    /** Finds a service by its name and enters the quantity. The Tab key would already add the service, so it is not pressed. */
    public String service(String name, String quantity) {
        String chosen = suggestion("sv-name", name, "Service name");
        try {
            page.locator("#sv-qty").click();
            page.keyboard().press("Control+A");
            page.locator("#sv-qty").pressSequentially(quantity, new Locator.PressSequentiallyOptions().setDelay(80));
            page.waitForTimeout(400);
        } catch (Exception e) { problems.add("the quantity could not be entered"); }
        return chosen;
    }

    public boolean addService() {
        begin();
        for (int i = 0; i < 40 && message().count() > 0; i++) page.waitForTimeout(250); // an older message is not the answer
        int before = lines();
        page.locator("main button:visible").filter(new Locator.FilterOptions().setHasText(java.util.regex.Pattern.compile("^\\s*Add\\s*$"))).last().click();
        for (int i = 0; i < 24 && lines() <= before && lastToast.isEmpty(); i++) { if (message().count() > 0) keepMessage(); page.waitForTimeout(250); }
        return lines() > before;
    }

    /** What a cell of the last line shows. */
    public String lastLine(String column) {
        try { return page.locator("main .ag-row [col-id='" + column + "']").last().innerText().trim(); } catch (Exception e) { return ""; }
    }

    /** Selects the last line and its cost centre. */
    public void selectLine(String costCenter) {
        try {
            Locator line = page.locator("main .ag-row:has(input[title^='Select '], input[aria-label^='Select '])").last();
            line.locator("input[type=checkbox]").first().check(new Locator.CheckOptions().setTimeout(6000));
            line.locator("select").first().selectOption(costCenter);
            page.waitForTimeout(500);
        } catch (Exception e) { problems.add("the new service or its cost centre could not be selected"); }
    }
}
