package com.kpj.pages.ApplicationConfiguration_page.Billing_page;

import com.kpj.pages.BasePage;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

import java.util.ArrayList;
import java.util.List;

/**
 * Application Configuration &gt; Billing &gt; <b>Bill Template Master</b> — Page Object, rewritten against
 * the redesigned nHIS UI (nhistestl2.sancyberhad.com, Dec 2026).
 *
 * <p>Confirmed live: reached via the sidebar's own "Search menu" box for "Bill Template"
 * ({@code /billing/bill-templates}). The Add form ({@code /billing/bill-templates/new}) has <b>Code</b>
 * ({@code #bt-code}), <b>Template Name</b> ({@code #bt-desc}), <b>Print Name</b> ({@code #bt-print}), then
 * THREE cascading PrimeNG {@code p-select} dropdowns in document order — Group, Sub Group, Services — plus
 * <b>Quantity</b> ({@code #bt-qty}) and <b>Rate</b> ({@code #bt-rate}); clicking the form's own (inner)
 * <b>Add</b> button appends the line to a running list and updates <b>Total Template Amount</b>
 * ({@code #bt-tta}). <b>Remark</b> is {@code #bt-rem}. The outer <b>Submit</b> button is confirmed live to
 * be {@code type="button"} (NOT {@code type="submit"} like most other screens) — it must be matched by its
 * text. A successful save shows "Bill Template Saved Successfully" and returns to the list, which renders
 * as an <b>ag-Grid</b> (not {@code table.tbl}) with columns Action, Code, Template Name, Total Amount.</p>
 */
public class BillTemplateMaster extends BasePage {

    public BillTemplateMaster(Page page) { super(page); }

    public final List<String> problems = new ArrayList<>();
    public boolean ok() { return problems.isEmpty(); }

    public String lastCode = "", lastTemplateName = "", lastPrintName = "", lastToast = "";

    private static final String JS =
            "const norm=s=>(s||'').replace(/\\s+/g,' ').trim();"
          + "const vis=e=>!!e && !!(e.offsetWidth||e.offsetHeight||e.getClientRects().length);";

    /** Realistic bill template names — a Template Name reads as data a person would type, not "Auto <thing> <CODE>". */
    private static final String[] TEMPLATE_NAMES = {
            "Standard Consultation Package", "Basic Health Screening Package", "Minor Surgery Package",
            "Maternity Delivery Package", "Executive Health Checkup", "Diagnostic Imaging Package",
            "Physiotherapy Session Package", "Dental Care Package"
    };

    /** Print names shown on the printed bill — kept realistic too, paired index-for-index with the template name. */
    private static final String[] PRINT_NAMES = {
            "Consultation Package", "Health Screening", "Minor Surgery", "Delivery Package",
            "Executive Checkup", "Imaging Package", "Physiotherapy Package", "Dental Package"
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
        Object href = page.evaluate("() => {" + JS + " const a=[...document.querySelectorAll(\"nav a[href='/billing/bill-templates']\")].filter(vis)[0]; return a? a.getAttribute('href') : ''; }");
        return href == null ? "" : href.toString().toLowerCase();
    }

    public boolean navigateViaMenu() {
        String href = searchMenuFor("Bill Template");
        if (href.isEmpty()) { problems.add("menu search for \"Bill Template\" found no link"); return onScreen(); }
        try {
            page.locator("nav a[href='" + href + "']").first().click(new Locator.ClickOptions().setTimeout(6000));
        } catch (Exception e) { problems.add("the Bill Template Master menu link could not be clicked"); }
        for (int i = 0; i < 60 && !onScreen(); i++) page.waitForTimeout(250);
        return onScreen();
    }

    public boolean onScreen() { return page.url().toLowerCase().matches(".*/billing/bill-templates/?(\\?.*)?$"); }

    public boolean onForm() {
        return page.url().toLowerCase().contains("/billing/bill-templates/new") && page.locator("#bt-code").count() > 0;
    }

    // ---- the list (ag-Grid) --------------------------------------------------------------------------------

