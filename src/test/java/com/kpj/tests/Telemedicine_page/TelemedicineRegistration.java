package com.kpj.tests.Telemedicine_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.Op_page.RegistrationPage;
import com.kpj.pages.Op_page.RegistrationPage.PatientProfile;
import com.kpj.pages.Op_page.RegistrationPageUi;
import com.microsoft.playwright.Page;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Telemedicine &gt; <b>OPD Registration</b> (/telemedicine/registration) on the redesigned nHIS UI.
 * The screen has the same form ids as OP &gt; Registration, so it reuses {@link RegistrationPageUi}; only the entry point
 * (Telemedicine menu &gt; OPD Registration) differs. Fill every section, add a Next of Kin, Save, then follow whatever the
 * screen opens after the save (Consent Details popup, Registration Report tab, consent form).
 */
public class TelemedicineRegistration extends DevHisBase {

    public TelemedicineRegistration() { super("Telemedicine_Registration"); }

    public static void main(String[] args) {
        TelemedicineRegistration t = new TelemedicineRegistration();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        try { flow(); } finally { searchUnknownNric(); }
    }

    /**
     * Search patient box (top of the screen), run last because the search copies the searched NRIC into the form: the screen
     * is cleared first, then an unknown NRIC must give "Patient Not Found" and leave the form empty.
     */
    private void searchUnknownNric() {
        RegistrationPageUi reg = new RegistrationPageUi(page);
        try {
            try { for (Page pg : new java.util.ArrayList<>(page.context().pages())) if (pg != page && !pg.isClosed()) pg.close(); } catch (Exception ignore) { }
            try { page.bringToFront(); } catch (Exception ignore) { }
            try { reg.dismissPopups(); } catch (Exception ignore) { }
            if (!page.url().contains("/telemedicine/registration")) return;   // the screen was never reached
            try { reg.clearForm(); } catch (Exception e) { System.out.println("clearForm before search: " + String.valueOf(e.getMessage()).split("\\R")[0]); }
            // A well-formed NRIC (valid birth date) that nobody is registered with; an invalid one only gives "Please Enter Valid NRIC".
            String unknown = "771212" + "10" + (1000 + java.util.concurrent.ThreadLocalRandom.current().nextInt(9000));
            String found = reg.searchPatient("NRIC", unknown);
            boolean notFound = found.toLowerCase().contains("not found") && reg.value("rg-first").isEmpty();
            step(page, "Search patient (unknown NRIC)", "Search patient by NRIC " + unknown, "'Patient Not Found' and the form stays empty",
                    found.isEmpty() ? "No message shown" : found, notFound ? "PASS" : "FAIL");
            try { reg.dismissPopups(); } catch (Exception ignore) { }
        } catch (Exception e) {
            String m = String.valueOf(e.getMessage()).replaceAll("\\s+", " ");
            step(page, "Search patient (unknown NRIC)", "Search patient by an unknown NRIC", "'Patient Not Found' and the form stays empty",
                    "Error: " + m.substring(0, Math.min(200, m.length())), "FAIL");
        }
    }

