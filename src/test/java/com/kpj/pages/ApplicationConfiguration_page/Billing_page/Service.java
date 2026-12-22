package com.kpj.pages.ApplicationConfiguration_page.Billing_page;

import com.kpj.pages.BasePage;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

import java.util.ArrayList;
import java.util.List;

/**
 * Application Configuration &gt; Billing &gt; <b>Service</b> — Page Object, rewritten against the
 * redesigned nHIS UI (nhistestl2.sancyberhad.com, Dec 2026).
 *
 * <p>Confirmed live: the sidebar's own "Search menu" matches many "Service" entries; the one matching the
 * old screen's field set (Service Code, Service Name, Group, Sub Group, Pricing Policy Details) is titled
 * "Service Master", reached by searching "Service Master" ({@code /inventory/config/service-master}) — NOT
 * "Service Item Master" ({@code /inventory/config/service-item-master}), which is an unrelated inventory-item
 * screen with different fields. The Add form ({@code /inventory/config/service-master/new}, header "New
 * Service") has {@code #se-code} (Service Code*), {@code #se-name} (Service Name*), THREE PrimeNG
 * {@code p-select} dropdowns in document order: Department (index 0, optional), Group (index 1, required),
 * Sub Group (index 2, required — cascades from Group; some Groups offer no Sub Group, confirmed live via a
 * "No results found" placeholder, so the code retries different Group ordinals), and a mandatory
 * Pricing Policy Details checkbox list (at least one must be ticked, e.g.
 * {@code input[aria-label^='Pricing policy ']}). A successful save shows the toast "Service Details Saved
 * Successfully" and returns to the list, an ag-Grid with columns Select/Action/Code/Service Name/Group
 * Name/Sub Group Name/Status/Approved to Use/Service Print Name, with per-column filter boxes including
 * {@code input[aria-label='Filter Code']}.</p>
 */
public class Service extends BasePage {

    public Service(Page page) { super(page); }

    public final List<String> problems = new ArrayList<>();
    public boolean ok() { return problems.isEmpty(); }

    public String lastCode = "", lastName = "";

    private static final String JS =
            "const norm=s=>(s||'').replace(/\\s+/g,' ').trim();"
          + "const vis=e=>!!e && !!(e.offsetWidth||e.offsetHeight||e.getClientRects().length);";

    private static final int DD_DEPARTMENT = 0, DD_GROUP = 1, DD_SUBGROUP = 2;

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
        Object href = page.evaluate("() => {" + JS + " const a=[...document.querySelectorAll(\"nav a[href='/inventory/config/service-master']\")].filter(vis)[0]; return a? a.getAttribute('href') : ''; }");
        return href == null ? "" : href.toString().toLowerCase();
    }

    public boolean navigateViaMenu() {
        String href = searchMenuFor("Service Master");
        if (href.isEmpty()) { problems.add("menu search for \"Service Master\" found no link"); return onScreen(); }
        try {
            page.locator("nav a[href='" + href + "']").first().click(new Locator.ClickOptions().setTimeout(6000));
        } catch (Exception e) { problems.add("the Service Master menu link could not be clicked"); }
        for (int i = 0; i < 60 && !onScreen(); i++) page.waitForTimeout(250);
        return onScreen();
    }

    public boolean onScreen() { return page.url().toLowerCase().matches(".*/inventory/config/service-master/?(\\?.*)?$"); }

    public boolean onForm() { return page.url().toLowerCase().contains("/inventory/config/service-master/new"); }

    public String currentScreen() { return page.url(); }

    // ---- the list ----------------------------------------------------------------------------------------------

    public void setRowsPerPageMax() { }

    /** Every row's full normalized text. */
    public List<String> existing() {
        Object r = page.evaluate("() => {" + JS + " const rows=[...document.querySelectorAll('.ag-row, table tbody tr')].filter(vis);"
                + " return rows.map(row => norm(row.textContent)); }");
        List<String> out = new ArrayList<>();
        if (r instanceof List) for (Object row : (List<?>) r) out.add(String.valueOf(row));
        return out;
    }

    /** Types {@code code} into the list's own "Filter Code" column filter and returns the matching rows'
     *  full text. */
    public List<String> searchByCode(String code) {
        try {
            Locator filter = page.locator("input[aria-label='Filter Code']");
            filter.first().click(new Locator.ClickOptions().setTimeout(5000));
            filter.first().fill(code, new Locator.FillOptions().setTimeout(5000));
        } catch (Exception e) { return new ArrayList<>(); }
        page.waitForTimeout(1500);
        return existing();
    }

    // ---- Add ---------------------------------------------------------------------------------------------

    public boolean clickAdd() {
        problems.clear();
        try {
            page.locator("a:has-text('Add'), button:has-text('Add')").first().click(new Locator.ClickOptions().setTimeout(6000));
        } catch (Exception e) { problems.add("the Add button could not be clicked"); return false; }
        for (int i = 0; i < 80 && !onForm(); i++) page.waitForTimeout(250);
        if (!onForm()) problems.add("the Service Master form did not open (" + page.url() + ")");
        return ok();
    }

    // ---- form ------------------------------------------------------------------------------------------------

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

    /** Fills Service Code + Service Name, searches Group ordinals starting at {@code groupOrdinal} for one
     *  whose Sub Group cascade actually offers an option, and ticks the first Pricing Policy checkbox.
     *  Returns a summary string. */
    public String fillDetails(int code_, int groupOrdinal) {
        problems.clear();
        String code = "SV" + (100000 + (int) (Math.random() * 900000));
        String name = "Test Service Automation " + (100000 + (int) (Math.random() * 900000));
        try {
            page.locator("#se-code").fill(code, new Locator.FillOptions().setTimeout(5000));
            page.locator("#se-name").fill(name, new Locator.FillOptions().setTimeout(5000));
        } catch (Exception e) { problems.add("Service Code / Service Name could not be filled"); return ""; }

        String group = "", subGroup = "";
        for (int attempt = 0; attempt < 15; attempt++) {
            group = pickDropdown(DD_GROUP, groupOrdinal + attempt, "Group");
            if (group.isEmpty()) break;
            subGroup = pickDropdown(DD_SUBGROUP, 1, "Sub Group");
            if (!subGroup.isEmpty()) break;
        }
        if (subGroup.isEmpty()) { problems.add("no Group offered a real Sub Group option"); return ""; }

        boolean ticked = false;
        try {
            Locator boxes = page.locator("input[type=checkbox][aria-label^='Pricing policy ']");
            if (boxes.count() > 0) { boxes.first().click(new Locator.ClickOptions().setTimeout(5000)); ticked = true; }
        } catch (Exception e) { /* fall through */ }
        if (!ticked) { problems.add("no Pricing Policy checkbox could be ticked"); return ""; }

        lastCode = code; lastName = name;
        page.waitForTimeout(300);
        return "Code=" + code + " | Name=" + name + " | Group=" + group + " | SubGroup=" + subGroup + " | Pricing Policy ticked";
    }

    // ---- submit ------------------------------------------------------------------------------------------------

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
