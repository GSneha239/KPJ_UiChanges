package com.kpj.tests.Ip;

import com.microsoft.playwright.Locator;

/** Application Configuration > General Configuration masters on the redesigned UI. Each run creates one REAL record. */
public abstract class GeneralMasterUiBase extends IpUiBase {

    private final String path;
    /** Five digits that make this run's code and name unique. */
    protected final String stamp = String.format("%05d", System.currentTimeMillis() / 1000 % 100000);

    protected GeneralMasterUiBase(String id, String title, String path) {
        super(id, title, path, "General Configuration");
        this.path = path;
    }

    @Override
    protected String area() { return "Application Configuration"; }

    protected String mainText() { return page.locator("main#main").innerText().replaceAll("\\s+", " "); }

    /** The list is shown with its search box; returns the "N of N" count, or "". */
    protected String listCount() {
        page.waitForTimeout(2500);
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("(\\d+) of (\\d+)").matcher(mainText());
        return m.find() ? m.group() : "";
    }

    protected boolean checkList() {
        String count = listCount();
        boolean ok = page.locator("main input[type=search]:visible").count() > 0 && !count.isEmpty();
        check("List screen", "Look at the list and its search box", "The list is shown", ok ? count + " records" : "No list: " + mainText().substring(0, Math.min(150, mainText().length())), ok);
        return ok;
    }

    protected boolean openAdd(String field) {
        page.locator("main button:visible").filter(new Locator.FilterOptions().setHasText(java.util.regex.Pattern.compile("^\\s*\\+?\\s*Add\\s*$"))).first().click();
        boolean ok = true;
        try { page.locator(field).first().waitFor(new Locator.WaitForOptions().setTimeout(10000)); } catch (RuntimeException e) { ok = false; }
        page.waitForTimeout(1500);
        check("Click Add", "Click Add", "The entry form opens", ok ? "Form opened " + page.url().replaceFirst("https?://[^/]+", "") : "No form opened", ok);
        return ok;
    }

    /** Opens the form's dropdown number {@code at} and returns its option rows (none when it has no values). */
    private Locator open(int at) {
        Locator items = page.locator("li[role=option]:visible");
        for (int attempt = 0; attempt < 3 && items.count() == 0; attempt++) {
            page.locator("main p-select").nth(at).click();
            try { items.first().waitFor(new Locator.WaitForOptions().setTimeout(4000)); } catch (RuntimeException ignore) { }
        }
        return items;
    }

    private void shut() {
        if (page.locator("li[role=option]:visible, .p-select-overlay:visible").count() > 0) page.keyboard().press("Escape");
        page.waitForTimeout(500);
    }

    /**
     * Chooses the form's dropdowns one after another (they are in the order of {@code labels}), each filling the next, backtracking until
     * every one has a value; "Malaysia" is tried first. Returns the chosen texts, or null when no combination exists.
     */
    protected java.util.List<String> cascade(String... labels) {
        java.util.List<String> picked = new java.util.ArrayList<>();
        return cascade(labels, 0, picked) ? picked : null;
    }

    private boolean cascade(String[] labels, int at, java.util.List<String> picked) {
        if (at == labels.length) return true;
        page.waitForTimeout(1200);
        java.util.List<String> texts = open(at).allInnerTexts();
        java.util.List<String> order = new java.util.ArrayList<>();
        for (String t : texts) if (t.trim().toLowerCase().startsWith("malaysia")) { order.add(t.trim()); break; }
        for (String t : texts) if (order.size() < 20 && !t.isBlank() && !t.contains("Select") && !t.contains("No results") && !order.contains(t.trim())) order.add(t.trim());
        if (order.isEmpty()) shut();
        for (String t : order) {
            // by position: option names hold characters a text pattern would misread
            open(at).nth(texts.stream().map(String::trim).toList().indexOf(t)).click();
            page.waitForTimeout(500);
            picked.add(t);
            if (cascade(labels, at + 1, picked)) return true;
            shut();
            picked.remove(picked.size() - 1);
        }
        return false;
    }

    protected String type(String css, String value) {
        Locator f = page.locator(css).first();
        f.fill(value);
        f.press("Tab");
        return f.inputValue();
    }

    protected void submit() { submit("Submit"); }

    /** Clicks the form's save button ({@code label}) and checks the message. */
    protected void submit(String label) {
        page.locator("main button:visible:text-is('" + label + "')").first().click();
        String said = "";
        for (int i = 0; i < 20 && said.isEmpty(); i++) { page.waitForTimeout(1000); said = said(); }
        String low = said.toLowerCase();
        boolean ok = (low.contains("success") || low.contains("saved") || low.contains("added")) && !low.contains("undefined") && !low.contains("error");
        check("Click " + label + " & success message", "Click " + label + "; wait for the message", "A success message appears", said.isEmpty() ? "No message within 20 s" : said, ok);
        page.waitForTimeout(2000);
    }

    /** Back on the list, searches for {@code text} and checks the new record is there. */
    protected void verifyListed(String text) {
        if (page.locator("main input[type=search]:visible").count() == 0) { ui.go(path); quiet(); page.waitForTimeout(2500); }
        Locator search = page.locator("main input[type=search]:visible").first();
        search.fill(text);
        page.waitForTimeout(2500);
        boolean found = mainText().contains(text);
        check("Verify the record in the list", "Search the list for " + text, "The new record is listed", found ? text + " is listed" : text + " is NOT listed", found);
    }
}
