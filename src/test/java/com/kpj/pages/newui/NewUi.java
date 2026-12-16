package com.kpj.pages.newui;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

/** Common controls of the redesigned nHIS UI (PrimeNG dropdowns, confirm dialogs, toasts). */
public class NewUi {

    public final Page page;

    public NewUi(Page page) { this.page = page; }

    public void login(String base, String user, String pass) {
        page.navigate(base + "/login");
        page.getByPlaceholder("Enter your login name").fill(user);
        page.getByPlaceholder("Case-sensitive").fill(pass);
        page.locator("button[type=submit]").click();
        page.waitForURL(u -> !u.contains("/login"), new Page.WaitForURLOptions().setTimeout(60000));
    }

    /** Opens a screen without reloading the app, the way a side-menu click does. */
    public void go(String path) {
        page.evaluate("p => { history.pushState({},'',p); dispatchEvent(new PopStateEvent('popstate')); }", path);
        page.waitForTimeout(3500);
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
        if (o.count() == 0) throw new IllegalStateException("No option '" + text + "' in #" + id + ": " + options().allInnerTexts().stream().limit(20).toList());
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
