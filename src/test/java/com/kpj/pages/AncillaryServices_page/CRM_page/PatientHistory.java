package com.kpj.pages.AncillaryServices_page.CRM_page;

import com.kpj.pages.AncillaryServices_page.AncillaryScreen;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;

/** Ancillary Services &gt; CRM &gt; CRM Patient Help Desk (/opd/patient-history). */
public class PatientHistory extends AncillaryScreen {
    public PatientHistory(Page page) { super(page); }

    @Override
    protected String routePath() { return "/opd/patient-history"; }

    @Override
    protected String menuGroup() { return "CRM"; }

    public boolean patientTask() {
        return clickButton(main(), "Patient Task") && dialogOpen(8000);
    }

    public String enterTask(String task) { return fill(dialog().getByRole(AriaRole.TEXTBOX).last(), task); }

    public boolean taskListed(String task) {
        try {
            dialog().getByText(task).first().waitFor(new Locator.WaitForOptions().setTimeout(5000));
            return true;
        } catch (Exception e) { return false; }
    }
}
