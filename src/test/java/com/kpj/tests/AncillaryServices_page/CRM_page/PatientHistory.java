package com.kpj.tests.AncillaryServices_page.CRM_page;

import com.kpj.tests.AncillaryServices_page.MaintenanceTestBase;
/** Ancillary Services &gt; CRM &gt; CRM Patient Help Desk: patient, Patient Task, Add, Save, Close. -Dpatienthistory.mrn= pins the patient. */
public class PatientHistory extends MaintenanceTestBase {

    public PatientHistory() { super("AncillaryServices_CRM_PatientHistory"); }

    public static void main(String[] args) { new PatientHistory().runTest(); }

    @org.junit.jupiter.api.Test
    void execute() { runTest(); }

    @Override
    protected void body() {
        start("Ancillary Services - CRM - Patient History", "Ancillary Services > CRM > CRM Patient Help Desk", "Patient, Patient Task, Add, Save, Close.");
        var s = new com.kpj.pages.AncillaryServices_page.CRM_page.PatientHistory(page);
        if (!open(s, "CRM > CRM Patient Help Desk")) return;
        String mrn = s.searchPatient("Search Patient", System.getProperty("patienthistory.mrn"));
        if (!check("Load patient", "Search Patient and select one", "The patient is loaded", !mrn.isEmpty(), mrn.isEmpty() ? "No patient could be selected" : "Selected MRN " + mrn)) return;
        if (!check("Click Patient Task", "Click Patient Task", "The Patient Task popup opens", s.patientTask(), "Popup")) return;
        String task = "QA follow-up call " + java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("ddMMyy HHmmss"));
        check("Enter patient task", "Enter a unique Patient Task", "The task is accepted", task.equals(s.enterTask(task)), task);
        check("Click Add", "Click Add", "The task is in the popup's table", s.clickButton(s.dialog(), "Add") && s.taskListed(task), task);
        saveStep(s, "Click Save", "Save the task", () -> s.submit(s.dialog(), "Save"));
        s.closeDialog();
        check("Click Close", "Close the popup", "The popup is closed", page.getByRole(com.microsoft.playwright.options.AriaRole.DIALOG).count() == 0, "Closed");
    }
}
