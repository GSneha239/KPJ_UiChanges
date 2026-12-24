package com.kpj.tests.AncillaryServices_page.CRM_page;

import com.kpj.tests.AncillaryServices_page.MaintenanceTestBase;
/** Ancillary Services &gt; CRM &gt; CRM Patient Analysis Report: Visit Date from 14 days ago, Search, tick a patient, Save Data, motive, consent, OK without a document
(refused), attach a text file, Add, OK. -Dpatientdataextraction.file= uses your own file. SAVES A REAL EXTRACTION RECORD when writing is on. */
public class PatientDataExtraction extends MaintenanceTestBase {

    public PatientDataExtraction() { super("AncillaryServices_CRM_PatientDataExtraction"); }

    public static void main(String[] args) { new PatientDataExtraction().runTest(); }

    @org.junit.jupiter.api.Test
    void execute() { runTest(); }

    @Override
    protected void body() {
        start("Ancillary Services - CRM - Patient Data Extraction", "Ancillary Services > CRM > CRM Patient Analysis Report", "Search, select, Save Data, motive, consent, document, OK.");
        var s = new com.kpj.pages.AncillaryServices_page.CRM_page.PatientDataExtraction(page);
        if (!open(s, "CRM > CRM Patient Analysis Report")) return;
        var f = java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy");
        String from = java.time.LocalDate.now().minusDays(14).format(f);
        if (!check("Enter visit date", "Tick Visit Date, From = " + from, "The date is accepted", from.equals(s.visitDateFrom(from)), from)) return;
        int rows = s.searchPatients();
        if (!check("Click Search", "Click Search", "Patients are listed", rows > 0, rows + " row(s) on the first page")) return;
        String mrn = s.tickFirstPatient();
        if (!check("Select a row", "Tick the first patient", "The row is selected", !mrn.isEmpty(), "MRN " + mrn)) return;
        if (!check("Click Save Data", "Click Save Data", "Extraction Details opens", s.saveData(), "Popup")) return;
        String motive = "QA extraction " + java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("ddMMyy HHmmss"));
        check("Enter motive of extraction", "Enter the motive", "Accepted", motive.equals(s.motive(motive)), motive);
        check("Tick consent given", "Tick Consent given", "Ticked", s.consent(), "Ticked");
        if (write) {
            String refused = s.submit(s.dialog(), "OK");
            check("Click OK (before any document)", "Click OK without a document", "Refused: consent needs a document",
                    !com.kpj.pages.AncillaryServices_page.MaintenanceScreen.saved(refused) && page.getByRole(com.microsoft.playwright.options.AriaRole.DIALOG).count() > 0, refused);
        } else not("NOT RUN", "Click OK (before any document)", "Click OK without a document", "Refused", "read-only run");
        java.nio.file.Path file;
        try {
            String own = System.getProperty("patientdataextraction.file");
            file = own != null ? java.nio.file.Path.of(own) : java.nio.file.Files.writeString(java.nio.file.Files.createTempFile("qa_extraction", ".txt"), motive);
        } catch (java.io.IOException e) { check("Attach file", "Create a text file", "Created", false, e.toString()); return; }
        if (!check("Attach file", "Choose File", "The file is picked", s.attach(s.dialog(), "Choose File", file), file.getFileName().toString())) return;
        check("Click Add", "Click Add", "The document is listed", s.clickButton(s.dialog(), "Add") && s.dialog().innerText().contains(".txt"), "Document list");
        saveStep(s, "Click OK", "Save the extraction", () -> s.submit(s.dialog(), "OK"));
    }
}
