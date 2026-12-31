package com.kpj.tests.Ip;

import com.microsoft.playwright.Locator;

/** Nursing Station > Post Mortem Report (/nursing/post-mortem-template) on the redesigned UI: list, Add, deceased patient, template, Save. A REAL report is saved, only for a patient who has none. Option: -Dpm.mrn= */
public class PostMortemUiTest extends IpUiBase {

    public PostMortemUiTest() { super("NursingStation_Post Mortem Template", "Post Mortem Template", "/nursing/post-mortem-template"); }

    @Override
    protected String area() { return "Nursing Station"; }

    @Override
    protected String description() { return "Open Post Mortem Report, check the list and search, Add: load a deceased test patient by MRN, choose the template, Save, then confirm the list."; }

    private String toasts() { return String.join(" | ", page.locator(".toast:visible, .p-toast-message:visible").allInnerTexts()).replaceAll("\\s+", " ").trim(); }

    private int total() {
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("Reports\\s+(\\d+)").matcher(page.locator("main#main").innerText().replaceAll("\\s+", " "));
        return m.find() ? Integer.parseInt(m.group(1)) : -1;
    }

    @Override
    protected void screen() {
        page.waitForTimeout(2500);
        int before = total();
        check("Report list", "Look at the list, its search and export buttons", "The list and Add are shown",
                "Heading=" + heading() + " | Add=" + has("Add") + " | Reports=" + before + " | " + gridFooter(), has("Add"));

        // never open a patient who already has a report: saving over it removed the report on 23/12/2026
        String listed = page.locator("main#main").innerText();
        btn("Add").click();
        page.waitForTimeout(2500);
        boolean form = page.locator("#pm-mrn").count() > 0;
        check("Click Add", "Click Add", "The post mortem form opens", form ? "Form opened: " + page.url().replaceFirst("https?://[^/]+", "") : "Form did not open", form);
        if (!form) return;

        String mrn = "";
        StringBuilder tried = new StringBuilder();
        for (String c : new String[]{System.getProperty("pm.mrn", "PRN-01-1340411"), "1100339428", "1100339228", "1100339380"}) {
            if (listed.contains(c)) { tried.append(c).append(" (already has a report - left alone); "); continue; }
            Locator box = page.locator("#pm-mrn");
            box.fill(c);
            page.locator("button[aria-label='Find patient by MRN']:visible").first().click();
            page.waitForTimeout(4000);
            if (!page.locator("main#main").innerText().contains("No patient selected")) { mrn = c; break; }
            tried.append(c).append(" (").append(toasts()).append("); ");
        }
        String body = page.locator("main#main").innerText().replaceAll("\\s+", " ");
        if (mrn.isEmpty()) {
            step(page, "Load the deceased patient", "Type the MRN of a deceased patient with Post Mortem Required = Yes and no report yet", "The patient is attached",
                    "No free patient to use, so nothing was saved. Tried: " + tried + "Mark another death with Post Mortem Required = Yes, then pass -Dpm.mrn=", "MANUAL");
            return;
        }
        check("Load the deceased patient", "Type the MRN and click Find patient by MRN", "The patient is attached",
                mrn.isEmpty() ? "No patient attached. Tried: " + tried : "MRN " + mrn + " - " + body.substring(body.indexOf("Back") + 5, Math.min(body.length(), body.indexOf("Back") + 110)), !mrn.isEmpty());

        String tpl = pick("pm-tpl");
        page.waitForTimeout(2500);
        Locator editor = page.locator("main#main [contenteditable=true]:visible, main#main textarea:visible").first();
        String text = editor.count() > 0 ? String.valueOf(editor.evaluate("e => (e.value || e.innerText || '').trim()")) : "";
        if (editor.count() > 0 && text.isEmpty()) {
            editor.click();
            editor.pressSequentially("Automated post mortem report");
            text = "(template was empty, typed) Automated post mortem report";
        }
        check("Select the template", "Choose the PostMortem Template", "The template is selected and its text loads",
                "Template=" + tpl + " | Editor=" + (editor.count() > 0 ? text.substring(0, Math.min(80, text.length())) : "none shown"), !tpl.isEmpty());

        Locator save = page.locator("main#main button:text-is('Save'):visible").first();
        boolean enabled = save.count() > 0 && save.isEnabled();
        String said = "";
        if (enabled) {
            save.click();
            for (int i = 0; i < 15 && said.isEmpty(); i++) { page.waitForTimeout(1000); said = toasts(); }
        }
        page.waitForTimeout(2500);
        String low = said.toLowerCase();
        boolean ok = (low.contains("succes") || low.contains("saved")) && !low.contains("error");
        check("Click Save", "Click Save", "A success message appears", !enabled ? "Save is disabled" : said.isEmpty() ? "No message within 15 s" : said, ok);

        if (!page.url().endsWith("/post-mortem-template")) {
            Locator back = page.locator("main#main button:text-is('Back'):visible").first();
            if (back.count() > 0) back.click();
            page.waitForTimeout(3000);
        }
        int after = total();
        check("Back on the list", "Return to the list and read the report count", "The report is listed",
                "Reports before=" + before + " after=" + after + " | MRN listed=" + page.locator("main#main").innerText().contains(mrn), page.locator("main#main").innerText().contains(mrn));
        addSummary("Patient", mrn);
        addSummary("Template", tpl);
        addSummary("Result", ok ? said : "Not confirmed");
    }
}
