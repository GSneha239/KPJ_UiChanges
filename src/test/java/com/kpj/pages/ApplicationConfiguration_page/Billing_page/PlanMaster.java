package com.kpj.pages.ApplicationConfiguration_page.Billing_page;

import com.kpj.pages.BasePage;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

import java.util.ArrayList;
import java.util.List;

/**
 * Application Configuration &gt; Billing &gt; <b>Plan</b> — Page Object, rewritten against the redesigned
 * nHIS UI (nhistestl2.sancyberhad.com, Dec 2026).
 *
 * <p>Confirmed live: in this UI the screen is titled "Plan Master" and reached via the sidebar's own
 * "Search menu" box for "Plan" ({@code /billing/plans}). The Add form ({@code /billing/plans/new}, header
 * "New plan") has {@code #pl-code} (Plan Code*), {@code #pl-name} (Plan Name*), {@code #pl-copay} (Co-Pay%*),
 * {@code #pl-disc} (Discount%), and SIX PrimeNG {@code p-select} dropdowns in document order: <b>Location</b>
 * (index 0, required, 1 option), <b>Pricing Policy</b> (index 1, required, ~190 options), <b>Group</b>
 * (index 2, required, cascades Services), <b>Sub Group</b> (index 3, optional — not every Group has one;
 * shows a non-clickable "No results found" placeholder when empty), <b>Services</b> (index 4, required —
 * populated from Group regardless of Sub Group), <b>Class</b> (index 5, required). After filling the
 * cascade + Co-Pay/Discount, the form's own <b>Add</b> button (NOT the Submit button — a plain
 * {@code button}, not {@code button[type=submit]}) appends the row to a "Services" detail table; the
 * Submit button is ALSO a plain {@code button} (not {@code type=submit}) here, confirmed live. A successful
 * save shows the toast "Plan Saved Successfully" and returns to the list. The list renders as an
 * <b>ag-Grid</b> with columns Code, Description, Status, Edit; confirmed live with 0 existing rows and a
 * global filter box labelled {@code input[aria-label='Filter plans']}.</p>
 */
public class PlanMaster extends BasePage {

    public PlanMaster(Page page) { super(page); }

    public final List<String> problems = new ArrayList<>();
    public boolean ok() { return problems.isEmpty(); }

    public String lastCode = "", lastName = "";

    private static final String JS =
            "const norm=s=>(s||'').replace(/\\s+/g,' ').trim();"
          + "const vis=e=>!!e && !!(e.offsetWidth||e.offsetHeight||e.getClientRects().length);";

