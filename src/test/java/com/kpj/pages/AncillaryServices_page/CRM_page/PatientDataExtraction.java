package com.kpj.pages.AncillaryServices_page.CRM_page;

import com.kpj.pages.AncillaryServices_page.AncillaryScreen;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;

import java.util.regex.Pattern;

/** Ancillary Services &gt; CRM &gt; CRM Patient Analysis Report (/reports/crm-patient-analysis), formerly Patient Data Extraction. */
public class PatientDataExtraction extends AncillaryScreen {
    public PatientDataExtraction(Page page) { super(page); }

    @Override
    protected String routePath() { return "/reports/crm-patient-analysis"; }

    @Override
    protected String menuGroup() { return "CRM"; }

    private Locator visitTick() { return main().getByRole(AriaRole.CHECKBOX, new Locator.GetByRoleOptions().setName("Visit Date").setExact(true)); }

    /** Ticks Visit Date and types its From date. @return what the From box then holds */
    public String visitDateFrom(String from) {
        try {
            visitTick().check();
            Locator box = visitTick().locator("xpath=ancestor::*[.//input[@placeholder='dd/mm/yyyy']][1]").locator("input[placeholder='dd/mm/yyyy']").first();
            String held = fill(box, from);
            box.press("Tab");
            page.keyboard().press("Escape");
            return held;
        } catch (Exception e) { return ""; }
    }

    private Locator patientRadios() { return main().getByRole(AriaRole.RADIO, new Locator.GetByRoleOptions().setName(Pattern.compile("^Select "))); }

    /** Clicks Search. @return the number of patient rows on the first page */
    public int searchPatients() {
        clickButton(main(), "Search");
        try { patientRadios().first().waitFor(new Locator.WaitForOptions().setTimeout(60000)); } catch (Exception e) { return 0; }
        return patientRadios().count();
    }

    /** @return the MRN of the first row, once ticked; "" when it could not be ticked */
    public String tickFirstPatient() {
        try {
            Locator r = patientRadios().first();
            String mrn = String.valueOf(r.getAttribute("aria-label")).replaceFirst("^Select ", "");
            r.check();
            return mrn;
        } catch (Exception e) { return ""; }
    }

    public boolean saveData() { return clickButton(main(), "Save Data") && dialogOpen(8000); }

    public String motive(String text) { return fill(dialog().getByRole(AriaRole.TEXTBOX).first(), text); }

    public boolean consent() {
        try { dialog().getByRole(AriaRole.CHECKBOX).first().check(); return true; } catch (Exception e) { return false; }
    }
}
