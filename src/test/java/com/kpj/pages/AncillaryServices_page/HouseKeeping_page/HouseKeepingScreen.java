package com.kpj.pages.AncillaryServices_page.HouseKeeping_page;

import com.kpj.pages.AncillaryServices_page.MaintenanceScreen;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Response;
import com.microsoft.playwright.options.AriaRole;
import com.microsoft.playwright.options.LoadState;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.regex.Pattern;

/** Shared L2 behaviour of the House Keeping screens. */
public abstract class HouseKeepingScreen extends MaintenanceScreen {

    /** What a Save / Submit click produced: the message on screen and what the server answered. */
    public static final class Saved {
        public final String message, server;
        Saved(String message, String server) { this.message = message; this.server = server; }
    }

    protected HouseKeepingScreen(Page page) { super(page); }

    @Override protected String menuGroup() { return "House Keeping"; }

    @Override
    public String open() {
        String why = super.open();
        if (why.isEmpty()) settle();
        return why;
    }

    /** Waits for the screen's own requests to finish. */
    public void settle() {
        try { page.waitForLoadState(LoadState.NETWORKIDLE, new Page.WaitForLoadStateOptions().setTimeout(10000)); }
        catch (Exception ignore) { }
    }

    protected boolean until(BooleanSupplier condition, int ms) {
        try { page.waitForCondition(condition, new Page.WaitForConditionOptions().setTimeout(ms)); return true; }
        catch (Exception e) { return false; }
    }

    /**
     * The field that belongs to the label. The label is matched by a JAVASCRIPT regular expression, so it is escaped with
     * jsLiteral: Pattern.quote would produce \Q...\E, which a browser does not understand and which matches nothing.
     */
    @Override
    public Locator input(String label) {
        Pattern exact = Pattern.compile("^\\s*" + jsLiteral(label) + "\\s*\\*?\\s*$", Pattern.CASE_INSENSITIVE);
        Locator linked = main().getByLabel(exact);
        if (linked.count() > 0) return linked.first();
        return main().locator("label").filter(new Locator.FilterOptions().setHasText(exact)).first()
                .locator("xpath=ancestor::*[.//input or .//textarea][1]").locator("input,textarea").first();
    }

    /** @return what the box holds afterwards, or "" when it could not be filled (the reason is kept in {@link #problem}) */
    @Override
    public String enter(String label, String text) {
        problem = "";
        try {
            Locator box = input(label);
            box.click(click());
            box.press("Control+a");
            box.pressSequentially(text, new Locator.PressSequentiallyOptions().setDelay(30));
            box.press("Tab");
            page.keyboard().press("Escape");
            until(() -> text.equals(input(label).inputValue()), 3000);
            return input(label).inputValue();
        } catch (Exception e) { problem = label + ": " + e.getMessage(); return ""; }
    }

    public String problem = "";

    /** Chooses exactly {@code wanted} from a drop-down; never another option. @return "" when it is not offered */
    public String chooseExact(String label, String wanted) {
        if (!until(() -> realOptions(label).contains(wanted), 8000)) return "";
        return choose(label, wanted);
    }

    /** Cell texts of the data rows of a table (message rows such as "No activities" left out). */
    protected List<List<String>> cells(Locator table) {
        List<List<String>> out = new ArrayList<>();
        Locator rows = table.locator("tbody tr");
        for (int i = 0; i < rows.count(); i++) {
            List<String> row = new ArrayList<>();
            for (String s : rows.nth(i).locator("td").allInnerTexts()) row.add(s.trim());
            if (row.size() > 1) out.add(row);
        }
        return out;
    }

    /** Clicks Search and waits for the server's answer. @return "" when it answered normally, otherwise what went wrong */
    public String searchAndWait() {
        try {
            Response r = page.waitForResponse(x -> x.url().contains("/house-keeping/") && x.url().contains("/activities"),
                    new Page.WaitForResponseOptions().setTimeout(30000), () -> press("Search"));
            settle();
            return r.ok() ? "" : "the search returned HTTP " + r.status();
        } catch (Exception e) { return "no answer to the search (" + String.valueOf(e.getMessage()).split("\n")[0] + ")"; }
    }

    /** WRITE: clicks the button, answers Yes to a confirmation, then records the message and the server's answer. */
    public Saved write(String buttonName) {
        List<Response> sent = new ArrayList<>();
        Consumer<Response> listener = r -> {
            if (r.url().contains("/api/ancillary/") && !"GET".equals(r.request().method())) sent.add(r);
        };
        page.onResponse(listener);
        try {
            clearMessages();
            press(buttonName);
            Locator yes = page.getByRole(AriaRole.ALERTDIALOG).getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("Yes").setExact(true));
            until(() -> !sent.isEmpty() || yes.count() > 0, 2500);
            if (yes.count() > 0) yes.first().click(click());
            String message = feedback(15000);
            until(() -> !sent.isEmpty(), 3000);
            StringBuilder server = new StringBuilder();
            for (Response r : sent) {
                String body;
                try { body = r.text(); } catch (Exception e) { body = "(body not readable)"; }
                server.append(r.request().method()).append(' ').append(r.url().replaceFirst("^https?://[^/]+", "").replaceFirst("\\?.*$", ""))
                        .append(" -> ").append(r.status()).append(' ').append(body.length() > 300 ? body.substring(0, 300) : body).append(' ');
            }
            settle();
            return new Saved(message, sent.isEmpty() ? "No save request was sent to the server" : server.toString().trim());
        } finally { page.offResponse(listener); }
    }
}