    private static final int DD_LOCATION = 0, DD_PRICING_POLICY = 1, DD_GROUP = 2, DD_SUBGROUP = 3, DD_SERVICES = 4, DD_CLASS = 5;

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
        Object href = page.evaluate("() => {" + JS + " const a=[...document.querySelectorAll(\"nav a[href='/billing/plans']\")].filter(vis)[0]; return a? a.getAttribute('href') : ''; }");
        return href == null ? "" : href.toString().toLowerCase();
    }

    public boolean navigateViaMenu() {
        String href = searchMenuFor("Plan");
        if (href.isEmpty()) { problems.add("menu search for \"Plan\" found no link"); return onScreen(); }
        try {
            page.locator("nav a[href='" + href + "']").first().click(new Locator.ClickOptions().setTimeout(6000));
        } catch (Exception e) { problems.add("the Plan menu link could not be clicked"); }
        for (int i = 0; i < 60 && !onScreen(); i++) page.waitForTimeout(250);
        return onScreen();
    }

    public boolean onScreen() { return page.url().toLowerCase().matches(".*/billing/plans/?(\\?.*)?$"); }

    public boolean onForm() { return page.url().toLowerCase().contains("/billing/plans/new"); }

    public String currentScreen() { return page.url(); }

    // ---- the list (ag-Grid) ----------------------------------------------------------------------------------

    public void setRowsPerPageMax() { }

    /** Every plan as {code, name}; columns are Code, Description, Status, Edit. */
    public List<String[]> existing() {
        Object r = page.evaluate("() => {" + JS + " const rows=[...document.querySelectorAll('.ag-row')];"
                + " return rows.map(row => { const tds=[...row.querySelectorAll('.ag-cell')].map(td=>norm(td.textContent)); return [tds[0]||'', tds[1]||'']; }); }");
        List<String[]> out = new ArrayList<>();
        if (r instanceof List) for (Object row : (List<?>) r) { List<?> c = (List<?>) row; out.add(new String[]{String.valueOf(c.get(0)), String.valueOf(c.get(1))}); }
        return out;
    }

    /** Types {@code code} into the list's own global filter box (confirmed live:
     *  {@code input[aria-label='Filter plans']}) and returns the matching rows. */
    public List<String[]> searchByCode(String code) {
        try {
            Locator filter = page.locator("input[aria-label='Filter plans']");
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
        if (!onForm()) problems.add("the Plan form did not open (" + page.url() + ")");
        return ok();
    }

    // ---- cascading dropdowns --------------------------------------------------------------------------------

    /** Open the {@code index}-th {@code .p-select} and click its {@code ordinal}-th REAL option (1-based,
     *  wrapping; skips a "No results found" placeholder). Returns the text picked, or "" if none available. */
    private String pickDropdown(int index, int ordinal, String what) {
        Locator trigger = page.locator("main .p-select").nth(index);
        try { trigger.click(new Locator.ClickOptions().setTimeout(6000)); }
        catch (Exception e) { problems.add("the " + what + " dropdown could not be opened"); return ""; }
        Locator options = page.locator("li[role=option]");
        int count = 0;
        for (int i = 0; i < 30 && count == 0; i++) { count = options.count(); if (count == 0) page.waitForTimeout(300); }
        if (count == 0) { problems.add("no options were available for " + what); return ""; }
        List<Integer> real = new ArrayList<>();
        for (int i = 0; i < count; i++) { String t = options.nth(i).textContent(); if (t != null && !t.trim().equalsIgnoreCase("No results found")) real.add(i); }
        if (real.isEmpty()) { try { page.keyboard().press("Escape"); } catch (Exception ignore) { } return ""; }
        int idx = real.get(((ordinal - 1) % real.size() + real.size()) % real.size());
        Locator chosen = options.nth(idx);
        String text = chosen.textContent();
        try { chosen.click(new Locator.ClickOptions().setTimeout(5000)); }
        catch (Exception e) { problems.add("the " + what + " option could not be clicked"); return ""; }
        page.waitForTimeout(500);
        return text == null ? "" : text.trim();
    }

    /** Fills Location (ordinal 1), Pricing Policy (ordinal 1), then searches Group ordinals starting at
     *  {@code groupOrdinal} for one whose Services cascade actually offers an option (Sub Group is read but
     *  not required to be non-empty), picks the first Service and Class, fills Co-Pay/Discount, then clicks
     *  the form's own Add to append the detail row. Returns a summary string. */
    public String fillCascade(int groupOrdinal, String copay, String discount) {
        problems.clear();
        String location = pickDropdown(DD_LOCATION, 1, "Location");
        String pricingPolicy = pickDropdown(DD_PRICING_POLICY, 1, "Pricing Policy");
        String group = "", subGroup = "", services = "", clazz = "";
        for (int attempt = 0; attempt < 15; attempt++) {
            group = pickDropdown(DD_GROUP, groupOrdinal + attempt, "Group");
            if (group.isEmpty()) break;
            subGroup = pickDropdown(DD_SUBGROUP, 1, "Sub Group");   // optional; "" when none offered
            services = pickDropdown(DD_SERVICES, 1, "Services");
            if (!services.isEmpty()) break;
        }
        clazz = services.isEmpty() ? "" : pickDropdown(DD_CLASS, 1, "Class");
        if (!clazz.isEmpty()) {
            try {
                page.locator("#pl-copay").fill(copay, new Locator.FillOptions().setTimeout(5000));
                page.locator("#pl-disc").fill(discount, new Locator.FillOptions().setTimeout(5000));
            } catch (Exception e) { problems.add("Co-Pay/Discount could not be filled"); }
        }
        boolean added = false;
        if (clazz != null && !clazz.isEmpty()) {
            try {
                page.locator("button:has-text('Add')").first().click(new Locator.ClickOptions().setTimeout(6000));
                added = true;
            } catch (Exception e) { problems.add("the form's own Add (service line) button could not be clicked"); }
            page.waitForTimeout(600);
        }
        return "Location=" + (location.isEmpty() ? "(none)" : location)
                + " | PricingPolicy=" + (pricingPolicy.isEmpty() ? "(none)" : pricingPolicy)
                + " | Group=" + (group.isEmpty() ? "(none)" : group)
                + " | SubGroup=" + (subGroup.isEmpty() ? "(none/optional)" : subGroup)
                + " | Services=" + (services.isEmpty() ? "(none)" : services)
                + " | Class=" + (clazz == null || clazz.isEmpty() ? "(none)" : clazz)
                + " | ServiceLineAdded=" + added;
    }

    public boolean fillCodeAndName(String code, String name) {
        problems.clear();
        lastCode = code; lastName = name;
        try {
            page.locator("#pl-code").fill(code, new Locator.FillOptions().setTimeout(5000));
            page.locator("#pl-name").fill(name, new Locator.FillOptions().setTimeout(5000));
        } catch (Exception e) { problems.add("Plan Code / Plan Name could not be filled"); return false; }
        page.waitForTimeout(300);
        return true;
    }

    // ---- submit ------------------------------------------------------------------------------------------------

    /** Click Submit — a plain {@code button}, not {@code type=submit}, confirmed live — and return the toast. */
    public String submitAndGetToast() {
        String toast = "";
        try {
            page.locator("button:has-text('Submit')").first().click(new Locator.ClickOptions().setTimeout(6000));
        } catch (Exception e) { problems.add("the Submit button could not be clicked"); return ""; }
        for (int i = 0; i < 60 && toast.isEmpty(); i++) {
            toast = readToast();
            if (toast.isEmpty()) page.waitForTimeout(250);
        }
        return toast;
    }

    private String readToast() {
        Object r = page.evaluate("() => {" + JS + " const t=[...document.querySelectorAll('.toast')].filter(vis)[0]; return t? norm(t.textContent) : ''; }");
        return r == null ? "" : r.toString();
    }
}
