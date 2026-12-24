package com.kpj.tests.AncillaryServices_page.MRD_page;

import com.kpj.tests.ModuleFlow;

/** Ancillary Services &gt; MRD &gt; PatientSuspension: the form and Cancel; the app has no Save on this screen yet. */
public class PatientSuspension extends ModuleFlow {

    public PatientSuspension() { super("AncillaryServices_MRD_PatientSuspension"); }

    public static void main(String[] args) { PatientSuspension t = new PatientSuspension(); try { t.run(); } finally { t.stop(); } }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Ancillary Services - MRD - PatientSuspension", "Ancillary Services > MRD > PatientSuspension",
                "Enter the details and click Cancel. The screen has no Save or Search yet, so saving cannot be tested.");
        signIn();
        com.kpj.pages.AncillaryServices_page.MRD_page.PatientSuspension screen = new com.kpj.pages.AncillaryServices_page.MRD_page.PatientSuspension(page);
        if (!open(screen)) return;

        String entered = screen.fill();
        if (!check(screen, "Enter the patient details", "Enter Patient Name, NRIC/Passport, MRN and Unblocked Reason", "The details are entered", screen.ok(), entered, "The details could not be entered.")) return;

        boolean canSave = screen.canSave();
        step(page, "Save and verify the entered data is stored in the table", "Look for a Save or Submit button", "The suspension can be saved",
                canSave ? "A Save button is now available. The test has to be extended to use it."
                        : "The screen has no Save and no table yet. Its own note says it is only a design for now, so saving cannot be tested until the development team completes it.", "MANUAL");

        boolean cleared = screen.cancelClears();
        check(screen, "Click Cancel", "Click Cancel", "The form is cleared", cleared, "All details were cleared", "The form was not cleared.");
        addSummary("Result", cleared ? "The form and Cancel work; saving is not available on this screen yet" : "FAILED — Cancel did not clear the form");
    }
}
