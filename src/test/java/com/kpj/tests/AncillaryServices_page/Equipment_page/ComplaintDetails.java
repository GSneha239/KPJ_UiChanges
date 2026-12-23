package com.kpj.tests.AncillaryServices_page.Equipment_page;

import com.kpj.tests.AncillaryServices_page.MaintenanceTestBase;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

public class ComplaintDetails extends MaintenanceTestBase {

    private static final DateTimeFormatter DMY = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    public ComplaintDetails() { super("AncillaryServices_Equipment_ComplaintDetails"); }

    public static void main(String[] args) { new ComplaintDetails().runTest(); }

    @org.junit.jupiter.api.Test
    void execute() { runTest(); }

    @Override
    protected void body() {
        start("Ancillary Services - Equipment/Asset - Complaint Details", "Ancillary Services > Equipment/Asset > Complaint Details",
                "New, fill the complaint, its dates and times, Add, Save.");
        var cd = new com.kpj.pages.AncillaryServices_page.Equipment_page.ComplaintDetails(page);
        if (!open(cd, "Equipment Asset -> Complaint Details")) return;
        if (!check("Click New", "Click New on the list", "The complaint form opens", cd.openForm("New", "/new"), "Form at " + cd.route())) return;

        String today = LocalDate.now().format(DMY);
        String entryDate = System.getProperty("entryDate", today), problemDate = System.getProperty("problemDate", today),
                reportedDate = System.getProperty("reportedDate", today), downDate = System.getProperty("downDate", today);
        String text = System.getProperty("complaintText", "Automated test complaint - equipment not powering on.");

        String location = cd.chooseAny("Location", null, 0);
        List<String> stores = cd.realOptions("Store");
        String store = "", equipment = "";
        int max = Math.min(Integer.getInteger("stores", 96), stores.size());
        for (int i = 0; i < max && equipment.isEmpty(); i++) {
            store = cd.choose("Store", stores.get(i));
            cd.pause(800);
            equipment = cd.chooseAny("Equipment", null, 0);
        }
        check("Select Location and Store", "Select a Location, then a Store", "Both are selected", !location.isEmpty() && !store.isEmpty(),
                "Location = " + location + "; Store = " + store);
        check("Select Equipment", "Select an Equipment (stores are scanned until one has equipment)", "An Equipment is selected", !equipment.isEmpty(),
                equipment.isEmpty() ? "The Equipment list is empty in all " + max + " store(s) tried" : "Equipment = " + equipment + " (store " + store + ")");

        String type = cd.chooseAny("Complaint Type", null, 0);
        String by = cd.chooseAny("Reported By", null, 0), status = cd.chooseAny("Status", null, 0);
        check("Select Complaint By, Reported By and Status", "Select Complaint Type, Reported By and Status", "All are selected",
                !type.isEmpty() && !by.isEmpty() && !status.isEmpty(),
                "Complaint Type = " + type + "; Reported By = " + by + "; Status = " + status
                        + (cd.hasField("Complaint By") ? "" : ". The new form has no 'Complaint By' field."));

        String heldText = cd.enter("Complaint Details", text), heldEntry = cd.enter("Entry Date", entryDate);
        check("Enter complaint details and Entry Date", "Type the complaint text and set the Entry Date", "Both are set",
                heldText.equals(text) && heldEntry.equals(entryDate), "Text = \"" + heldText + "\"; Entry Date = " + heldEntry);

        String to = cd.chooseAny("Reported To", null, 1), verified = cd.chooseAny("Verified By", null, 2);
        check("Select Reported To and Verified By", "Select Reported To and Verified By", "Both are selected", !to.isEmpty() && !verified.isEmpty(),
                "Reported To = " + to + "; Verified By = " + verified);

        String pd = cd.enter("Problem Date", problemDate), rd = cd.enter("Reported Date", reportedDate), category = cd.chooseAny("Complaint Category", null, 0);
        check("Select Problem Date, Reported Date and Complaint Category", "Set both dates and pick a Category", "All are set",
                pd.equals(problemDate) && rd.equals(reportedDate) && !category.isEmpty(), "Problem " + pd + "; Reported " + rd + "; Category = " + category);

        String pt = cd.time(cd.input("Problem Time"), System.getProperty("problemTime", "09:00"));
        String rt = cd.time(cd.input("Reported Time"), System.getProperty("reportedTime", "09:30"));
        check("Select Problem Time and Reported Time", "Set both times", "Both times are set", !pt.isEmpty() && !rt.isEmpty(), "Problem " + pt + "; Reported " + rt);

        String dd = cd.enterDown(downDate);
        check("Down From - enter Down Date", "Tick Is Down and set the Down Date", "The Down Date is set", dd.equals(downDate), "Down Date = " + dd);
        String dt = cd.downTime(System.getProperty("downTime", "10:00"));
        check("Select Down Time", "Set the Down Time", "The Down Time is set", !dt.isEmpty(), "Down Time = " + dt);

        int before = cd.addedRows();
        cd.press("Add");
        int after = cd.addedRows();
        check("Click Add", "Click Add to add the complaint line", "A row is added", after > before, "Rows " + before + " -> " + after + " " + cd.feedback(2000));
        saveStep(cd, "Click Save & success toast", "Click Save", cd::save);
    }
}
