package com.kpj.pages.AncillaryServices_page.UserFeedback_page;

import com.kpj.pages.AncillaryServices_page.AncillaryScreen;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;

import java.util.regex.Pattern;

/** Ancillary Services &gt; User Feedback List (/ancillary/user-feedback; Add opens /ancillary/user-feedback/new). */
public class UserFeedbackListPage extends AncillaryScreen {
    public UserFeedbackListPage(Page page) { super(page); }

    @Override
    protected String routePath() { return "/ancillary/user-feedback"; }

    public boolean add() { return openForm("^\\s*Add User Feedback\\s*$", "/new"); }

    /**
     * "Search user" popup: searches by first name and selects the row that shows {@code wanted}, otherwise the first row.
     * @return the text of the selected row, or "" when no user could be selected
     */
    public String selectUser(String firstName, String wanted) {
        try {
            button(main(), "Search user").first().click(click());
            Locator d = dialog();
            d.getByRole(AriaRole.TEXTBOX).first().fill(firstName);
            button(d, "Search").first().click(click());
            Locator rows = d.locator("tbody tr").filter(new Locator.FilterOptions()
                    .setHas(page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName(Pattern.compile("Select")))));
            rows.first().waitFor(new Locator.WaitForOptions().setTimeout(20000));
            Locator row = rows.filter(new Locator.FilterOptions().setHasText(wanted)).first();
            if (row.count() == 0) row = rows.first();
            String text = oneLine(row.innerText()).replaceFirst("^Select\\s*", "");
            row.getByRole(AriaRole.BUTTON).first().click(click());
            page.waitForTimeout(3000);
            return text;
        } catch (Exception e) {
            if (page.getByRole(AriaRole.DIALOG).count() > 0) closeDialog();
            return "";
        }
    }

    /** Appends {@code text} to the feedback questions of the chosen template. @return false when there is nowhere to type */
    public boolean answer(String text) {
        try {
            Locator editor = main().locator("[contenteditable=true], textarea").first();
            editor.waitFor(new Locator.WaitForOptions().setTimeout(10000));
            editor.click(click());
            editor.press("Control+End");
            editor.press("Enter");
            editor.pressSequentially(text);
            return true;
        } catch (Exception e) { return false; }
    }
}
