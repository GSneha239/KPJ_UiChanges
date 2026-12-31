package com.kpj.tests.AncillaryServices_page.Equipment_page;

import com.kpj.tests.AncillaryServices_page.MaintenanceTestBase;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

public class PMSchedule extends MaintenanceTestBase {

    private static final DateTimeFormatter DMY = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    public PMSchedule() { super("AncillaryServices_Equipment_Preventive Maintenance Schedule"); }

    public static void main(String[] args) { new PMSchedule().runTest(); }

    @org.junit.jupiter.api.Test
    void execute() { runTest(); }

    @Override
    protected void body() {
        start("Ancillary Services - Equipment/Asset - PM Schedule", "Ancillary Services > Equipment/Asset > Preventive Maintenance Schedule",
                "Add, select a Store, enter the Year, check the schedule list, Submit.");
        var pm = new com.kpj.pages.AncillaryServices_page.Equipment_page.PMSchedule(page);
        if (!open(pm, "Equipment Asset -> Preventive Maintenance Schedule")) return;
        if (!check("Click Add", "Click Add on the list", "The schedule form opens", pm.openForm("Add", "/new"), "Form at " + pm.route())) return;
        List<String> stores = pm.realOptions("Store");
        String store = stores.isEmpty() ? "" : pm.choose("Store", stores.get(0));
        check("Select Store", "Select a Store", "A Store is selected", !store.isEmpty(), "Store = " + store);
        String year = System.getProperty("year", "01/01/" + (LocalDate.now().getYear() + 1));
        String held = pm.enter("Year", year);
        check("Enter Year", "Enter the Year " + year, "The Year is entered", held.equals(year), "Year = " + held);

        int rows = pm.dataRows(0), max = Math.min(Integer.getInteger("stores", 96), stores.size()), tried = 1;
        for (; tried < max && rows == 0; tried++) {
            store = pm.choose("Store", stores.get(tried));
            pm.pause(1500);
            rows = pm.dataRows(0);
        }
        check("Add the schedule line", "The Schedule List fills for the Store and Year (there is no separate Add button now)", "Equipment rows are listed",
                rows > 0, rows > 0 ? rows + " row(s) for store " + store : "The Schedule List is empty in all " + tried + " store(s) tried");
        if (rows == 0) not("BLOCKED", "Click Submit & success toast", "Click Submit", "A success message is shown", "no schedule row to submit");
        else saveStep(pm, "Click Submit & success toast", "Tick the first row and click Submit", pm::submitFirstRow);
        addSummary("Store", store);
        addSummary("Year", held);
    }
}
