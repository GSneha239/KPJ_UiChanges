package com.kpj.pages.newui;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

/** Common controls of the redesigned nHIS UI (PrimeNG dropdowns, confirm dialogs, toasts). */
public class NewUi {

    public final Page page;

    public NewUi(Page page) { this.page = page; }

    /** Signs in. The server limits sign-ins ("Too many sign-in attempts. Please wait a minute and try again."): the test then waits as asked and tries again. */
    public void login(String base, String user, String pass) {
        for (int attempt = 1; ; attempt++) {
            page.navigate(base + "/login");
            page.getByPlaceholder("Enter your login name").fill(user);
            page.getByPlaceholder("Case-sensitive").fill(pass);
            page.locator("button[type=submit]").click();
            Locator refused = page.getByText("Too many sign-in attempts");
            for (int i = 0; i < 120 && page.url().contains("/login") && refused.count() == 0; i++) page.waitForTimeout(500);
            if (!page.url().contains("/login")) return;
            if (refused.count() == 0) throw new IllegalStateException("Sign-in did not finish within 60 seconds; the login page still shows");
            if (attempt == 5) throw new IllegalStateException("Sign-in refused " + attempt + " times: Too many sign-in attempts");
            System.out.println("NewUi: too many sign-in attempts, waiting 70 seconds before try " + (attempt + 1));
            page.waitForTimeout(70000);
        }
    }

    /** Opens a screen without reloading the app, the way a side-menu click does. */
    public void go(String path) {
        page.evaluate("p => { history.pushState({},'',p); dispatchEvent(new PopStateEvent('popstate')); }", path);
        page.waitForTimeout(3500);
    }

    /** Opens a screen the way a user does: expand the side-menu group, click the link. Falls back to {@link #go} if the link is missing. */
    public void openMenu(String group, String href) {
        try {
            if (page.locator("a[href='" + href + "']:visible").count() == 0)
                page.locator("button:has-text('" + group + "')").filter(new Locator.FilterOptions().setHasText(group)).first().click();
            page.locator("a[href='" + href + "']").first().click();
            page.waitForTimeout(3500);
        } catch (Exception e) {
            System.out.println("openMenu " + group + " -> " + href + " failed (" + String.valueOf(e.getMessage()).split("\\R")[0] + "); opening by route");
            go(href);
        }
    }

    /**
     * Chooses a date with the calendar popup - dates are never typed. Opens the popup from the field, steps the month with
     * the Previous/Next Month buttons and clicks the (enabled, in-month) day cell.
     */
    public void pickDate(String id, java.time.LocalDate target) {
        for (int tries = 0; ; tries++) {
            try { pickDateOnce(id, target); return; }
            catch (com.microsoft.playwright.PlaywrightException e) {
                // the calendar closed or changed under us: close it and pick again
                if (tries >= 2) throw e;
                page.keyboard().press("Escape");
                page.waitForTimeout(1000);
            }
        }
    }

    private void pickDateOnce(String id, java.time.LocalDate target) {
        page.locator("#" + id).scrollIntoViewIfNeeded();
        Locator panel = page.locator(".p-datepicker-panel:visible").last();
        for (int attempt = 0; ; attempt++) {
            page.locator("#" + id).click();
            try {
                panel.locator(".p-datepicker-select-year").waitFor(new Locator.WaitForOptions().setTimeout(6000));
                break;
            } catch (com.microsoft.playwright.PlaywrightException e) {
                // the calendar did not open: close whatever is there and click the box again
                if (attempt >= 2) throw e;
                page.keyboard().press("Escape");
                page.waitForTimeout(800);
            }
        }
        for (int i = 0; i < 36; i++) {
            java.time.YearMonth shown = java.time.YearMonth.of(
                    Integer.parseInt(panel.locator(".p-datepicker-select-year").innerText(new Locator.InnerTextOptions().setTimeout(5000)).trim()),
                    monthNo(panel.locator(".p-datepicker-select-month").innerText().trim()));
            int diff = java.time.YearMonth.from(target).compareTo(shown);
            if (diff == 0) break;
            panel.locator("button[aria-label='" + (diff > 0 ? "Next Month" : "Previous Month") + "']").click();
            page.waitForTimeout(250);
        }
        Locator day = panel.locator("td.p-datepicker-day-cell:not(.p-datepicker-other-month) span.p-datepicker-day:not(.p-disabled)")
                .filter(new Locator.FilterOptions().setHasText(java.util.regex.Pattern.compile("^\\s*" + target.getDayOfMonth() + "\\s*$")));
        if (day.count() == 0) throw new IllegalStateException("Day " + target + " is not selectable in the calendar popup");
        day.first().click();
        page.waitForTimeout(500);
    }

