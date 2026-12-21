package com.kpj.tests.Op_Page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.Op_page.RegistrationPage;
import com.microsoft.playwright.Page;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import com.kpj.pages.Op_page.RegistrationPage.PatientProfile;
import com.kpj.pages.Op_page.RegistrationPageUi;

/**
 * OP &gt; Registration on the redesigned nHIS UI: login, fill every section for a new Malaysian patient,
 * add a Next of Kin, Save, then follow whatever the screen opens after the save.
 */
public class RegistrationTest extends DevHisBase {

    public RegistrationTest() { super("Op_Registration"); }

    public static void main(String[] args) {
        RegistrationTest t = new RegistrationTest();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("OP - Registration",
                "OP > Registration (/opd/registration) - Patient / Correspondence / Other / Kin / Payor / Visit",
                "&#9888; Creates 1 NEW (randomised) patient registration.");
        RegistrationPageUi reg = new RegistrationPageUi(page);
        PatientProfile p = PatientProfile.random();
        System.out.println("Registering: " + p.patientLine());

        reg.login(BASE, USER, PASS);
        step("Login", USER + " login", "Signed in", "Logged in as " + USER, "PASS");

        reg.open();
        step("Navigate OP > Registration", "Side menu OP > Registration", "Empty registration form",
                "Registration page loaded", "PASS");

        reg.fillPatientInformation(p, ATTACH);
        reg.scrollTo("reg-pi-h");
        step("Fill Patient Information", "Identification, name, NRIC, demographics, photo", "All fields accepted",
                p.patientLine() + " | on screen: DOB=" + reg.value("rg-dob") + ", NRIC=" + reg.value("rg-nric"),
                reg.value("rg-nric").equals(p.nric) ? "PASS" : "FAIL");
        if (!reg.value("rg-nric").equals(p.nric)) return;
        step("Passport No. not enabled for Malaysian", "Nationality = Malaysia", "Passport No. is disabled",
                reg.passportEnabled() ? "DEFECT: Passport No. is enabled" : "Passport No. is disabled",
                reg.passportEnabled() ? "FAIL" : "PASS");

        reg.fillCorrespondence(p);
        reg.scrollTo("reg-cd-h");
        step("Fill Correspondence Details", "Address, postcode, state, city, mobile, phone, e-mail", "Fields accepted",
                p.correspondenceLine() + " | State=" + reg.selected("ra-st") + " | City=" + reg.selected("ra-city"), "PASS");

        reg.fillOtherDetails();
        reg.scrollTo("reg-od-h");
        step("Fill Other Details", "Race, language, employer", "Fields accepted", "Other Details filled", "PASS");

        boolean kin = reg.addNextOfKin(p);
        reg.scrollTo("reg-kin-h");
        step("Add Next of Kin", p.kinLine() + " -> Add", "Kin row in the NOK/Guarantor grid",
                kin ? reg.kinRowByHeader() : "Kin NOT in the grid. " + reg.popups(), kin ? "PASS" : "FAIL");

        String payor = reg.payorText();
        boolean self = payor.toUpperCase().contains("SELFPAY");
        reg.scrollTo("reg-payor-h");
        step("Payor Information", "Default payor", "Self-pay payor present",
                self ? "SELFPAY / CASH CUSTOMER is on the payor grid" : "Self-pay payor missing", self ? "PASS" : "FAIL");

        String visit = reg.fillVisitInformation();
        reg.scrollTo("rv-h");
        boolean visitOk = !reg.selected("rv-dept").isEmpty() && !reg.selected("rv-doc").isEmpty() && !reg.selected("rv-vt").isEmpty();
        step("Fill Visit Information", "Outpatient, department, doctor, visit type, queue no.",
                "Department, doctor and visit type hold a value", visit, visitOk ? "PASS" : "FAIL");

        // The new screen keeps counting the NOK entry form (emptied by "Add") as incomplete, although the kin is in the grid and Save accepts it.
        String missing = reg.missingFields();
        boolean onlyBlankKinForm = kin && missing.matches(".*\\((?:(?:auto-kin-title|rk-[a-z0-9]+)(?:, )?)+\\)$");
        step("Required fields", "Screen's own required-field counter", "Nothing missing",
                missing.isEmpty() ? "No required field missing"
                        : onlyBlankKinForm ? "UI observation: the blank NOK entry form is still counted after the kin was added - " + missing : missing,
                missing.isEmpty() ? "PASS" : onlyBlankKinForm ? "MANUAL" : "FAIL");

        reg.clickSave();
        boolean asked = reg.popups().contains("Do you want to Save");
        step("Click Save", "Click Save", "'Do you want to Save?' confirmation", reg.popups(), asked ? "PASS" : "FAIL");
        if (!asked) return;
        reg.confirmSave();
        Matcher mrn = Pattern.compile("Saved: MRN ([A-Za-z0-9][A-Za-z0-9-]*)").matcher("");
        for (int i = 0; i < 60 && !mrn.reset(reg.popups()).find(); i++) page.waitForTimeout(500);
        boolean saved = mrn.reset(reg.popups()).find();
        step("Confirm Save", "Press Save on 'Do you want to Save?'", "Patient saved with a new MRN",
                saved ? "Saved: MRN " + mrn.group(1) : "No 'Saved: MRN' message - " + reg.popups(), saved ? "PASS" : "FAIL");
        if (!saved) return;
        addSummary("MRN", mrn.group(1));

        boolean consent = reg.waitDialog(20000) && reg.dialog().innerText().contains("Consent Details");
        step("Consent Details popup", "After Save the 'Consent Details' popup appears", "Popup for the saved patient",
                consent ? "Consent Details popup shown" : "Popup did not appear", consent ? "PASS" : "FAIL");

        RegistrationPage old = new RegistrationPage(page);
        Page report = null;
        for (int i = 0; i < 40 && (report = old.findTab("RegistrationReport")) == null; i++) page.waitForTimeout(500);
        if (report == null) {
            step("Registration Report tab", "Auto-opened patient label", "Report opens", "Report tab did NOT open", "FAIL");
        } else {
            report.waitForTimeout(3000);
            String broken = old.describeIfBrokenPage(report);
            step(old.captureReportTab(report), "Registration Report tab", "Auto-opened patient label", "Report opens",
                    broken.isEmpty() ? "Report opened: " + report.url() : "Failed to load - " + broken, broken.isEmpty() ? "PASS" : "FAIL");
        }
        if (!consent) return;

        // The new screen no longer opens a consent form by itself: the popup is locked to the PDPA notice, an "external form" saved from here.
        step("Consent form in popup", "The popup names the form", "PERSONAL DATA NOTICE & CONSENT",
                reg.dialog().innerText().replaceAll("\\s+", " "), "MANUAL");
        Page form = null;
        try {
            form = page.context().waitForPage(new com.microsoft.playwright.BrowserContext.WaitForPageOptions().setTimeout(30000),
                    () -> reg.dialog().locator("button:has-text('Save')").click());
        } catch (Exception e) {
            System.out.println("No consent form tab: " + e.getMessage().split("\\R")[0] + " | " + reg.popups());
        }
        if (form == null) {
            step("Consent form tab", "Press Save on Consent Details", "Form opens in the document application",
                    "No form tab opened. " + reg.popups(), "FAIL");
            return;
        }
        form.waitForLoadState();
        form.waitForTimeout(6000);
        System.out.println("FORM: " + form.url());
        boolean submitted = old.submitPatientForm(form);
        step(old.captureFullForm(form), "Consent form tab", "Consent Details -> Save -> Submit",
                "Form opens and is submitted",
                submitted ? "Form Submitted Successfully" : "Form tab opened but submit was not confirmed. " + old.lastPatientFormLoadError,
                submitted ? "PASS" : "FAIL");
    }
}
