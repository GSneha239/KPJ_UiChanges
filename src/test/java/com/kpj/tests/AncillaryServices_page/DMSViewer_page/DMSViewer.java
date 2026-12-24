package com.kpj.tests.AncillaryServices_page.DMSViewer_page;

import com.kpj.tests.AncillaryServices_page.MaintenanceTestBase;
/** Ancillary Services &gt; DMS Viewer: patient search, enter a unique Remark, Save. -Ddms.mrn= pins the patient. SAVING REPLACES the patient's earlier remark. */
public class DMSViewer extends MaintenanceTestBase {

    public DMSViewer() { super("AncillaryServices_DMSViewer"); }

    public static void main(String[] args) { new DMSViewer().runTest(); }

    @org.junit.jupiter.api.Test
    void execute() { runTest(); }

    @Override
    protected void body() {
        start("Ancillary Services - DMS Viewer", "Ancillary Services > DMS Viewer", "Patient search, Remark, Save.");
        var s = new com.kpj.pages.AncillaryServices_page.DMSViewer_page.DMSViewer(page);
        if (!open(s, "DMS Viewer")) return;
        String mrn = s.searchPatient("Search Patient", System.getProperty("dms.mrn"));
        if (!check("Select patient", "Patient search, select one", "The patient is loaded", !mrn.isEmpty(), mrn.isEmpty() ? "No patient could be selected" : "Selected MRN " + mrn)) return;
        String before = s.remarkHeld();
        String remark = "QA remark " + java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("ddMMyy HHmmss"));
        if (!check("Enter remark", "Enter a unique Remark", "Accepted", remark.equals(s.remark(remark)), "'" + remark + "' (held before: '" + before + "')")) return;
        saveStep(s, "Click Save", "Save the remark", () -> s.submit(page.locator("main").first(), "Save"));
    }
}