    private static int monthNo(String name) {
        for (java.time.Month m : java.time.Month.values())
            if (m.getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.ENGLISH).equalsIgnoreCase(name)
                    || m.getDisplayName(java.time.format.TextStyle.SHORT, java.util.Locale.ENGLISH).equalsIgnoreCase(name)) return m.getValue();
        throw new IllegalStateException("Unknown month in the calendar header: " + name);
    }

    public void type(String id, String value) {
        Locator f = page.locator("#" + id);
        f.click();
        f.press("Control+a");
        f.pressSequentially(value);
        f.press("Tab");
    }

    private Locator options() { return page.locator(".p-select-option:visible, .p-select-empty-message:visible"); }

    /** Escape only when a list is open: on a popup form Escape would close the popup itself. */
    private void closeDropdown() {
        if (page.locator(".p-select-overlay:visible").count() == 0) return;
        page.keyboard().press("Escape");
        // wait out the closing animation, or the next open reads the old list
        for (int i = 0; i < 20 && page.locator(".p-select-overlay:visible").count() > 0; i++) page.waitForTimeout(100);
    }

    private void openDropdown(String id) {
        closeDropdown();
        page.locator("#" + id).click();
        try {
            options().first().waitFor(new Locator.WaitForOptions().setTimeout(8000));
        } catch (Exception ignore) { }
    }

    public java.util.List<String> optionTexts(String id) {
        openDropdown(id);
        java.util.List<String> out = options().allInnerTexts();
        closeDropdown();
        return out;
    }

    /** Picks the option with this text (case-insensitive) in a PrimeNG dropdown. */
    public void select(String id, String text) {
        openDropdown(id);
        Locator o = options().filter(new Locator.FilterOptions().setHasText(
                java.util.regex.Pattern.compile("^\\s*" + text.replaceAll("([^A-Za-z0-9 ])", "\\\\$1") + "\\s*$", java.util.regex.Pattern.CASE_INSENSITIVE)));
        if (o.count() == 0) {
            String all = options().allInnerTexts().stream().limit(20).toList().toString();
            closeDropdown();
            throw new IllegalStateException("No option '" + text + "' in #" + id + ": " + all);
        }
        o.first().click();
        page.waitForTimeout(700);
    }

    /** Picks the first option; returns "" when the list is empty. */
    public String pickFirst(String id) {
        openDropdown(id);
        if (options().count() == 0 || options().first().innerText().toLowerCase().matches("(?s).*no (results|data|options).*")) {
            closeDropdown();
            return "";
        }
        options().first().click();
        page.waitForTimeout(700);
        return text(id);
    }

    public String text(String id) { return page.locator("#" + id).innerText().trim(); }

    public String popups() {
        return String.valueOf(page.evaluate("() => [...document.querySelectorAll('[role=dialog],[role=alertdialog],[role=alert],[role=status],[class*=toast]')]"
                + ".filter(e=>e.getClientRects().length).map(e=>e.innerText.replace(/\\s+/g,' ').trim()).filter(Boolean).map(t=>t.slice(0,300)).join(' || ')"));
    }

    /** Waits until a toast / dialog contains the text (case-insensitive). */
    public boolean waitPopup(String part, int ms) {
        for (int i = 0; i < ms / 300; i++) {
            if (popups().toLowerCase().contains(part.toLowerCase())) return true;
            page.waitForTimeout(300);
        }
        return false;
    }

    public boolean press(String button) {
        Locator b = page.locator("[role=dialog]:visible button, [role=alertdialog]:visible button")
                .filter(new Locator.FilterOptions().setHasText(java.util.regex.Pattern.compile("^\\s*" + button + "\\s*$")));
        if (b.count() == 0) return false;
        b.last().click();
        return true;
    }

    public String missingChip() {
        Locator chip = page.locator("button:visible").filter(new Locator.FilterOptions().setHasText("missing"));
        return chip.count() > 0 ? chip.first().innerText().trim() : "";
    }
}
