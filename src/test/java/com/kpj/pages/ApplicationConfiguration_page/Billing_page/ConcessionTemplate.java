package com.kpj.pages.ApplicationConfiguration_page.Billing_page;

import com.kpj.pages.BasePage;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

import java.util.ArrayList;
import java.util.List;

/**
 * Application Configuration &gt; Billing &gt; <b>Concession Template</b> — Page Object, rewritten against
 * the redesigned nHIS UI (nhistestl2.sancyberhad.com, Dec 2026).
 *
 * <p>Confirmed live: reached via the sidebar's own "Search menu" box for "Concession Template"
 * ({@code /billing/concession-templates}) — note "Concession Manager List" and "Concession Reason" are
 * DIFFERENT, separate screens that also match a loose search for "Concession". The Add form
 * ({@code /billing/concession-templates/new}) has <b>Code</b> ({@code #ct-code}), <b>Description</b>
 * ({@code #ct-desc}), then a Groups section: a Group PrimeNG {@code p-select} + <b>Percentage</b>
 * ({@code #ct-pct}) and an inner "Add" button ({@code type="submit"}, confirmed live) that appends the row
 * to a running list; the outer, final submit button is <b>"Save"</b> (confirmed live to be {@code
 * type="button"}, NOT {@code type="submit"} — must be matched by text) and shows "Concession Template Saved
 * Successfully". The list renders as an <b>ag-Grid</b> with columns Action, Code, Description, Status —
 * confirmed live with a real save (CT111402 / "Test Concession 50891").</p>
 */
public class ConcessionTemplate extends BasePage {

    public ConcessionTemplate(Page page) { super(page); }

    public final List<String> problems = new ArrayList<>();
    public boolean ok() { return problems.isEmpty(); }

    public String lastCode = "", lastDescription = "", lastToast = "";

    private static final String JS =
            "const norm=s=>(s||'').replace(/\\s+/g,' ').trim();"
          + "const vis=e=>!!e && !!(e.offsetWidth||e.offsetHeight||e.getClientRects().length);";

    private static boolean isPlaceholder(String text) {
        return text == null || text.isEmpty() || text.trim().equalsIgnoreCase("No results found");
    }

    private static final String[] DESCRIPTIONS = {
            "Test Staff Concession", "Test Senior Concession", "Test Corporate Concession",
            "Test Loyalty Concession", "Test Promotional Concession", "Test Hardship Concession"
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
        Object href = page.evaluate("() => {" + JS + " const a=[...document.querySelectorAll(\"nav a[href='/billing/concession-templates']\")].filter(vis)[0]; return a? a.getAttribute('href') : ''; }");
        return href == null ? "" : href.toString().toLowerCase();
    }

    public boolean navigateViaMenu() {
        String href = searchMenuFor("Concession Template");
        if (href.isEmpty()) { problems.add("menu search for \"Concession Template\" found no link"); return onScreen(); }
        try {
            page.locator("nav a[href='" + href + "']").first().click(new Locator.ClickOptions().setTimeout(6000));
        } catch (Exception e) { problems.add("the Concession Template menu link could not be clicked"); }
        for (int i = 0; i < 60 && !onScreen(); i++) page.waitForTimeout(250);
        return onScreen();
    }

    public boolean onScreen() { return page.url().toLowerCase().matches(".*/billing/concession-templates/?(\\?.*)?$"); }

    public boolean onForm() { return page.url().toLowerCase().contains("/billing/concession-templates/new") && page.locator("#ct-code").count() > 0; }

    public String currentScreen() { return page.url(); }

    // ---- the list (ag-Grid) --------------------------------------------------------------------------------

    public List<String[]> existing() {
        Object r = page.evaluate("() => {" + JS + " const rows=[...document.querySelectorAll('.ag-row')];"
                + " return rows.map(row => { const tds=[...row.querySelectorAll('.ag-cell')].map(td=>norm(td.textContent)); return [tds[1]||'', tds[2]||'']; }); }");
        List<String[]> out = new ArrayList<>();
        if (r instanceof List) for (Object row : (List<?>) r) { List<?> c = (List<?>) row; out.add(new String[]{String.valueOf(c.get(0)), String.valueOf(c.get(1))}); }
        return out;
    }

