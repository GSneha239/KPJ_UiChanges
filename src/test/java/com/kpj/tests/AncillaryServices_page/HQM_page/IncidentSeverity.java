package com.kpj.tests.AncillaryServices_page.HQM_page;

import com.kpj.tests.AncillaryServices_page.MaintenanceTestBase;
/** Ancillary Services &gt; NABH &gt; Incident Severity: read the levels, add the next code with an unused remark, Submit, verify in the table. SAVES A REAL MASTER RECORD when writing is on. */
public class IncidentSeverity extends MaintenanceTestBase {

    public IncidentSeverity() { super("AncillaryServices_HQM_IncidentSeverity"); }

    public static void main(String[] args) { new IncidentSeverity().runTest(); }

    @org.junit.jupiter.api.Test
    void execute() { runTest(); }

    @Override
    protected void body() {
        start("Ancillary Services - NABH - Incident Severity", "Ancillary Services > NABH > Incident Severity", "Read levels, enter a new one, Submit, verify.");
        var s = new com.kpj.pages.AncillaryServices_page.HQM_page.IncidentSeverity(page);
        if (!open(s, "NABH > Incident Severity")) return;
        java.util.List<String[]> levels = s.levels();
        if (!check("Read the severity levels already in the table", "Read the table", "The levels are listed", !levels.isEmpty(), levels.size() + " level(s)")) return;
        int top = 0;
        java.util.Set<String> used = new java.util.HashSet<>();
        for (String[] l : levels) {
            used.add(l[1].toLowerCase());
            try { top = Math.max(top, Integer.parseInt(l[0].trim())); } catch (NumberFormatException ignore) { }
        }
        String code = String.format("%03d", top + 1), remark = "Catastrophic / Sentinel event";
        if (used.contains(remark.toLowerCase())) remark = "QA severity " + code;
        final String wanted = remark;
        String guid = java.util.UUID.randomUUID().toString();
        check("Enter code", "Code " + code, "Held", code.equals(s.fill(s.textbox("Code *"), code)), code);
        check("Enter remark", "Remark " + wanted, "Held", wanted.equals(s.fill(s.textbox("Remark *"), wanted)), wanted);
        check("Enter MIMS GUID", "A fresh GUID", "Held", guid.equals(s.fill(s.textbox("Enter MIMS GUID"), guid)), guid);
        check("Enter MIMS Description", "Description", "Held", wanted.equals(s.fill(s.textbox("Enter MIMS Description"), wanted)), wanted);
        String type = s.pickAny("MIMS Type", 0);
        check("Select MIMS Type", "Choose a MIMS Type", "Selected", !type.isEmpty(), type);
        saveStep(s, "Click Submit", "Submit the new level", () -> s.submit(page.locator("main").first(), "Submit"));
        if (!write || !failed.isEmpty()) { not("NOT RUN", "Verify the data added is populated in the table", "Find the new level", "Listed", "nothing was saved"); return; }
        check("Verify the data added is populated in the table", "Search the table for " + wanted, "The new level is listed", s.listContains(wanted), wanted);
    }
}
