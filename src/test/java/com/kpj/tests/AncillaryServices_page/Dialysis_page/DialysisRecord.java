package com.kpj.tests.AncillaryServices_page.Dialysis_page;

import com.kpj.tests.AncillaryServices_page.MaintenanceTestBase;
/** Ancillary Services &gt; Dialysis &gt; Dialysis Record: Add, patient, record details, timewise parameters, Save, verify in the list. -Ddialysisrecord.mrn= pins the patient. */
public class DialysisRecord extends MaintenanceTestBase {

    public DialysisRecord() { super("AncillaryServices_Dialysis_DialysisRecord"); }

    public static void main(String[] args) { new DialysisRecord().runTest(); }

    @org.junit.jupiter.api.Test
    void execute() { runTest(); }

    @Override
    protected void body() {
        start("Ancillary Services - Dialysis - Dialysis Record", "Ancillary Services > Dialysis > Dialysis Record List", "Add, details, timewise parameters, Save, list.");
        var s = new com.kpj.pages.AncillaryServices_page.Dialysis_page.DialysisRecord(page);
        if (!open(s, "Dialysis > Dialysis Record List")) return;
        if (!check("Click Add", "Click Add", "The Add Dialysis Record form opens", s.add(), s.route())) return;
        check("Open the Dialysis Record Details tab", "Open the tab", "The tab is shown", s.tab("Dialysis Record Details"), "Shown");
        String mrn = s.searchPatient("Search patient", System.getProperty("dialysisrecord.mrn"));
        if (!check("Enter MRN", "Search patient and select one", "The patient is loaded", !mrn.isEmpty(), mrn.isEmpty() ? "No patient could be selected" : "Selected MRN " + mrn)) return;
        String remark = "QA dialysis " + java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("ddMMyy HHmmss"));
        String[][] values = {{"Pre BP (mmHg)", "120"}, {"Pre Weight (Kg)", "70"}, {"Post BP (mmHg)", "118"}, {"Post Weight (Kg)", "68"}, {"Dialyzer", "F6"},
                {"Weight Loss (Kg)", "2"}, {"Weight Gain (Kg)", "1"}, {"Hrs of Dialysis", "4"}, {"Heparin", "5000"}, {"Blood Flow (ml)", "300"}, {"Dialysate", "500"},
                {"Special Instruction", "None"}, {"Ultrafiltration (Kg)", "2"}, {"TBP (Ltrs)", "60"}, {"Transfusion", "None"}, {"Dialysis Membrane", "Polysulfone"}, {"Remark", remark}};
        for (String[] v : values) check("Enter " + v[0], "Type " + v[1], "The box holds it", v[1].equals(s.fill(s.textbox(v[0]), v[1])), v[1]);
        String doneBy = s.chooseAny("Done By", "NURSE", 0);
        check("Select done by", "Choose Done By", "Selected", !doneBy.isEmpty(), doneBy);
        String dept = s.chooseAny("Department", "HAEMODIALYSIS", 0);
        check("Select department", "Choose Department", "Selected", !dept.isEmpty(), dept);
        String doctor = s.doctor();
        if (doctor.isEmpty()) doctor = s.chooseDoctor();
        check("Check the doctor field", "Autofilled, otherwise chosen", "A doctor is shown", !doctor.isEmpty(), doctor);
        check("Open the Timewise Parameter Details tab", "Open the tab", "The tab is shown", s.tab("Timewise Parameter Details"), "Shown");
        int filled = s.timewise(1);
        check("Fill Timewise Parameter Details records", "First three parameters of the first time row", "The values are held", filled == 3, filled + " box(es) hold their value");
        saveStep(s, "Click Save", "Save the dialysis record", () -> s.submit(page.locator("main").first(), "Save"));
        if (!write || !failed.isEmpty()) { not("NOT RUN", "Verify the data row added in the table", "Search today's records", "The record is listed", "nothing was saved"); return; }
        if (!s.onList()) s.clickButton(page.locator("main").first(), "Back");
        s.search();
        check("Verify the data row added in the table", "Search today's records for MRN " + mrn, "The record is listed", s.listContains(mrn), "List searched for " + mrn);
    }
}
