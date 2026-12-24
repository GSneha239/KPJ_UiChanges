package com.kpj.tests.AncillaryServices_page.HQM_page;

import com.kpj.tests.AncillaryServices_page.MaintenanceTestBase;
/** Ancillary Services &gt; NABH &gt; Incident Reporting: Add, victim details, Template Details, Save, verify in the list. SAVES A REAL INCIDENT when writing is on. */
public class IncidentReporting extends MaintenanceTestBase {

    public IncidentReporting() { super("AncillaryServices_HQM_IncidentReporting"); }

    public static void main(String[] args) { new IncidentReporting().runTest(); }

    @org.junit.jupiter.api.Test
    void execute() { runTest(); }

    @Override
    protected void body() {
        start("Ancillary Services - NABH - Incident Reporting", "Ancillary Services > NABH > Incident Reporting", "Add, details, template, Save, list.");
        var s = new com.kpj.pages.AncillaryServices_page.HQM_page.IncidentReporting(page);
        if (!open(s, "NABH > Incident Reporting")) return;
        if (!check("Click Add", "Click Add", "The Add Incident Report form opens", s.add(), s.route())) return;
        String victim = "Norasmi " + java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("ddMMyy HHmmss"));
        String[][] values = {{"Name Of The Victim", victim}, {"Employee Department", "Emergency"}, {"Remark", "Test_SL"}, {"Event Details", "Incident"},
                {"Place of Occurrence", "ward"}, {"Other Responsible Department", "Emergency"}};
        for (String[] v : values) check("Enter " + v[0], "Type " + v[1], "The box holds it", v[1].equals(s.fill(s.textbox(v[0]), v[1])), v[1]);
        check("Set Incident Time", "Type 10:00", "The time is held", "10:00".equals(s.incidentTime("10:00")), "10:00");
        String status = s.chooseAny("Status", "Open", 0);
        check("Select Incident Status", "Choose Status", "Selected", !status.isEmpty(), status);
        check("Open Template Details", "Open the tab", "The tab is shown", s.tab("Template Details"), "Shown");
        String template = s.chooseAny("Template", null, 0);
        if (template.isEmpty()) not("SKIPPED", "Select Template", "Choose a Template", "Selected", "no template is offered");
        else {
            check("Select Template", "Choose a Template", "Selected", true, template);
            check("Click Add (Template)", "Click Add", "The template is added", s.clickButton(page.locator("main").first(), "Add"), template);
        }
        saveStep(s, "Click Save", "Save the incident", () -> s.submit(page.locator("main").first(), "Save"));
        if (!write || !failed.isEmpty()) { not("NOT RUN", "Verify the new incident in the list", "Search today's incidents", "The incident is listed", "nothing was saved"); return; }
        if (!s.onList()) s.clickButton(page.locator("main").first(), "Back");
        s.search();
        check("Verify the new incident in the list", "Search today's incidents for " + victim, "The incident is listed", s.listContains(victim), "List searched for " + victim);
    }
}