    private void flow() {
        meta("Telemedicine - Registration", "Telemedicine > OPD Registration (/telemedicine/registration)",
                "&#9888; Creates 1 NEW (randomised) patient registration.");
        RegistrationPageUi reg = new RegistrationPageUi(page);
        PatientProfile p = PatientProfile.random();
        // The screen auto-loads an EXISTING patient as soon as the typed name matches one (Reg. Type flips to "Registered",
        // NRIC/DOB get replaced). The random name pool repeats, so add a unique letters-only suffix to register a truly NEW patient.
        java.util.Random rnd = new java.util.Random();
        StringBuilder suffix = new StringBuilder();
        for (int i = 0; i < 5; i++) suffix.append((char) ('a' + rnd.nextInt(26)));
        p.fullName = p.fullName + " " + Character.toUpperCase(suffix.charAt(0)) + suffix.substring(1);
        System.out.println("Telemedicine Registration: " + p.patientLine());

        reg.login(BASE, USER, PASS);
        step("Login", USER + " login", "Signed in", "Logged in as " + USER, "PASS");

        // 1) Telemedicine > OPD Registration (the menu item was called "Registration" on the old UI)
        reg.open("Telemedicine", "/telemedicine/registration");
        boolean onScreen = page.url().contains("/telemedicine/registration");
        step(page, "Open Telemedicine > Registration", "Side menu Telemedicine > OPD Registration",
                "Empty registration form + dropdown master-data loaded",
                onScreen ? "Registration page loaded (" + page.url() + ")" : "Unexpected page: " + page.url(),
                onScreen ? "PASS" : "FAIL");
        if (!onScreen) { addSummary("Result", "FAILED - Telemedicine registration page not opened"); return; }

        // 2) Patient Information (+ photo)
        reg.fillPatientInformation(p, ATTACH);
        reg.scrollTo("reg-pi-h");
        boolean nricOk = reg.value("rg-nric").equals(p.nric);
        step(page, "Fill Patient Information", "Identification, name, NRIC, demographics, photo", "All patient fields accepted",
                p.patientLine() + " | on screen: DOB=" + reg.value("rg-dob") + ", NRIC=" + reg.value("rg-nric"),
                nricOk ? "PASS" : "FAIL");
        if (!nricOk) { addSummary("Result", "FAILED - NRIC not accepted"); return; }

        // 3) Correspondence
        reg.fillCorrespondence(p);
        reg.scrollTo("reg-cd-h");
        step(page, "Fill Correspondence Details", "Address, postcode, state, city, mobile, phone, e-mail", "Correspondence fields accepted",
                p.correspondenceLine() + " | State=" + reg.selected("ra-st") + " | City=" + reg.selected("ra-city"), "PASS");

        // 4) Other Details
        reg.fillOtherDetails();
        reg.scrollTo("reg-od-h");
        step(page, "Fill Other Details", "Race, language, employer", "Other Details accepted", "Other Details filled", "PASS");

        // 5) Next of Kin
        boolean kin = reg.addNextOfKin(p);
        reg.scrollTo("reg-kin-h");
        String kinPopups = kin ? "" : reg.popups();
        String cityHint = "";
        if (!kin && kinPopups.contains("City")) {
            Object n = page.evaluate("() => { const s=document.getElementById('rk-city'); return s ? s.options.length - 1 : -1; }");
            cityHint = " | DEFECT: NOK City is mandatory but the City dropdown has " + n + " option(s) for the selected State"
                    + " (the postcode lookup returns a Country id that is not in the Country list, so no City can be chosen)";
        }
        step(page, "Add Next of Kin", p.kinLine() + " -> Add", "Kin row in the NOK/Guarantor grid",
                kin ? reg.kinRowByHeader() : "Kin NOT in the grid. " + kinPopups + cityHint, kin ? "PASS" : "FAIL");

        // 6) Payor
        boolean self = reg.payorText().toUpperCase().contains("SELFPAY");
        reg.scrollTo("reg-payor-h");
        step(page, "Payor Information", "Default payor", "Self-pay payor present",
                self ? "SELFPAY / CASH CUSTOMER is on the payor grid" : "Self-pay payor missing", self ? "PASS" : "FAIL");

        // 7) Visit Information
        String visit = reg.fillVisitInformation();
        reg.scrollTo("rv-h");
        boolean visitOk = !reg.selected("rv-dept").isEmpty() && !reg.selected("rv-doc").isEmpty() && !reg.selected("rv-vt").isEmpty();
        step(page, "Fill Visit Information", "Outpatient, department, doctor, visit type, queue no.",
                "Department, doctor and visit type hold a value", visit, visitOk ? "PASS" : "FAIL");

        // 7b) Controls that do not depend on Save: Diagnosis picker, Visit Bill service add/delete, Cash/Credit mode.
        try {
            String icd = reg.searchDiagnosis("Typhoid");
            reg.scrollTo("rv-h");
            step(page, "Diagnosis search (ICD-10)", "Search ICD-10 'Typhoid', tick a result, OK", "Provisional ICD-10 diagnosis box is filled",
                    icd.isEmpty() ? "ICD-10 box is empty" : "ICD-10 = " + icd, icd.isEmpty() ? "FAIL" : "PASS");
        } catch (Exception e) {
            step(page, "Diagnosis search (ICD-10)", "Search ICD-10 'Typhoid', tick a result, OK", "Provisional ICD-10 diagnosis box is filled",
                    "Error: " + e.getMessage().split("\\R")[0], "FAIL");
        }
        try {
            Object[] add = reg.addService("con");
            reg.scrollTo("rv-bill-h");
            boolean added = (Integer) add[2] == (Integer) add[1] + 1;
            step(page, "Visit Bill - add service", "Search a service, pick it, Add", "Service count goes up by 1",
                    "Service " + add[0] + ": " + add[1] + " -> " + add[2] + " service(s)", added ? "PASS" : "FAIL");
            if (added) {
                int after = reg.deleteService(String.valueOf(add[0]));
                step(page, "Visit Bill - delete service", "Delete the service just added", "Service count back to " + add[1],
                        add[0] + " deleted: " + add[2] + " -> " + after + " service(s)", after == (Integer) add[1] ? "PASS" : "FAIL");
            }
        } catch (Exception e) {
            step(page, "Visit Bill - add service", "Search a service, pick it, Add", "Service count goes up by 1",
                    "Error: " + e.getMessage().split("\\R")[0], "FAIL");
        }
        try {
            String cash = reg.paymentMode("Cash");
            String credit = reg.paymentMode("Credit");   // back to the screen's default
            boolean ok = cash.equals("Cash=true") && credit.equals("Credit=true");
            step(page, "Registration mode - Cash / Credit", "Switch the payment mode to Cash, then back to Credit", "Each radio becomes selected",
                    cash + ", " + credit, ok ? "PASS" : "FAIL");
        } catch (Exception e) {
            step(page, "Registration mode - Cash / Credit", "Switch the payment mode to Cash, then back to Credit", "Each radio becomes selected",
                    "Error: " + e.getMessage().split("\\R")[0], "FAIL");
        }

        // 7c) Popups and buttons that only read: Find Patient, ICD-11 picker, Future Orders (needs a saved patient).
        try {
            String fp = reg.peekPopup("Find Patient");
            step(page, "Find Patient popup", "Click Find Patient", "Patient Search popup opens", fp.isEmpty() ? "No popup" : fp.substring(0, Math.min(120, fp.length())),
                    fp.contains("Patient Search") ? "PASS" : "FAIL");
        } catch (Exception e) {
            step(page, "Find Patient popup", "Click Find Patient", "Patient Search popup opens", "Error: " + e.getMessage().split("\\R")[0], "FAIL");
        }
        try {
            String icd11 = reg.peekPopup("Search ICD-11 diagnosis");
            step(page, "ICD-11 picker popup", "Click the ICD-11 search button", "ICD-11 Provisional Diagnosis popup opens",
                    icd11.isEmpty() ? "No popup" : icd11.substring(0, Math.min(120, icd11.length())), icd11.contains("ICD-11") ? "PASS" : "FAIL");
        } catch (Exception e) {
            step(page, "ICD-11 picker popup", "Click the ICD-11 search button", "ICD-11 Provisional Diagnosis popup opens", "Error: " + e.getMessage().split("\\R")[0], "FAIL");
        }
        boolean future = reg.buttonEnabled("Future Orders");
        step(page, "Future Orders button", "Look at Future Orders for a patient that is not saved yet", "Disabled (a new patient has no future orders)",
                future ? "Enabled" : "Disabled", future ? "FAIL" : "PASS");

        // The new screen keeps counting the NOK entry form (emptied by "Add") as incomplete although the kin is in the grid.
        String missing = reg.missingFields();
        boolean onlyBlankKinForm = kin && missing.matches(".*\\((?:(?:auto-kin-title|rk-[a-z0-9]+)(?:, )?)+\\)$");
        step(page, "Required fields", "Screen's own required-field counter", "Nothing missing",
                missing.isEmpty() ? "No required field missing"
                        : onlyBlankKinForm ? "DEFECT: the blank NOK entry form is still counted as missing after the kin was added - " + missing : missing,
                missing.isEmpty() ? "PASS" : "FAIL");

        // 8) Save -> confirm
        reg.clickSave();
        boolean asked = reg.popups().contains("Do you want to Save");
        step(page, "Click Save", "Click Save", "'Do you want to Save?' confirmation", reg.popups(), asked ? "PASS" : "FAIL");
        if (!asked) { addSummary("Result", "Save blocked: " + reg.popups()); return; }
        reg.confirmSave();
        // The MRN now has letters and dashes (for example PRN-01-1340437), not only digits.
        Matcher mrn = Pattern.compile("Saved: MRN ([A-Za-z0-9][A-Za-z0-9-]*)").matcher("");
        for (int i = 0; i < 60 && !mrn.reset(reg.popups()).find(); i++) page.waitForTimeout(500);
        boolean saved = mrn.reset(reg.popups()).find();
        step(page, "Confirm Save", "Press Save on 'Do you want to Save?'", "Patient saved with a new MRN",
                saved ? "Saved: MRN " + mrn.group(1) : "No 'Saved: MRN' message - " + reg.popups(), saved ? "PASS" : "FAIL");
        if (!saved) { addSummary("Result", "Not saved"); return; }
        addSummary("MRN", mrn.group(1));

        final String mrnNo = mrn.group(1);

        // 9) Registration Report tab (opens by itself right after Save)
        RegistrationPage old = new RegistrationPage(page);
        Page report = null;
        for (int i = 0; i < 40 && (report = old.findTab("RegistrationReport")) == null; i++) page.waitForTimeout(500);
        if (report == null) {
            step(page, "Registration Report tab", "Save auto-opens the Registration Report", "Report opens", "Report tab did NOT open", "FAIL");
        } else {
            report.waitForTimeout(3000);
            String broken = old.describeIfBrokenPage(report);
            step(old.captureReportTab(report), "Registration Report tab", "Save auto-opens the Registration Report", "Report opens",
                    broken.isEmpty() ? "Report opened: " + report.url() : "Failed to load - " + broken, broken.isEmpty() ? "PASS" : "FAIL");
        }

        // 10) Consent Details popup. The new screen does NOT show it after Save any more (checked live: only "Saved: MRN ..." appears).
        //     It opens from the Consent/Forms button, which is enabled only once the saved patient is loaded by MRN.
        try { page.bringToFront(); } catch (Exception ignore) { }
        reg.dismissPopups();
        String loaded = reg.searchPatient("MRN No.", mrnNo);
        com.microsoft.playwright.Locator consentBtn = page.locator("button:has-text('Consent/Forms')").first();
        boolean consent = false;
        String consentNote;
        try {
            for (int i = 0; i < 20 && consentBtn.isDisabled(); i++) page.waitForTimeout(500);
            if (consentBtn.isDisabled()) {
                consentNote = "Consent/Forms stays disabled after loading MRN " + mrnNo + " (" + loaded + ")";
            } else {
                consentBtn.click();
                consent = reg.waitDialog(15000) && reg.dialog().innerText().contains("Consent Details");
                consentNote = consent ? "Consent/Forms opened the Consent Details popup for MRN " + mrnNo : "Consent/Forms clicked, no Consent Details popup: " + reg.popups();
            }
        } catch (Exception e) {
            consentNote = "Consent/Forms button not usable: " + e.getMessage().split("\\R")[0];
        }
        step(page, "Consent Details popup", "Load the saved patient by MRN, click Consent/Forms", "Consent Details popup opens", consentNote, consent ? "PASS" : "FAIL");
        if (!consent) { addSummary("Result", report != null ? "Registered; consent popup missing" : "Registered; no report"); return; }

        // 11) Consent form: pick PERSONAL DATA NOTICE & CONSENT in the popup (date stays at today's default); Save opens the form in the document application.
        try {
            reg.dialog().locator("#cf-form").selectOption(new com.microsoft.playwright.options.SelectOption().setLabel("PERSONAL DATA NOTICE & CONSENT"));
            page.waitForTimeout(800);
        } catch (Exception e) {
            System.out.println("Consent form list: " + e.getMessage().split("\\R")[0]);
        }
        String chosenForm = String.valueOf(reg.dialog().locator("#cf-form").evaluate("e => (e.selectedOptions[0] || {}).textContent || ''")).trim();
        step(page, "Consent form in popup", "The popup lists the form and it is chosen", "PERSONAL DATA NOTICE & CONSENT",
                "Chosen form: " + chosenForm, chosenForm.toUpperCase().contains("PERSONAL DATA NOTICE") ? "PASS" : "FAIL");
        Page form = null;
        // The screen answers a failed Save with a toast that is gone after about 5 seconds (checked live: "The document generation service is not
        // configured."), so read the screen right after the click, while the new tab is still awaited.
        final String[] saveMsg = {""};
        try {
            form = page.context().waitForPage(new com.microsoft.playwright.BrowserContext.WaitForPageOptions().setTimeout(15000),
                    () -> {
                        reg.dialog().locator("button:has-text('Save')").click();
                        for (int i = 0; i < 10; i++) {
                            page.waitForTimeout(400);
                            String t = reg.popups();
                            if (t.toLowerCase().matches(".*(not configured|could not|failed|error|not allowed|please).*")) { saveMsg[0] = t; break; }
                        }
                    });
        } catch (Exception e) {
            System.out.println("No consent form tab: " + e.getMessage().split("\\R")[0] + " | " + saveMsg[0]);
        }
        if (form == null) {
            String shown = saveMsg[0].isEmpty() ? reg.popups() : saveMsg[0];
            step(page, "Consent form tab", "Press Save on Consent Details", "Form opens in the document application",
                    "DEFECT: no form tab opened after Save on Consent Details. Screen message: " + shown, "FAIL");
            addSummary("Result", "Registered MRN " + mrn.group(1) + "; consent form not opened");
            return;
        }
        form.waitForLoadState();
        form.waitForTimeout(6000);
        System.out.println("FORM: " + form.url());
        boolean submitted = old.submitPatientForm(form);
        step(old.captureFullForm(form), "Consent form tab", "Consent Details -> Save -> Submit", "Form opens and is submitted",
                submitted ? "Form Submitted Successfully" : "Form tab opened but submit was not confirmed. " + old.lastPatientFormLoadError,
                submitted ? "PASS" : "FAIL");

        try { for (Page pg : new java.util.ArrayList<>(page.context().pages())) if (pg != page && !pg.isClosed()) pg.close(); } catch (Exception ignore) { }
        try { page.bringToFront(); } catch (Exception ignore) { }
        addSummary("Registered", p.patientLine() + " | MRN " + mrn.group(1));
        addSummary("Result", report != null ? "Registered; report opened" : "Registered; report not opened");
    }
}
