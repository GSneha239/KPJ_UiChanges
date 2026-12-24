package com.kpj.tests.AncillaryServices_page.PatientFeedback_page;

import com.kpj.tests.AncillaryServices_page.MaintenanceTestBase;
/** Ancillary Services &gt; Patient Feedback List: Add, choose a patient, choose a template, Save, Back, Search. -Dmrn= and -Dtemplate= pin the patient / template. */
public class PatientFeedback extends MaintenanceTestBase {

    public PatientFeedback() { super("AncillaryServices_PatientFeedback"); }

    public static void main(String[] args) { new PatientFeedback().runTest(); }

    @org.junit.jupiter.api.Test
    void execute() { runTest(); }

    @Override
    protected void body() {
        start("Ancillary Services - Patient Feedback", "Ancillary Services > Patient Feedback List", "Add, patient, template, Save, Back, Search.");
        var s = new com.kpj.pages.AncillaryServices_page.PatientFeedback_page.PatientFeedback(page);
        if (!open(s, "Patient Feedback List")) return;
        if (!check("Click Add", "Click Add", "The Add Patient Feedback form opens", s.add(), s.route())) return;
        String mrn = s.searchPatient("Search patient", System.getProperty("mrn"));
        if (!check("Select patient", "Search patient and select one", "The patient is loaded", !mrn.isEmpty(), mrn.isEmpty() ? "No patient could be selected" : "Selected MRN " + mrn)) return;
        String template = s.chooseAny("Template", System.getProperty("template"), 0);
        if (!check("Select patient feedback template", "Choose a Template", "A template is selected", !template.isEmpty(), template.isEmpty() ? "No template offered" : template)) return;
        saveStep(s, "Click Save", "Save the feedback", () -> s.submit(page.locator("main").first(), "Save"));
        s.clickButton(page.locator("main").first(), "Back");
        check("Click Back", "Back to the list", "The list is shown", s.onList(), s.route());
        if (!write || !failed.isEmpty()) { not("NOT RUN", "Verify the record", "Search today's feedback for the MRN", "The record is listed", "nothing was saved"); return; }
        String today = java.time.LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        s.enter("From Date", today);
        s.enter("To Date", today);
        s.fill(s.textbox("MRN"), mrn);
        s.search();
        check("Click Search & verify the record is in the table", "Search from " + today + " for MRN " + mrn, "The record is listed", s.listContains(mrn), "List searched for " + mrn);
    }
}