    /** Types {@code code} into the list's own "Filter Code" column-filter box (confirmed live:
     *  {@code input[aria-label='Filter Code']}) and returns the matching rows — more reliable than scanning
     *  every page for a just-saved row. */
    public List<String[]> searchByCode(String code) {
        try {
            Locator filter = page.locator("input[aria-label='Filter Code']");
            filter.first().click(new Locator.ClickOptions().setTimeout(5000));
            filter.first().fill(code, new Locator.FillOptions().setTimeout(5000));
        } catch (Exception e) { return new ArrayList<>(); }
        page.waitForTimeout(1200);
        return existing();
    }

    // ---- Add ---------------------------------------------------------------------------------------------

    public boolean clickAdd() {
        problems.clear();
        try {
            page.locator("a:has-text('Add'), button:has-text('Add')").first().click(new Locator.ClickOptions().setTimeout(6000));
        } catch (Exception e) { problems.add("the Add button could not be clicked"); return false; }
        for (int i = 0; i < 80 && !onForm(); i++) page.waitForTimeout(250);
        if (!onForm()) problems.add("the Concession Template form did not open (" + page.url() + ")");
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

    /** Fill Code + Description, then pick the first real Group option ("Bed", confirmed live, if present),
     *  type a Percentage and click the inner Add to append the group/percentage row. {@code attempt} shifts
     *  Code/Description so a retry after "already exists" submits genuinely different details. */
    public String fillDetails(int attempt) {
        problems.clear();
        String code = "CT" + String.format("%06d", Math.abs((System.nanoTime() + attempt * 7919L) % 1000000));
        lastCode = code;
        lastDescription = DESCRIPTIONS[attempt % DESCRIPTIONS.length] + " " + ((System.currentTimeMillis() + attempt) % 100000);

        boolean okCode = type("ct-code", code, "Code");
        boolean okDesc = type("ct-desc", lastDescription, "Description");

        String group = "";
        try {
            Locator trigger = page.locator("main .p-select-dropdown").first();
            trigger.click(new Locator.ClickOptions().setTimeout(6000));
            Locator options = page.locator("li[role=option]");
            int count = 0;
            for (int i = 0; i < 30 && count == 0; i++) { count = options.count(); if (count == 0) page.waitForTimeout(300); }
            String bed = null;
            for (int i = 0; i < count; i++) {
                String t = options.nth(i).textContent();
                if (t != null && t.trim().equals("Bed")) { bed = t.trim(); options.nth(i).click(new Locator.ClickOptions().setTimeout(5000)); break; }
            }
            if (bed == null) {
                for (int i = 0; i < count; i++) {
                    String t = options.nth(i).textContent();
                    if (!isPlaceholder(t)) { group = t.trim(); options.nth(i).click(new Locator.ClickOptions().setTimeout(5000)); break; }
                }
            } else group = bed;
        } catch (Exception e) { problems.add("the Group dropdown could not be used"); }
        page.waitForTimeout(500);

        boolean okPct = type("ct-pct", "5", "Percentage");

        boolean okAdd = false;
        if (!group.isEmpty() && okPct) {
            try {
                page.locator("button:has-text('Add')").first().click(new Locator.ClickOptions().setTimeout(6000));
                page.waitForTimeout(600);
                okAdd = true;
            } catch (Exception e) { problems.add("the inner Add button could not be clicked"); }
        }

        return "Code=" + (okCode ? code : "(failed)") + " | Description=" + (okDesc ? lastDescription : "(failed)")
                + " | Group=" + (group.isEmpty() ? "(failed)" : group) + " | Percentage=" + (okPct ? "5" : "(failed)")
                + " | Row added=" + (okAdd ? "yes" : "(failed)");
    }

    // ---- submit ------------------------------------------------------------------------------------------------

    /** This screen's final submit is confirmed live to be {@code type="button"} and labeled "Save" (not
     *  "Submit"). */
    public String submitAndGetToast() {
        lastToast = "";
        try {
            page.locator("button:has-text('Save')").first().click(new Locator.ClickOptions().setTimeout(6000));
        } catch (Exception e) { problems.add("the Save button could not be clicked"); return ""; }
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
