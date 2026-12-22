package com.kpj.pages.ApplicationConfiguration_page.BloodBank_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

import java.util.regex.Pattern;

/**
 * Application Configuration &gt; Blood Bank &gt; <b>Blood Group Cross Matching Master</b> in the redesigned nHIS UI:
 * one card per donor blood group with a checkbox per recipient group, a search box and a Save button.
 */
public class BloodGroupCrossMatchingMaster extends MasterScreen {

    private static final String[] GROUPS = {
            "A Positive", "B Positive", "AB Positive", "O Positive", "A Negative", "B Negative", "AB Negative", "O Negative"
    };

    public BloodGroupCrossMatchingMaster(Page page) { super(page, "Blood Group Cross Matching", "/config/app-masters/blood-bank-cross-matching"); }

    private Locator card(String donor) {
        return page.locator("main .grp").filter(new Locator.FilterOptions().setHasText(Pattern.compile("Donor : " + donor + "\\s*\\("))).first();
    }

    private Locator recipient(String donor, String recipient) {
        return card(donor).locator("label").filter(new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*" + recipient + "\\s*$"))).locator("input");
    }

    public int donorCards() {
        try { page.locator("main .grp").first().waitFor(new Locator.WaitForOptions().setTimeout(20000)); } catch (Exception ignore) { }
        return page.locator("main .grp").count();
    }

    public int recipientBoxes() { return page.locator("main .grp input[type=checkbox]").count(); }

    /** A blood group not yet matched to itself (always a medically valid pair), or "" when all are. */
    public String unmatchedGroup() {
        for (String g : GROUPS) if (!isSelected(g)) return g;
        return "";
    }

    public boolean isSelected(String group) { return recipient(group, group).isChecked(); }

    public void setSelected(String group, boolean on) {
        problems.clear();
        try { recipient(group, group).setChecked(on, new Locator.SetCheckedOptions().setTimeout(8000)); }
        catch (Exception e) { problems.add(group + " could not be " + (on ? "selected" : "cleared")); }
    }

    /** Leaves the screen and comes back, so what is shown is what the server stored. */
    public boolean reopen() {
        new BloodDonorType(page).navigateViaMenu();
        return navigateViaMenu() && donorCards() > 0;
    }

    public void searchGroup(String group) {
        page.locator("main input[aria-label='Search blood groups']").fill(group);
        page.waitForTimeout(1000);
    }
}
