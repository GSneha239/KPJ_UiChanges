package com.kpj.tests.Ip;

import java.util.List;

/**
 * Report &gt; Report Console &gt; Financial Report on the new UI; steps and options in {@link ReportGroupUiBase}.
 * -Dfr.batch=1 to 7 picks which reports; each batch has its own HTML report.
 */
public class FinancialReportsUiTest extends ReportGroupUiBase {

    private static final List<String> FIRST_FIVE = List.of("Ageing Details All Payor Combine", "Ageing Summary All Payor Combine", "Allocation Report", "AR Ageing Details", "AR Ageing Summary");
    private static final List<String> NEXT_EIGHT = List.of("Authorized User Discount Analysis Report", "Batching Report", "Bill Status Report", "Bill Submission Tracking Report", "Bill vs E-Bill Submission",
            "Cancellation Report", "Cash Desk User Summary", "CCWD Recovery Report");
    private static final List<String> NEXT_ELEVEN = List.of("Collection Report for Payor (Ageing)", "Corporate Sales Report", "Credit Note Debit Note Report", "Credit Note Report", "Daily Collection Report - Consolidated",
            "Daily Collection Report - User", "Debit Note Report", "Deposit Allocation Report", "Discharge TAT for a Period", "Doctor Charge Detail", "Doctor Charge Summary");
    private static final List<String> FOURTH = List.of("Doctor Fee Details", "Doctor Fee Summary", "Doctor Revenue Detail", "Doctor Revenue Summary", "Drug Revenue Analysis", "E-Bill Output Submission Audit Trail",
            "E-Bill Submission Summary Report", "Financial Year-Wise: Doctor Revenue vs Discount", "Group-Sub Group Details", "Group-Sub Group Summary", "Individual Invoice Outstanding Report");
    private static final List<String> FIFTH = List.of("Insurance Topup Report", "Invoice Summary", "Maximum Limit Monitoring Report", "Outstanding Deposit", "Outstanding Doctor Payment", "P/L reports",
            "Patient Census Report", "Patient Ledger Report", "Pending Batching Report", "Periodic Planned Admission Cashless Status Report", "PM Care Report");
    private static final List<String> SIXTH = List.of("Profit Margin Report", "Refund Report", "Report for Estimates vs Actual", "Revenue Breakdown Analysis", "Revenue Performance by Category",
            "Revenue Performance by Week", "Self Outstanding Report", "Selfpay Worklist Report", "Statement Of Account", "Top Up Selfpay Report", "Unallocated Deposit Report");
    private static final List<String> LAST_THREE = List.of("AUC Report", "Unbilled Report - Detail", "Unbilled Report - Summary");
    private static final List<List<String>> BATCHES = List.of(FIRST_FIVE, NEXT_EIGHT, NEXT_ELEVEN, FOURTH, FIFTH, SIXTH, LAST_THREE);
    private static final int BATCH = Integer.getInteger("fr.batch", 1);

    public FinancialReportsUiTest() { super("Report_FinancialReport" + (BATCH == 1 ? "" : "_" + BATCH), "Financial Report", BATCHES.get(BATCH - 1), "01/06/2026"); }
}
