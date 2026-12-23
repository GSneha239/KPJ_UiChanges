package com.kpj.tests.AncillaryServices_page.GeneralMaintenance_page;

import com.kpj.tests.AncillaryServices_page.MaintenanceTestBase;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

public class ComplaintDetails extends MaintenanceTestBase {

    private static final DateTimeFormatter DMY = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    public ComplaintDetails() { super("AncillaryServices_GeneralMaintenance_ComplaintDetails"); }

    public static void main(String[] args) { new ComplaintDetails().runTest(); }

    @org.junit.jupiter.api.Test
    void execute() { runTest(); }

    @Override
    protected void body() {
        start("Ancillary Services - General Maintenance - Complaint Details", "Ancillary Services > General Maintenance > Complaint Detail",
                "New; complaint type, department, people, status and details; Add; Save.");
        var cd = new com.kpj.pages.AncillaryServices_page.GeneralMaintenance_page.ComplaintDetails(page);
        if (!open(cd, "General Maintenance -> Complaint Detail")) return;
        check("Read the complaints already listed", "Read the complaint list", "The list is shown", cd.listReady(), "Rows: " + cd.rowCount(0));
        if (!check("Click New", "Click New", "The form opens with the next Complaint No.", cd.openForm("New", "/new"), "Form at " + cd.route())) return;
        String number = cd.value("Complaint No");

        String type = cd.chooseAny("Complaint Type", System.getProperty("complaint.type", "Damage"), 0);
        check("Select complaint type", "Select the Complaint Type", "A type is selected", !type.isEmpty(), "Complaint Type = " + type);
        String dept = cd.chooseAny("Department", System.getProperty("complaint.department", "MEDICAL WARD"), 0);
        check("Select department", "Select the Department", "A department is selected", !dept.isEmpty(), "Department = " + dept);
        String to = cd.pickAny("Reported To", 1);
        check("Select reported to", "Select Reported To", "A person is selected", !to.isEmpty(), "Reported To = " + to);
        String ver = cd.pickAny("Verified By", 2);
        check("Select verified by", "Select Verified By", "A person is selected", !ver.isEmpty(), "Verified By = " + ver);
        String text = System.getProperty("complaint.details",
                "Water is leaking from the ceiling above the nurses' station; the ceiling board is stained and needs repair.");
        String held = cd.enter("Complaint Details", text);
        check("Enter complaint details", "Enter the Complaint Details text", "The text is accepted", held.equals(text), "Entered: \"" + held + "\"");
        String by = cd.pickAny("Reported By", 0);
        check("Select reported by", "Select Reported By", "A person is selected", !by.isEmpty(), "Reported By = " + by);
        String status = cd.chooseAny("Status", null, 0);
        check("Select status", "Select Status", "A status is selected", !status.isEmpty(), "Status = " + status);

        cd.press("Add");
        String message = cd.feedback(2000);
        boolean added = !cd.text().contains("No lines added");
        check("Click Add", "Click Add", "The entry is added to the Complaint Details list", added, added ? "Line added" : "No line added " + message);
        saveStep(cd, "Click Save", "Click Save and read the message", cd::save);
        addSummary("Complaint No.", number);
    }
}
