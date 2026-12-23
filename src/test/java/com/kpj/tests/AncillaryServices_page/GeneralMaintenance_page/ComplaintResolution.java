package com.kpj.tests.AncillaryServices_page.GeneralMaintenance_page;

import com.kpj.tests.AncillaryServices_page.MaintenanceTestBase;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

public class ComplaintResolution extends MaintenanceTestBase {

    private static final DateTimeFormatter DMY = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    public ComplaintResolution() { super("AncillaryServices_GeneralMaintenance_ComplaintResolution"); }

    public static void main(String[] args) { new ComplaintResolution().runTest(); }

    @org.junit.jupiter.api.Test
    void execute() { runTest(); }

    @Override
    protected void body() {
        start("Ancillary Services - General Maintenance - Complaint Resolution", "Ancillary Services > General Maintenance > Complaint Resolution",
                "Click a complaint; check its details; open the eye; fill the resolution; Save.");
        var cr = new com.kpj.pages.AncillaryServices_page.GeneralMaintenance_page.ComplaintResolution(page);
        if (!open(cr, "General Maintenance -> Complaint Resolution")) return;
        String from = System.getProperty("fromDate", LocalDate.now().minusYears(2).format(DMY));
        cr.enter("From Date", from);
        cr.search();
        int rows = cr.dataRows(0);
        if (!check("Read the complaints in the table", "Search from " + from + " and read the Complaint table", "The complaints are listed", rows > 0,
                rows > 0 ? rows + " complaint(s)" : "No complaint is listed (raise one with Complaint Detail first) " + cr.feedback(2000))) return;
        if (!check("Click on a row of data in the Complaint table", "Click the first complaint", "The row is selected", cr.clickComplaint(), "Clicked the first row")) return;
        List<Map<String, String>> details = cr.tableRows(1);
        if (!check("Verify the selected row is populated in Complaint Details", "Read the Complaint Details table", "Its details are shown", !details.isEmpty(),
                details.isEmpty() ? "The table is empty" : String.valueOf(details.get(0)))) return;
        if (!check("Click the view (eye) symbol", "Click the eye of the detail row", "The resolution form opens",
                cr.clickEye() && cr.hasField("Completed By"), "Screen " + cr.route())) return;

        person(cr, "Completed By", 0);
        person(cr, "Verified By", 1);
        String status = cr.chooseAny("Resolved Status", null, Integer.MAX_VALUE);
        check("Select Resolved Status", "Select Resolved Status", "A status is selected", !status.isEmpty(), "Resolved Status = " + status);
        person(cr, "Reported By", 0);
        String amount = System.getProperty("resolution.amount", "350");
        String held = cr.enter("Amount Incurred", amount);
        check("Enter Amount Incurred", "Enter the Amount Incurred", "The amount is accepted", held.startsWith(amount), "Amount = " + held);
        person(cr, "Employee", 0);
        cr.tickDown();
        String today = LocalDate.now().format(DMY), date = cr.enter("Down Date", today);
        check("Enter Down date", "Tick Down and enter the Down Date", "The date is accepted", date.equals(today), "Down Date = " + date);
        String time = cr.hasField("Down Time") ? cr.time(cr.input("Down Time"), "09:00") : "";
        check("Enter down time", "Enter the Down Time", "The time is accepted", !time.isEmpty(), "Down Time = " + time);
        saveStep(cr, "Click Save", "Click Save and read the message", cr::save);
    }

    /** Selects a person in either kind of drop-down. */
    private void person(com.kpj.pages.AncillaryServices_page.GeneralMaintenance_page.ComplaintResolution cr, String label, int index) {
        String name = "";
        if (cr.hasField(label)) {
            try { name = cr.chooseAny(label, null, index); } catch (Exception ignore) { }
            if (name.isEmpty()) name = cr.pickAny(label, index);
        }
        check(label.equals("Employee") ? "Select employee" : "Select " + label, "Select " + label, "A person is selected", !name.isEmpty(), label + " = " + name);
    }
}
