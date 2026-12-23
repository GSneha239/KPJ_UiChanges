package com.kpj.pages.AncillaryServices_page.CSSD_page;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Response;
import com.microsoft.playwright.options.AriaRole;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The "Store indent" screen of the redesigned application, shared by the two CSSD indent menu entries: filters (dates, PrimeNG store
 * drop-downs, status radios), the "Indent list" table with its pager and the "Indent details" table.
 *
 * <p>READ-ONLY use: a row is selected only through its Indent number cell. The row's Select / Verify / Approve / Cancel / Force close check
 * boxes and the Modify button are never clicked.</p>
 */
public abstract class CssdIndentList extends CssdScreen {

    private static final Pattern ITEMS = Pattern.compile("(\\d+)\\s*-\\s*(\\d+)\\s*of\\s*(\\d+)\\s*items");

    protected CssdIndentList(Page page) { super(page); }

    @Override
    protected boolean listShown() {
        return main().getByLabel("From date", new Locator.GetByLabelOptions().setExact(true)).first().isVisible()
                && button(main(), "Search").isVisible() && table("indentnumber").isVisible();
    }

    /** Heading text reduced to lower-case letters and digits, so "Indent Date-Time" and "Indent date time" compare equal. */
    public static String key(String heading) { return heading == null ? "" : heading.toLowerCase().replaceAll("[^a-z0-9]", ""); }

    // ---------------------------------------------------------------- tables

    /** The table that has a column whose heading key is {@code headingKey}. */
    protected Locator table(String headingKey) {
        String words = headingKey.equals("indentnumber") ? "Indent number" : "Item code";
        return main().locator("table").filter(new Locator.FilterOptions().setHasText(Pattern.compile(words, Pattern.CASE_INSENSITIVE))).first();
    }

    public List<String> tableHeaders(String headingKey) {
        List<String> out = new ArrayList<>();
        for (String s : table(headingKey).locator("thead th").allTextContents()) if (!s.trim().isEmpty()) out.add(s.replaceAll("\\s+", " ").trim());
        return out;
    }

    /** Data rows of a table as heading-key -> text; rows that only hold a message are left out. */
    protected List<Map<String, String>> tableRows(String headingKey) {
        Object r = table(headingKey).evaluate("t => { const k=s=>(s||'').toLowerCase().replace(/[^a-z0-9]/g,'');"
                + " const heads=[...t.querySelectorAll('thead th')].map(h=>k(h.textContent));"
                + " return [...t.querySelectorAll('tbody tr')].map(tr=>[...tr.children]).filter(c=>c.length>2)"
                + "  .map(c=>c.map((td,i)=>[heads[i]||String(i), (td.innerText||'').replace(/\\s+/g,' ').trim()])); }");
        List<Map<String, String>> out = new ArrayList<>();
        for (Object row : (List<?>) r) {
            Map<String, String> m = new LinkedHashMap<>();
            for (Object cell : (List<?>) row) m.put(String.valueOf(((List<?>) cell).get(0)), String.valueOf(((List<?>) cell).get(1)));
            out.add(m);
        }
        return out;
    }

    /** Text the list shows in place of rows ("No records found"), or "". */
    public String emptyText() {
        Locator m = table("indentnumber").locator("tbody td");
        if (!tableRows("indentnumber").isEmpty() || m.count() == 0) return "";
        return m.first().innerText().trim();
    }

    // ---------------------------------------------------------------- pager

    private Locator pages() { return main().getByRole(AriaRole.NAVIGATION, new Locator.GetByRoleOptions().setName("Indent list pages")).first(); }

    /** {total items, page number}; -1 when unreadable. */
    public int[] counters() {
        String text = pages().innerText().replaceAll("\\s+", " ");
        Matcher total = ITEMS.matcher(text), page = Pattern.compile("(\\d+)\\s*/\\s*(\\d+)").matcher(text);
        return new int[]{total.find() ? Integer.parseInt(total.group(3)) : -1, page.find() ? Integer.parseInt(page.group(1)) : -1};
    }

    public Locator pageButton(String name) { return button(pages(), name).first(); }

    // ---------------------------------------------------------------- filters

    private Locator radioLabel(String label) {
        return main().locator("label").filter(new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*" + label + "\\s*$", Pattern.CASE_INSENSITIVE))).first();
    }

    private Locator radio(String label) { return main().getByRole(AriaRole.RADIO, new Locator.GetByRoleOptions().setName(Pattern.compile("^" + label + "$", Pattern.CASE_INSENSITIVE))).first(); }

    /** Ticks a status radio. @return the value of the radio that is now ticked */
    public String chooseRadio(String label) {
        radioLabel(label).click(click());
        page.waitForTimeout(300);
        Object v = page.evaluate("() => { const r=document.querySelector('main input[type=radio]:checked'); return r ? r.value : ''; }");
        return String.valueOf(v);
    }

    public boolean radioChecked(String label) { return radio(label).isChecked(); }

    public boolean radioShown(String label) { return radioLabel(label).isVisible(); }

    // ---------------------------------------------------------------- calls

    /** Runs {@code action} and waits for the indent list call. */
    protected Call listCall(int timeoutMs, Runnable action) { return await("/inventory/store-indent/indents", action); }

    public Call search(int timeoutMs) {
        Call c = listCall(timeoutMs, () -> button(main(), "Search").click(click()));
        page.waitForTimeout(800);
        return c;
    }

    /** A pager button: the list call it sends, or an unfired call when the button is disabled / sends nothing. */
    protected Call turn(String name, int timeoutMs) {
        Call c = new Call();
        Locator b = pageButton(name);
        if (!b.isEnabled()) { c.error = name + " is disabled"; return c; }
        try {
            Response r = page.waitForResponse(x -> x.url().contains("/inventory/store-indent/indents"),
                    new Page.WaitForResponseOptions().setTimeout(Math.min(timeoutMs, 15000)), () -> b.click(click()));
            c.status = r.status();
            c.url = r.url();
            c.request = r.url();
        } catch (Exception e) { c.error = firstLine(e); }
        page.waitForTimeout(800);
        return c;
    }

    /** Value of the first query parameter whose name matches {@code nameRegex}, or "". */
    public static String query(String url, String nameRegex) {
        if (url == null) return "";
        Matcher m = Pattern.compile("[?&]([^=&]+)=([^&]*)").matcher(url);
        while (m.find()) if (m.group(1).matches("(?i)" + nameRegex)) return m.group(2);
        return "";
    }
}
