package com.kpj.tests.Ip;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.options.SelectOption;

/** Nursing Station > OT Assessment (/nursing/emr/ot-assessment) on the redesigned UI: open a patient's record, choose an OT EMR Tag, confirm, verify the message. SAVES a real tag. Option: -Dot.mrn= */
public class OtAssessmentUiTest extends IpUiBase {

    public OtAssessmentUiTest() { super("NursingStation_OTAssessment", "OT Assessment", "/nursing/emr/ot-assessment"); }

    @Override
    protected String area() { return "Nursing Station"; }

    @Override
    protected String description() { return "Open OT Assessment, load a patient by MRN, choose an EMR Tag, answer Yes and verify that the tag is saved."; }

    private String toasts() { return String.join(" | ", page.locator(".toast:visible, .p-toast-message:visible").allInnerTexts()).replaceAll("\\s+", " ").trim(); }

    private String tagShown() {
        return String.valueOf(page.locator("main#main select >> visible=true").first().evaluate("s => s.options[s.selectedIndex]?.text.trim() || ''"));
    }

    @Override
    protected void screen() {
        check("Search screen", "Look at the MRN box, Open EMR and Find Patient", "They are shown",
                "MRN box=" + (page.locator("#emr-mrn").count() > 0) + " | Open EMR=" + has("Open EMR") + " | Find Patient=" + page.locator("main#main button:visible:has-text('Find Patient')").count(),
                page.locator("#emr-mrn").count() > 0);

        String mrn = System.getProperty("ot.mrn", "ED000182");
        page.locator("#emr-mrn").fill(mrn);
        page.locator("main#main button:visible:has-text('Open EMR')").first().click();
        page.waitForTimeout(7000);
        String body = page.locator("main#main").innerText().replaceAll("\\s+", " ");
        boolean loaded = body.contains("MRN " + mrn);
        int at = body.indexOf("MRN " + mrn);
        check("Load the patient", "Type the MRN " + mrn + " and click Open EMR", "The patient's record loads",
                loaded ? body.substring(Math.max(0, at - 30), Math.min(body.length(), at + 90)) : "Not loaded. " + dialogText() + " " + toasts(), loaded);
        if (!loaded) return;
        Locator discard = page.locator("[role=dialog] button:has-text('Discard'), [role=alertdialog] button:has-text('Discard')");
        if (discard.count() > 0) { discard.first().click(); page.waitForTimeout(1500); }

        Locator tag = page.locator("main#main select >> visible=true").first();
        java.util.List<String> options = tag.locator("option").allInnerTexts();
        check("EMR Tag list", "Open the EMR Tag dropdown", "OT tags are listed", options.toString(), options.size() > 1);
        if (options.size() < 2) return;
        String before = tagShown();
        String wanted = options.stream().skip(1).map(String::trim).filter(o -> !o.equals(before)).findFirst().orElse(options.get(1).trim());
        tag.selectOption(new SelectOption().setLabel(wanted));
        page.waitForTimeout(1500);
        String popup = dialogText();
        check("Select the EMR Tag", "Choose " + wanted, "The app asks whether to save the new tag for this case", popup.isEmpty() ? "No confirmation shown" : popup.substring(0, Math.min(150, popup.length())), popup.toLowerCase().contains("save new tag"));
        Locator yes = page.locator("button:visible:text-is('Yes')");
        if (yes.count() > 0) yes.first().click();
        String said = "";
        for (int i = 0; i < 15 && said.isEmpty(); i++) { page.waitForTimeout(1000); said = toasts(); }
        boolean ok = said.toLowerCase().contains("tag saved success");
        check("Click Yes and verify the message", "Click Yes", "Tag Saved Successfully", said.isEmpty() ? "No message within 15 s" : said, ok);
        addSummary("Patient", mrn);
        addSummary("Tag", wanted);
        addSummary("Result", ok ? said : "Not confirmed");
    }
}
