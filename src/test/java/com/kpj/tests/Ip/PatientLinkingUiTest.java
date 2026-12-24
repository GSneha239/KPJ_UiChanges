package com.kpj.tests.Ip;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.options.SelectOption;

/**
 * Nursing Station > Patient Linking (/nursing/patient-linking) on the redesigned UI: a patient and a patient to link by MRN, a relation for each, Add, Save,
 * then reload the patient and check the link was stored. SAVES a real link between test patients. Options: -Dpl.mrn= -Dpl.link=
 */
public class PatientLinkingUiTest extends IpUiBase {

    public PatientLinkingUiTest() { super("NursingStation_PatientLinking", "Patient Linking", "/nursing/patient-linking"); }

    @Override
    protected String area() { return "Nursing Station"; }

    @Override
    protected String description() { return "Open Patient Linking, load a patient and a patient to link, choose both relations, Add, Save, then load the patient again and check the link is listed."; }

    private String toasts() { return String.join(" | ", page.locator(".toast:visible, .p-toast-message:visible").allInnerTexts()).replaceAll("\\s+", " ").trim(); }

    private String text() { return page.locator("main#main").innerText().replaceAll("\\s+", " "); }

    /** The linked-patients table only. */
    private String linked() {
        String t = text();
        int at = t.indexOf("Linked patients");
        return at < 0 ? "" : t.substring(at);
    }

    /** Types the MRN and clicks the search icon beside the box. */
    private boolean search(String boxId, String mrn) {
        Locator box = page.locator("#" + boxId);
        box.fill(mrn);
        box.locator("xpath=following::button[1]").click();
        page.waitForTimeout(4000);
        String t = text();
        boolean empty = boxId.equals("pl-mrn") ? t.contains("No patient selected") : t.contains("No patient to link");
        return !empty;
    }

    @Override
    protected void screen() {
        page.waitForTimeout(2000);
        check("Linking screen", "Look at the Patient and Patient to link panels, Add, Save and Cancel", "All are shown",
                "Patient MRN=" + (page.locator("#pl-mrn").count() > 0) + " | Link MRN=" + (page.locator("#pl-mrn1").count() > 0) + " | Add=" + has("Add") + " Save=" + has("Save") + " Cancel=" + has("Cancel")
                        + " | Relations=" + page.locator("#pl-rel option").count(), page.locator("#pl-mrn1").count() > 0 && has("Add") && has("Save"));

        String mrn = System.getProperty("pl.mrn", "1100338847");
        boolean first = search("pl-mrn", mrn);
        check("Load the patient", "Type the MRN " + mrn + " and click the search icon", "The patient loads", first ? "Patient loaded: " + mrn + " " + toasts() : "Not loaded. " + toasts(), first);
        if (!first) return;

        String link = "";
        StringBuilder tried = new StringBuilder();
        for (String c : new String[]{System.getProperty("pl.link", "1100339760"), "ED000144", "1100340038", "ED000182", "1100340076", "1100339380"}) {
            if (c.equals(mrn)) continue;
            if (linked().contains(c)) { tried.append(c).append(" (already linked); "); continue; }
            if (search("pl-mrn1", c)) { link = c; break; }
            tried.append(c).append(" (").append(toasts()).append("); ");
        }
        if (link.isEmpty()) {
            step(page, "Load the patient to link", "Type a second MRN and search", "The patient loads", "No unlinked test patient left. Tried: " + tried + "Pass -Dpl.link=", "MANUAL");
            return;
        }
        check("Load the patient to link", "Type the MRN " + link + " in Patient to link and search", "The patient loads", "Patient loaded: " + link + (tried.length() > 0 ? " | skipped: " + tried : ""), true);

        page.locator("#pl-rel").selectOption(new SelectOption().setLabel("Brother (B)"));
        page.locator("#pl-rel1").selectOption(new SelectOption().setLabel("Sister (SI)"));
        check("Choose the relations", "Patient relation Brother (B), linked patient relation Sister (SI)", "Both relations are selected",
                "Patient=" + chosen("pl-rel") + " | Link=" + chosen("pl-rel1"), !chosen("pl-rel").isEmpty() && !chosen("pl-rel1").isEmpty());

        btn("Add").click();
        page.waitForTimeout(2000);
        boolean added = linked().contains(link);
        check("Click Add", "Click Add", "The patient is added to Linked patients", (added ? "Row added for " + link : "No row for " + link) + " " + toasts(), added);
        if (!added) return;

        btn("Save").click();
        String said = "";
        for (int i = 0; i < 15 && said.isEmpty(); i++) {
            page.waitForTimeout(1000);
            Locator yes = page.locator("[role=dialog]:visible button:text-is('Yes'), [role=alertdialog]:visible button:text-is('Yes')");
            if (yes.count() > 0) yes.first().click();
            said = toasts();
        }
        String low = said.toLowerCase();
        boolean ok = (low.contains("succes") || low.contains("saved") || low.contains("linked")) && !low.contains("error");
        check("Click Save", "Click Save", "A success message appears", said.isEmpty() ? "No message within 15 s. " + dialogText() : said, ok);

        page.waitForTimeout(2000);
        if (has("Cancel")) { btn("Cancel").click(); page.waitForTimeout(2000); }
        search("pl-mrn", mrn);
        boolean stored = linked().contains(link);
        check("Reload the patient", "Cancel to clear the screen, search " + mrn + " again", "The saved link is listed", linked().substring(0, Math.min(250, linked().length())), stored);
        addSummary("Patient / linked", mrn + " / " + link);
        addSummary("Result", ok && stored ? said : "Not confirmed");
    }
}
