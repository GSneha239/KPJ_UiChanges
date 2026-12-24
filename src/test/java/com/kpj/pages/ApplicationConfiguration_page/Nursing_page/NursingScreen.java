package com.kpj.pages.ApplicationConfiguration_page.Nursing_page;

import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

import java.util.regex.Pattern;

/** Shared behaviour of the Application Configuration &gt; Nursing screens with more than a code and a description in the redesigned nHIS UI. */
public class NursingScreen extends MasterScreen {

    public NursingScreen(Page page, String menuQuery, String path) { super(page, menuQuery, path); }

    /** The {@code n}th box (first is 0) with this id: the diagnosis forms use the same id twice. */
    protected Locator box(String id, int n) { return page.locator("main [id='" + id + "']").nth(n); }

    protected void typeIn(Locator box, String value, String what) {
        try { box.fill(value, new Locator.FillOptions().setTimeout(8000)); }
        catch (Exception e) { problems.add(what + " could not be entered"); }
    }

    /** Types {@code text} and selects the first suggestion containing {@code wanted}. */
    protected String pickSuggestion(Locator box, String text, String wanted, String what) {
        try {
            box.fill("", new Locator.FillOptions().setTimeout(8000));
            box.pressSequentially(text);
            Locator option = page.locator("main ul[role=listbox] li").filter(new Locator.FilterOptions().setHasText(wanted)).first();
            option.waitFor(new Locator.WaitForOptions().setTimeout(20000));
            String chosen = option.innerText().replaceAll("\\s+", " ").trim();
            option.click(new Locator.ClickOptions().setTimeout(8000));
            page.waitForTimeout(500);
            return chosen;
        } catch (Exception e) { problems.add(what + " \"" + text + "\" could not be selected"); return ""; }
    }

    /** Clicks Add and checks that a line with {@code expected} is listed. */
    protected void addLine(String expected, String what) {
        try {
            button("Add").click(new Locator.ClickOptions().setTimeout(8000));
            for (int i = 0; i < 20; i++) {
                if (tableRows().stream().anyMatch(r -> r.contains(expected))) return;
                page.waitForTimeout(250);
            }
            problems.add(what + " is not listed after clicking Add");
        } catch (Exception e) { problems.add(what + " could not be added"); }
    }

    protected boolean lineListed(String expected) { return tableRows().stream().anyMatch(r -> r.contains(expected)); }

    protected void check(String label) {
        try { page.locator("main input[aria-label='" + label + "']").check(new Locator.CheckOptions().setTimeout(8000)); }
        catch (Exception e) { problems.add(label + " could not be selected"); }
    }

    /** Switches the record saved by this run off. Returns "" or what went wrong. */
    public String deactivate() {
        try {
            Locator active = page.locator("main tbody tr, main .ag-row").filter(new Locator.FilterOptions().setHasText(lastCode)).first().locator("input[type=checkbox]");
            active.click(new Locator.ClickOptions().setTimeout(8000));
            page.waitForTimeout(2000);
            return active.isChecked() ? "The record is still Active" : "";
        } catch (Exception e) { return "The Active box could not be switched off"; }
    }

    /** Finds the saved entry in the tree of the screens that have no table. */
    protected String findInTree(String text) {
        try {
            Locator entry = page.locator("main button").filter(new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*" + text.replace(" ", "\\s+") + "\\s*$"))).first();
            entry.waitFor(new Locator.WaitForOptions().setTimeout(15000).setState(com.microsoft.playwright.options.WaitForSelectorState.ATTACHED));
            entry.scrollIntoViewIfNeeded(new Locator.ScrollIntoViewIfNeededOptions().setTimeout(5000));
            return entry.innerText().replaceAll("\\s+", " ").trim();
        } catch (Exception e) { return ""; }
    }
}
