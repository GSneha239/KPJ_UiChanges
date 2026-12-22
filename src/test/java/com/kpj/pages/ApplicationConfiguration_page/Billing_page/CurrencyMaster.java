package com.kpj.pages.ApplicationConfiguration_page.Billing_page;

import com.kpj.pages.BasePage;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

import java.util.ArrayList;
import java.util.List;

/**
 * Application Configuration &gt; Billing &gt; <b>Currency Master</b> — Page Object, rewritten against the
 * redesigned nHIS UI (nhistestl2.sancyberhad.com, Dec 2026).
 *
 * <p>Confirmed live: reached via the sidebar's own "Search menu" box for "Currency Master"
 * ({@code /billing/currencies}). The Add form ({@code /billing/currencies/new}) has <b>Code</b>
 * ({@code #cu-code}), <b>Description</b> ({@code #cu-desc}), <b>Percentage</b> ({@code #cu-pct}),
 * <b>Higher Denomination</b> ({@code #cu-hi}), <b>Lower Denomination</b> ({@code #cu-lo}) and an optional
 * Attach Photo file input ({@code #cu-photo}) — confirmed live with a real save (toast "Currency Saved
 * Successfully"). Unlike most other screens in this module, Submit does NOT navigate away — the form stays
 * on {@code /currencies/new}, so the list must be reached explicitly via the form's own <b>Back</b> button.
 * The list is a small (3 rows confirmed live, no pagination) <b>ag-Grid</b> with columns Code, Description,
 * Percentage, Higher Denomination, Lower Denomination.</p>
 */
public class CurrencyMaster extends BasePage {

    public CurrencyMaster(Page page) { super(page); }

    public final List<String> problems = new ArrayList<>();
    public boolean ok() { return problems.isEmpty(); }

    public String lastCode = "", lastDescription = "", lastToast = "";

    private static final String JS =
            "const norm=s=>(s||'').replace(/\\s+/g,' ').trim();"
          + "const vis=e=>!!e && !!(e.offsetWidth||e.offsetHeight||e.getClientRects().length);";

    private static final String[] DESCRIPTIONS = {
            "Test Currency Peso", "Test Currency Baht", "Test Currency Rupiah", "Test Currency Dong",
            "Test Currency Kyat", "Test Currency Riel"
    };

    // ---- navigation ------------------------------------------------------------------------------------------

    private String searchMenuFor(String query) {
        Locator search = page.locator("input[aria-label='Search menu'], input[placeholder='Search menu']");
        boolean searchVisible = Boolean.TRUE.equals(page.evaluate("() => {" + JS
                + " const e=[...document.querySelectorAll(\"input[aria-label='Search menu'], input[placeholder='Search menu']\")][0]; return !!e && vis(e); }"));
        if (!searchVisible) {
            try {
                Locator toggle = page.locator("button[aria-label='Toggle menu']");
                if (toggle.count() > 0) toggle.first().click(new Locator.ClickOptions().setTimeout(5000));
            } catch (Exception ignore) { }
            page.waitForTimeout(400);
        }
        try {
            search.first().click(new Locator.ClickOptions().setTimeout(5000));
            search.first().fill(query, new Locator.FillOptions().setTimeout(5000));
        } catch (Exception e) { problems.add("the sidebar menu search box could not be used"); return ""; }
        page.waitForTimeout(600);
        Object href = page.evaluate("() => {" + JS + " const a=[...document.querySelectorAll(\"nav a[href='/billing/currencies']\")].filter(vis)[0]; return a? a.getAttribute('href') : ''; }");
        return href == null ? "" : href.toString().toLowerCase();
    }

    public boolean navigateViaMenu() {
        String href = searchMenuFor("Currency Master");
        if (href.isEmpty()) { problems.add("menu search for \"Currency Master\" found no link"); return onScreen(); }
        try {
            page.locator("nav a[href='" + href + "']").first().click(new Locator.ClickOptions().setTimeout(6000));
        } catch (Exception e) { problems.add("the Currency Master menu link could not be clicked"); }
        for (int i = 0; i < 60 && !onScreen(); i++) page.waitForTimeout(250);
        return onScreen();
    }

    public boolean onScreen() { return page.url().toLowerCase().matches(".*/billing/currencies/?(\\?.*)?$"); }

    public boolean onForm() { return page.url().toLowerCase().contains("/billing/currencies/new") && page.locator("#cu-code").count() > 0; }

    public String currentScreen() { return page.url(); }

    // ---- the list (ag-Grid) --------------------------------------------------------------------------------

    public List<String[]> existing() {
        Object r = page.evaluate("() => {" + JS + " const rows=[...document.querySelectorAll('.ag-row')];"
                + " return rows.map(row => { const tds=[...row.querySelectorAll('.ag-cell')].map(td=>norm(td.textContent)); return [tds[0]||'', tds[1]||'']; }); }");
        List<String[]> out = new ArrayList<>();
        if (r instanceof List) for (Object row : (List<?>) r) { List<?> c = (List<?>) row; out.add(new String[]{String.valueOf(c.get(0)), String.valueOf(c.get(1))}); }
        return out;
    }