    /** Every bill template as {code, templateName}; columns are Action, Code, Template Name, Total Amount. */
    public List<String[]> existing() {
        Object r = page.evaluate("() => {" + JS + " const rows=[...document.querySelectorAll('.ag-row')];"
                + " return rows.map(row => { const tds=[...row.querySelectorAll('.ag-cell')].map(td=>norm(td.textContent)); return [tds[1]||'', tds[2]||'']; }); }");
        List<String[]> out = new ArrayList<>();
        if (r instanceof List) for (Object row : (List<?>) r) { List<?> c = (List<?>) row; out.add(new String[]{String.valueOf(c.get(0)), String.valueOf(c.get(1))}); }
        return out;
    }

    /** Types {@code code} into the list's own "Search Code" column-filter box (confirmed live:
     *  {@code input[aria-label='Search Code']}) and returns the matching rows — more reliable than scanning
     *  every page for a just-saved row. */
    public List<String[]> searchByCode(String code) {
        try {
            Locator filter = page.locator("input[aria-label='Search Code']");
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
            // Confirmed live: the "Add" control here is an <a routerlink> styled as a button, not a <button>.
            page.locator("a:has-text('Add'), button:has-text('Add')").first().click(new Locator.ClickOptions().setTimeout(6000));
        } catch (Exception e) { problems.add("the Add button could not be clicked"); return false; }
        for (int i = 0; i < 80 && !onForm(); i++) page.waitForTimeout(250);
        if (!onForm()) problems.add("the Bill Template form did not open (" + page.url() + ")");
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

    /** PrimeNG shows this literal text as a fake, non-clickable "option" when a dropdown's filtered list is empty. */
    private static boolean isPlaceholder(String text) {
        return text == null || text.isEmpty() || text.trim().equalsIgnoreCase("No results found");
    }

    /** Click the {@code index}-th dropdown trigger to open its panel; waits for at least one option to render.
     *  Returns the Locator for its options (count may still be 0 if the panel failed to open). */
    private Locator openDropdown(int index, String what) {
        Locator trigger = page.locator("main .p-select-dropdown").nth(index);
        try { trigger.click(new Locator.ClickOptions().setTimeout(6000)); }
        catch (Exception e) { problems.add("the " + what + " dropdown could not be opened"); }
        Locator options = page.locator("li[role=option]");
        for (int i = 0; i < 30 && options.count() == 0; i++) page.waitForTimeout(300);
        return options;
    }

    /** The text of every REAL (non-placeholder) option currently in {@code options} (panel already open). */
    private java.util.List<String> realTexts(Locator options) {
        java.util.List<String> texts = new ArrayList<>();
        int count = options.count();
        for (int i = 0; i < count; i++) {
            String t = options.nth(i).textContent();
            if (!isPlaceholder(t)) texts.add(t.trim());
        }
        return texts;
    }

    /** Click the option matching {@code text} exactly in the ALREADY-OPEN {@code options} panel — does NOT
     *  re-click the dropdown trigger (that would just toggle the open panel closed). */
    private boolean clickOptionByText(Locator options, String text, String what) {
        int count = options.count();
        for (int i = 0; i < count; i++) {
            String t = options.nth(i).textContent();
            if (t != null && t.trim().equals(text)) {
                try { options.nth(i).click(new Locator.ClickOptions().setTimeout(5000)); }
                catch (Exception e) { problems.add("the " + what + " option \"" + text + "\" could not be clicked"); return false; }
                page.waitForTimeout(500);
                return true;
            }
        }
        problems.add("the " + what + " option \"" + text + "\" was not found");
        return false;
    }

    /** Find a Group -> Sub Group -> Services chain that is fully real (not every Group has Sub Groups, and not
     *  every Sub Group has Services) — tries "Bed" first (confirmed live to have a full chain), then any other
     *  Group in order. Returns {group, subgroup, service} (each "" if none could be found). */
    private String[] findWorkingCascade() {
        Locator groupOptions = openDropdown(0, "Group");
        java.util.List<String> groups = realTexts(groupOptions);
        if (groups.isEmpty()) { problems.add("the Group dropdown had no real options"); return new String[]{"", "", ""}; }
        java.util.List<String> ordered = new ArrayList<>();
        if (groups.contains("Bed")) ordered.add("Bed");
        for (String g : groups) if (!g.equals("Bed")) ordered.add(g);

        for (int gi = 0; gi < Math.min(ordered.size(), 25); gi++) {
            String group = ordered.get(gi);
            Locator curGroupOptions = (gi == 0) ? groupOptions : openDropdown(0, "Group");
            if (!clickOptionByText(curGroupOptions, group, "Group")) continue;

            Locator subOptionsFirst = openDropdown(1, "Sub Group");
            java.util.List<String> subgroups = realTexts(subOptionsFirst);
            if (subgroups.isEmpty()) continue; // this Group has no Sub Groups - try the next Group
            for (int si = 0; si < Math.min(subgroups.size(), 10); si++) {
                String subgroup = subgroups.get(si);
                Locator curSubOptions = (si == 0) ? subOptionsFirst : openDropdown(1, "Sub Group");
                if (!clickOptionByText(curSubOptions, subgroup, "Sub Group")) continue;

                Locator svcOptions = openDropdown(2, "Services");
                java.util.List<String> services = realTexts(svcOptions);
                if (!services.isEmpty()) {
                    String svc = services.get(0);
                    if (clickOptionByText(svcOptions, svc, "Services")) return new String[]{group, subgroup, svc};
                }
            }
            System.out.println("BillTemplateMaster: Group '" + group + "' has " + subgroups.size() + " Sub Group(s) but none has a Service - trying the next Group");
        }
        problems.add("no Group/Sub Group had a full Services chain");
        return new String[]{"", "", ""};
    }

    /** Fill Code, Template Name, Print Name, then the Group -> Sub Group -> Services cascade. {@code attempt}
     *  shifts Code/Template Name/Print Name so a retry after "already exists" submits genuinely different
     *  details. */
    public String fillDetails(int attempt) {
        problems.clear();
        String code = "BT" + String.format("%06d", Math.abs((System.nanoTime() + attempt * 7919L) % 1000000));
        lastCode = code;
        lastTemplateName = TEMPLATE_NAMES[attempt % TEMPLATE_NAMES.length] + " " + ((System.currentTimeMillis() + attempt) % 100000);
        lastPrintName = PRINT_NAMES[attempt % PRINT_NAMES.length] + " " + ((System.currentTimeMillis() + attempt) % 100000);

        boolean okCode = type("bt-code", code, "Code");
        boolean okName = type("bt-desc", lastTemplateName, "Template Name");
        boolean okPrint = type("bt-print", lastPrintName, "Print Name");

        String[] cascade = findWorkingCascade();
        String group = cascade[0], subgroup = cascade[1], service = cascade[2];

        boolean okQty = type("bt-qty", "1", "Quantity");
        boolean okRate = type("bt-rate", "100", "Rate");

        return "Code=" + (okCode ? code : "(failed)") + " | TemplateName=" + (okName ? lastTemplateName : "(failed)")
                + " | PrintName=" + (okPrint ? lastPrintName : "(failed)")
                + " | Group=" + (group.isEmpty() ? "(none)" : group) + " | SubGroup=" + (subgroup.isEmpty() ? "(none)" : subgroup)
                + " | Services=" + (service.isEmpty() ? "(none)" : service)
                + " | Quantity=" + (okQty ? "1" : "(failed)") + " | Rate=" + (okRate ? "100" : "(failed)");
    }

    /** Click the form's own (inner) Add button to add the service line to the running list. Returns the new
     *  Total Template Amount, or "" if the line was not added. */
    public String addServiceLine() {
        Object before = page.evaluate("() => { const e=document.getElementById('bt-tta'); return e? e.value : ''; }");
        try {
            page.locator("main button:has-text('Add')").first().click(new Locator.ClickOptions().setTimeout(6000));
        } catch (Exception e) { problems.add("the inner Add button could not be clicked"); return ""; }
        page.waitForTimeout(600);
        Object after = page.evaluate("() => { const e=document.getElementById('bt-tta'); return e? e.value : ''; }");
        return after == null ? "" : after.toString();
    }

    // ---- submit ------------------------------------------------------------------------------------------------

    /** This screen's Submit is confirmed live to be {@code type="button"} (not {@code type="submit"}). */
    public String submitAndGetToast() {
        lastToast = "";
        try {
            page.locator("main button:has-text('Submit')").first().click(new Locator.ClickOptions().setTimeout(6000));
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
}
