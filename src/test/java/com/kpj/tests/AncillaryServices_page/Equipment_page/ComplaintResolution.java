package com.kpj.tests.AncillaryServices_page.Equipment_page;

import com.kpj.tests.AncillaryServices_page.MaintenanceTestBase;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

public class ComplaintResolution extends MaintenanceTestBase {

    private static final DateTimeFormatter DMY = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    public ComplaintResolution() { super("AncillaryServices_Equipment_ComplaintResolution"); }

    public static void main(String[] args) { new ComplaintResolution().runTest(); }

    @org.junit.jupiter.api.Test
    void execute() { runTest(); }

    @Override
    protected void body() {
        start("Ancillary Services - Equipment/Asset - Complaint Resolution", "Ancillary Services > Equipment/Asset > Complaint Resolution",
                "Search equipment complaints by date range, location and store. Nothing is saved.");
        var cr = new com.kpj.pages.AncillaryServices_page.Equipment_page.ComplaintResolution(page);
        if (!open(cr, "Equipment Asset -> Complaint Resolution")) return;
        String from = System.getProperty("fromDate", LocalDate.now().minusYears(2).format(DMY)), to = System.getProperty("toDate", LocalDate.now().format(DMY));
        String f = cr.enter("From Date", from), t = cr.enter("To Date", to);
        check("Enter From Date and To Date", "Enter From " + from + " and To " + to, "Both dates are entered", f.equals(from) && t.equals(to), f + " / " + t);
        String location = cr.chooseAny("Location", null, 0);
        check("Select Location", "Select a Location", "A Location is selected", !location.isEmpty(), "Location = " + location);
        List<String> stores = cr.realOptions("Store");
        String store = stores.isEmpty() ? "" : cr.choose("Store", stores.get(0));
        check("Select Store", "Select a Store", "A Store is selected", !store.isEmpty(), "Store = " + store);

        cr.search();
        int rows = cr.dataRows(0);
        int max = Math.min(Integer.getInteger("stores", 96), stores.size()), tried = 1;
        for (; tried < max && rows == 0; tried++) {
            store = cr.choose("Store", stores.get(tried));
            cr.search();
            rows = cr.dataRows(0);
        }
        check("Click Search & verify the result", "Click Search and read the Complaint table (other stores are tried when empty)", "Matching complaints are listed",
                rows > 0, rows > 0 ? rows + " row(s) for store " + store + " (" + tried + " tried)" : "No complaint rows in any of " + tried + " store(s) " + cr.feedback(2000));
        addSummary("From / To", from + " -> " + to);
        addSummary("Result rows", String.valueOf(rows));
    }
}
