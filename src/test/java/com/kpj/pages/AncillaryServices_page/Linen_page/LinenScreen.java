package com.kpj.pages.AncillaryServices_page.Linen_page;

import com.kpj.pages.AncillaryServices_page.CSSD_page.CssdScreen;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * What the Linen screens of the redesigned (L2) application share. The drop-downs, grids, messages and read-only guard are the ones of
 * {@link CssdScreen}; only the menu path (Ancillary Services &gt; Linen) differs.
 */
public abstract class LinenScreen extends CssdScreen {

    protected LinenScreen(Page page) { super(page); }

    /**
     * Whether Save / Submit may create real records. -Ddevhis.allowSave (or DEVHIS_ALLOWSAVE) = true / false decides; when neither is set,
     * writing is on for the L2 test environment only.
     */
    public static boolean allowSave(String baseUrl) {
        String v = System.getProperty("devhis.allowSave");
        if (v == null || v.isBlank()) v = System.getenv("DEVHIS_ALLOWSAVE");
        if (v != null && !v.isBlank()) return "true".equalsIgnoreCase(v.trim());
        return String.valueOf(baseUrl).contains("//nhistestl2.");
    }

    /** The text of the screen's main heading. */
    public String heading() {
        try { return main().getByRole(AriaRole.HEADING).first().innerText().trim(); } catch (Exception e) { return ""; }
    }

    @Override
    protected boolean listShown() { return main().getByRole(AriaRole.HEADING).first().isVisible(); }

    @Override
    public String open() {
        Locator link = page.locator("a[href='" + routePath() + "']").first();
        Locator toggle = page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Toggle menu"));
        try { toggle.first().waitFor(new Locator.WaitForOptions().setTimeout(45000)); }
        catch (Exception e) { return "the application header did not appear (" + firstLine(e) + ")"; }
        String why = "";
        for (int attempt = 1; attempt <= 3; attempt++) {
            if (onList()) return "";
            try {
                if (!link.isVisible()) {
                    if (!menuButton("Ancillary Services").isVisible()) { toggle.first().click(click()); page.waitForTimeout(600); }
                    if (!menuButton("Linen").isVisible()) { menuButton("Ancillary Services").click(click()); page.waitForTimeout(600); }
                    if (!link.isVisible()) { menuButton("Linen").click(click()); page.waitForTimeout(600); }
                }
                link.click(click());
            } catch (Exception e) { why = "the menu could not be used (" + firstLine(e) + ")"; continue; }
            if (waitForList(45000)) { page.waitForTimeout(2000); return ""; }
            why = "after the click the screen is " + page.url();
        }
        return why;
    }

    // ---------------------------------------------------------------- buttons, fields

    public boolean hasButton(String name) { return button(main(), name).first().isVisible(); }

    public boolean press(String name) {
        try { button(main(), name).first().click(click()); } catch (Exception e) { return false; }
        page.waitForTimeout(1500);
        return true;
    }

    private static Pattern labelled(String label) { return Pattern.compile("^\\s*" + Pattern.compile("([()\\[\\].?+*])").matcher(label).replaceAll("\\\\$1") + "\\s*\\*?\\s*$", Pattern.CASE_INSENSITIVE); }

    public Locator box(String label) { return main().getByLabel(labelled(label)).first(); }

    public boolean shown(String label) { return box(label).isVisible(); }

    public String value(String label) { return box(label).inputValue(); }

    /** Types into a box, key by key. @return what the box then holds */
    public String type(String label, String text) {
        Locator b = box(label);
        b.click(click());
        b.fill("");
        if (!text.isEmpty()) b.pressSequentially(text, new Locator.PressSequentiallyOptions().setDelay(30));
        page.waitForTimeout(300);
        return b.inputValue();
    }

    public String date(String label, String value) { return setDateBox(label, value); }

    /** The visible field labels of the screen. */
    public List<String> labels() {
        List<String> out = new ArrayList<>();
        for (String s : main().locator("label").allInnerTexts()) if (!s.isBlank()) out.add(s.replaceAll("\\s+", " ").trim());
        return out;
    }

    public List<String> options(String label) {
        List<String> out = new ArrayList<>();
        for (String s : selectByLabel(label).locator("option").allTextContents()) out.add(s.trim());
        return out;
    }

    public String choose(String label, String option) { return chooseOption(selectByLabel(label), option); }

    public String selected(String label) {
        return String.valueOf(selectByLabel(label).evaluate("s => s.selectedIndex<0 ? '' : s.options[s.selectedIndex].textContent.trim()"));
    }

    // ---------------------------------------------------------------- tables