    /** Types {@code code} into the list's own global filter box (confirmed live:
     *  {@code input[aria-label='Filter currencies']} — this screen has no per-column filter) and returns the
     *  matching rows — more reliable than scanning every page for a just-saved row. */
    public List<String[]> searchByCode(String code) {
        try {
            Locator filter = page.locator("input[aria-label='Filter currencies']");
            filter.first().click(new Locator.ClickOptions().setTimeout(5000));
            filter.first().fill(code, new Locator.FillOptions().setTimeout(5000));
        } catch (Exception e) { return new ArrayList<>(); }
        page.waitForTimeout(1200);
        return existing();
    }

    /** Confirmed live: Submit stays on the Add form; click the form's own Back to return to the list. */
    public boolean backToList() {
        try {
            page.locator("button:has-text('Back'), a:has-text('Back')").first().click(new Locator.ClickOptions().setTimeout(6000));
        } catch (Exception e) { problems.add("the Back button could not be clicked"); return false; }
        for (int i = 0; i < 60 && !onScreen(); i++) page.waitForTimeout(250);
        return onScreen();
    }

    // ---- Add ---------------------------------------------------------------------------------------------

    public boolean clickAdd() {
        problems.clear();
        try {
            page.locator("a:has-text('Add'), button:has-text('Add')").first().click(new Locator.ClickOptions().setTimeout(6000));
        } catch (Exception e) { problems.add("the Add button could not be clicked"); return false; }
        for (int i = 0; i < 80 && !onForm(); i++) page.waitForTimeout(250);
        if (!onForm()) problems.add("the Currency add form did not open (" + page.url() + ")");
        return ok();
    }

    // ---- fill ----------------------------------------------------------------------------------------------

    private boolean type(String id, String value, String what) {
        Locator in = page.locator("#" + id);
        try {
            in.scrollIntoViewIfNeeded();
            in.click(new Locator.ClickOptions().setTimeout(5000));
            in.fill("", new Locator.FillOptions().setTimeout(5000));
            in.pressSequentially(value, new Locator.PressSequentiallyOptions().setDelay(30));
        } catch (Exception e) { problems.add("the " + what + " could not be typed"); return false; }
        page.waitForTimeout(300);
        return true;
    }

    /** Fill a unique Code + Description, Percentage, Higher/Lower Denomination. {@code attempt} shifts
     *  Code/Description so a retry after "already exists" submits genuinely different details. */
    public String fillDetails(int attempt) {
        problems.clear();
        String code = "CU" + String.format("%06d", Math.abs((System.nanoTime() + attempt * 7919L) % 1000000));
        lastCode = code;
        lastDescription = DESCRIPTIONS[attempt % DESCRIPTIONS.length] + " " + ((System.currentTimeMillis() + attempt) % 100000);

        boolean okCode = type("cu-code", code, "Code");
        boolean okDesc = type("cu-desc", lastDescription, "Description");
        boolean okPct = type("cu-pct", "1.5", "Percentage");
        boolean okHi = type("cu-hi", "10", "Higher Denomination");
        boolean okLo = type("cu-lo", "1", "Lower Denomination");

        return "Code=" + (okCode ? code : "(failed)") + " | Description=" + (okDesc ? lastDescription : "(failed)")
                + " | Percentage=" + (okPct ? "1.5" : "(failed)") + " | Higher=" + (okHi ? "10" : "(failed)")
                + " | Lower=" + (okLo ? "1" : "(failed)");
    }

    // ---- submit ------------------------------------------------------------------------------------------------

    public String submitAndGetToast() {
        lastToast = "";
        try {
            page.locator("button[type=submit]:has-text('Submit')").first().click(new Locator.ClickOptions().setTimeout(6000));
        } catch (Exception e) { problems.add("the Submit button could not be clicked"); return ""; }
        for (int i = 0; i < 60 && lastToast.isEmpty(); i++) {
            lastToast = readToast();
            if (lastToast.isEmpty()) page.waitForTimeout(250);
        }
        return lastToast;
    }

    private String readToast() {
        Object r = page.evaluate("() => {" + JS + " const t=[...document.querySelectorAll('.toast')].filter(vis)[0]; return t? norm(t.textContent) : ''; }");
        return r == null ? "" : r.toString();
    }

    public boolean rejectedAsDuplicate() {
        String t = lastToast.toLowerCase();
        return t.contains("already") || t.contains("exist") || t.contains("duplicate");
    }

    public boolean saveSucceeded() {
        String t = lastToast.toLowerCase();
        return (t.contains("success") || t.contains("saved")) && !rejectedAsDuplicate();
    }
}
