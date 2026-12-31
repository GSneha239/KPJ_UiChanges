package com.kpj.tests.Ip;

import java.util.List;

/**
 * Report &gt; Report Console &gt; Inventory Report on the new UI; steps and options in {@link ReportGroupUiBase}. Read only.
 * -Dir.batch=1 to 5 picks which reports; each batch has its own HTML report.
 * -Dir.report=PO_Audit_Trail_Report runs one report into an HTML report of its own.
 */
public class InventoryReportsUiTest extends ReportGroupUiBase {

    private static final List<List<String>> BATCHES = List.of(
            List.of("Below Reorder", "Carbapenem Initiation 72 hour review", "Expired Item Return Detail", "Expired Item Return Summary", "GRN Detail", "GRN Items Details",
                    "GRN Return Details", "GRN Return Summary", "GRN Summary", "Indent Details Report", "Indent Summary Report"),
            List.of("In-House Material Consumption Report", "Issue Detail", "Issue Return Detail Report", "Issue Return Summary Report",
                    "Issue Summary", "Item Expiry", "Item Sales/Issue by consultant", "Item-Wise Inventory Consumption & Classification Report",
                    "Loan In Report", "Loan Out Report", "Medication Administration History"),
            List.of("Medicine Utilisation Analysis Report", "MRP Batch Adjustment Report", "National Antibiotic Non-ICU", "National Antibiotic Usage ICU",
                    "National Antibiotic Usage Surveillance Report", "Near To Expiry", "No. of DDD per 1000 Patient Day", "Non Moving Items",
                    "Pharmacy Daily Dispensing", "Pharmacy Turnaround Time Report", "PO Audit Trail Report"),
            List.of("PO Report", "Prescribing Rate Report", "Prescription Book", "Prescription Census Report",
                    "Purchase Request", "Sale Return Detail", "Sale Return Summary", "Sales Detail Report",
                    "Sales Summary Report", "Scheduled Drugs Sale", "Slow Moving Report / Inventory Aging Report"),
            List.of("Stock Adjustment Report", "Stock Balance", "Stock Issue/Transfer", "Stock Movement Report",
                    "Stock Variance", "Write Off Details Report", "Write off Summary"));
    private static final int BATCH = Integer.getInteger("ir.batch", 1);

    private static final String ONE = System.getProperty("ir.report", "");

    public InventoryReportsUiTest() {
        super("Report_InventoryReport" + (!ONE.isEmpty() ? "_" + ONE : BATCH == 1 ? "" : "_" + BATCH), "Inventory Report", ONE.isEmpty() ? BATCHES.get(BATCH - 1) : List.of(named(ONE)), "01/06/2026");
    }

    /** The report whose name, with every run of other characters as _, is the given one. */
    private static String named(String file) {
        return BATCHES.stream().flatMap(List::stream).filter(n -> n.replaceAll("[^A-Za-z0-9]+", "_").equals(file)).findFirst().orElseThrow(() -> new IllegalArgumentException("No Inventory report is called " + file));
    }
}