    /** Rows of the n-th plain table of the screen as heading-key -> value; a repeated heading in the cell is dropped. */
    public List<Map<String, String>> tableRows(int n) {
        Locator t = main().locator("table").nth(n);
        if (t.count() == 0) return new ArrayList<>();
        List<Map<String, String>> out = new ArrayList<>();
        for (Map<String, String> row : readRows(t)) {
            Map<String, String> m = new LinkedHashMap<>();
            row.forEach((k, v) -> {
                String rest = v;
                int i = 0, j = 0;
                String low = v.toLowerCase();
                while (i < low.length() && j < k.length()) {
                    if (low.charAt(i) == k.charAt(j)) j++;
                    else if (Character.isLetterOrDigit(low.charAt(i))) break;
                    i++;
                }
                if (!k.isEmpty() && j == k.length() && i < v.length() && Character.isWhitespace(v.charAt(i))) rest = v.substring(i).trim();
                m.put(k, rest);
            });
            out.add(m);
        }
        return out;
    }

    // ---------------------------------------------------------------- AG grid lists

    /** Column headings of the n-th AG grid. */
    public List<String> headers(int grid) {
        List<String> out = new ArrayList<>();
        for (String s : main().locator(GRID).nth(grid).locator(".ag-header-cell[col-id]").allInnerTexts()) if (!s.isBlank()) out.add(s.replaceAll("\\s+", " ").trim());
        return out;
    }

    public int rowCount(int grid) { return main().locator(GRID).nth(grid).locator(".ag-center-cols-container .ag-row").count(); }

    public int filterIcons(int grid) { return main().locator(GRID).nth(grid).locator(".ag-header-cell-filter-button, .ag-header-cell-menu-button, .ag-floating-filter").count(); }

    public void clickFirstRow(int grid) {
        main().locator(GRID).nth(grid).locator(".ag-center-cols-container .ag-row").first().locator(".ag-cell").first().click(click());
        page.waitForTimeout(3000);
    }

    public String text() { return main().innerText(); }

    /** Messages of the last action together with any inline validation text. */
    public String feedback(int waitMs) {
        List<String> out = new ArrayList<>(messages(waitMs));
        for (String s : main().locator(".p-error, .invalid-feedback, [class*=error-text], [class*=field-error]").allInnerTexts()) if (!s.isBlank()) out.add(s.trim());
        return String.join("; ", out);
    }

    // ---------------------------------------------------------------- New / Save

    /** WRITE: clicks Save, answers Yes to a confirmation. @return the messages shown */
    public String save() {
        clearMessages();
        button(main(), "Save").last().click(click());
        Locator ask = page.getByRole(AriaRole.ALERTDIALOG).filter(new Locator.FilterOptions().setHasText(Pattern.compile("\\?"))).last();
        try {
            ask.waitFor(new Locator.WaitForOptions().setTimeout(2500));
            button(ask, "Yes").click(click());
        } catch (Exception none) { }
        return feedback(15000);
    }

    /** Whether a message reports a successful save. */
    public static boolean saved(String message) {
        String m = String.valueOf(message).toLowerCase();
        return (m.contains("success") || m.contains("saved")) && !m.contains("not saved") && !m.contains("unsuccess");
    }

    /** Suggestions of an autocomplete box (native drop-down options do not count). */
    public Locator suggestions() { return page.locator("[role=listbox] [role=option]"); }

    /** Types into an autocomplete box and takes the first suggestion. @return false when none is offered */
    public boolean pickItem(String label, String text, int timeoutMs) {
        type(label, text);
        try { suggestions().first().waitFor(new Locator.WaitForOptions().setTimeout(timeoutMs)); }
        catch (Exception e) { return false; }
        suggestions().first().click(click());
        page.waitForTimeout(800);
        return true;
    }

    /** Whether the field's label is marked mandatory: a "*" in its text or drawn by style, or a required control. */
    public boolean mandatory(String label) {
        return Boolean.TRUE.equals(page.evaluate("name => [...document.querySelectorAll('main label')].some(l => { "
                + "if (l.textContent.replace(/[*\\s\\u00a0]+/g,' ').trim() !== name) return false; "
                + "const nodes=[l, ...l.querySelectorAll('*')]; "
                + "const star = nodes.some(n => (getComputedStyle(n,'::after').content||'').includes('*') || (getComputedStyle(n,'::before').content||'').includes('*')); "
                + "const c = l.control || (l.parentElement && l.parentElement.querySelector('select,input,textarea')); "
                + "return star || l.textContent.includes('*') || !!(c && (c.required || c.getAttribute('aria-required')==='true')) || /required/i.test(l.className); })", label));
    }
}
