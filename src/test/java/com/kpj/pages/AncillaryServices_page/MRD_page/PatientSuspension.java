package com.kpj.pages.AncillaryServices_page.MRD_page;

import com.kpj.pages.ModuleScreen;
import com.microsoft.playwright.Page;

/** Ancillary Services &gt; MRD &gt; Patient Suspension. The app offers only the form and Cancel so far. */
public class PatientSuspension extends ModuleScreen {

    private static final String[][] FIELDS = {{"psName", "Automation Patient", "Patient Name"}, {"psNric", "900101006370", "NRIC/Passport"},
            {"psMrn", "ED000469", "MRN"}, {"psUnb", "Automation check", "Unblocked Reason"}};

    public PatientSuspension(Page page) { super(page, "Ancillary Services", "MRD", "PatientSuspension", "/ancillary/patient-suspension"); }

    public String fill() {
        problems.clear();
        StringBuilder entered = new StringBuilder();
        for (String[] f : FIELDS) { type(f[0], f[1], f[2]); entered.append(entered.length() == 0 ? "" : ", ").append(f[2]).append(" ").append(f[1]); }
        return entered.toString();
    }

    public boolean cancelClears() {
        problems.clear();
        click(press("Cancel").first(), "Cancel");
        page.waitForTimeout(800);
        for (String[] f : FIELDS) if (!page.locator("#" + f[0]).inputValue().isEmpty()) problems.add(f[2] + " is still filled");
        return ok();
    }

    public boolean canSave() { return press("Submit").or(press("Save")).count() > 0; }
}
