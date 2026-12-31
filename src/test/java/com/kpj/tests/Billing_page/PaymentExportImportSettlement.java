package com.kpj.tests.Billing_page;

import com.kpj.pages.Billing_page.PaymentSettlement.PaymentExportImport;
import com.kpj.tests.BillingFlow;

import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Billing &gt; Payment Export Import of the redesigned nHIS UI: Display, Export to Excel, Import From Excel (right and wrong files) and Save.
 *
 * <p>Save records a real payment that cannot be taken back, so the browser stops it. Only when a bill made for these tests is given with
 * {@code -Dpei.invoice=} and {@code -Dpei.payor=} is RM 1.00 ({@code -Dpei.amount=}) settled on that bill, and on no other.</p>
 */
public class PaymentExportImportSettlement extends BillingFlow {

    private static final String INVOICE = System.getProperty("pei.invoice", "").trim(), AMOUNT = System.getProperty("pei.amount", "1.00").trim();
    private static final String PAYOR = System.getProperty("pei.payor", "AIA BHD. (INDIVIDUAL)").trim(), PAYMODE = System.getProperty("pei.paymode", "Bank Transfer / E-Transfer").trim();
    private static final String IMPORT = "Import From Excel";

    private PaymentExportImport pe;
    private String bill = "", total = "", balance = "", today = "";

    public PaymentExportImportSettlement() { super("Billing_Payment export import"); }

    public static void main(String[] args) {
        PaymentExportImportSettlement t = new PaymentExportImportSettlement();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Billing - Payment export import", "Billing > Payment Export Import", "List the unpaid bills of a company, export them, import the filled file and wrong files, and check Save. " + (INVOICE.isEmpty() ? "No payment is recorded." : "RM " + AMOUNT + " is settled on the test bill " + INVOICE + "."));
        pe = new PaymentExportImport(page);
        if (!start(pe)) return;
        pe.guardPayments();
        today = pe.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));

        emptyScreen();
        boolean[] listed = {false};
        action("display", () -> listed[0] = display());
        if (listed[0]) {
            exportFile();
            wrongFiles();
            rightFiles();
            saveChecks();
            settle();
        }
        summary();
    }

    private void emptyScreen() {
        action("before a company", () -> {
            String said = pe.display();
            result("Display without a Receivable", "Click Display before anything is selected", "A message asks for the payor", said.toLowerCase().contains("payor"), "Message shown: \"" + said + "\"", "No message asks for the payor.");
            said = pe.tapAndWait(IMPORT, 4000);
            result("Import without a file", "Click " + IMPORT + " before a file is chosen", "A message asks for a file", said.toLowerCase().contains("select a file"), "Message shown: \"" + said + "\"", "No message asks for a file.");
            pe.fresh();
            result("Save before anything is listed", "Look at the Save button", "Save is disabled", !pe.usable("Save"), "Save is disabled", "Save can be clicked although nothing is listed.");
            String payor = pe.payor(PAYOR);
            boolean set = pe.ok();
            said = pe.display();
            result("Display without a PayMode", "Select the Receivable and click Display", "A message asks for the PayMode", set && said.toLowerCase().contains("paymode"), payor + " selected. Message shown: \"" + said + "\"", "No message asks for the PayMode.");
        });
    }

    private boolean display() {
        String mode = pe.paymode(PAYMODE);
        if (!result("Select the Receivable and the PayMode", "Select the Receivable and the PayMode", "Both are selected", pe.ok(), PAYOR + ", " + mode, "They could not be selected.")) return false;
        String said = pe.display();
        List<String> rows = pe.rows();
        int n = pe.billCount();
        boolean ok = result("Display the bills", "Click Display", "The unpaid bills of the company are listed", !rows.isEmpty() && n > 0 && rows.stream().allMatch(r -> r.startsWith(PAYOR + " |")), n + " bill(s) listed. First: " + first(rows), "The unpaid bills of " + PAYOR + " are not listed. " + said);
        if (!ok) return false;
        bill = pe.cell("tranno", "");
        total = pe.cell("totalbillamount", bill).replace(",", "");
        balance = pe.cell("balanceamtnonselfbeforesettlement", bill).replace(",", "");
        return result("Amounts of the bill", "Read the amounts of the first bill", "The balance is not more than the total", number(balance) > 0 && number(balance) <= number(total), "Bill " + bill + ": total " + total + ", balance " + balance, "Bill " + bill + " shows total " + total + " and balance " + balance + ".");
    }

    private void exportFile() {
        action("export", () -> {
            int shown = pe.billCount();
            boolean made = pe.export();
            List<String> lines = pe.exported;
            result("Export to Excel", "Click Export to Excel", "A file is downloaded with one line for each bill", made && lines.size() == shown + 1, pe.exportName + " with " + (lines.size() - 1) + " bill(s)", made ? "The file " + pe.exportName + " has " + (lines.size() - 1) + " bill(s), but the screen lists " + shown + "." : "No file was downloaded.");
            if (made) result("Check the exported file", "Look for bill " + bill + " in the file", "The column names and the bill are in the file", lines.get(0).equals(PaymentExportImport.HEADER) && lines.stream().anyMatch(l -> l.contains("\"" + bill + "\"") && l.contains("\"" + balance + "\"")),
                    "Bill " + bill + " is in the file with balance " + balance, "The file does not have the expected columns, or bill " + bill + " with balance " + balance + " is not in it.");
        });
    }

    /** A line for the bill of this test; {@code null} keeps the right value. */
    private List<String> line(String date, String bankNo, String receipt, String invoice, String settle) {
        return PaymentExportImport.line(PAYOR, date == null ? today : date, bankNo == null ? "TEST" + pe.stamp : bankNo, receipt == null ? AMOUNT : receipt, invoice == null ? bill : invoice, total, balance, settle == null ? AMOUNT : settle, PAYMODE, "Automation " + pe.stamp);
    }

    private void wrongFiles() {
        refused("a file with other columns", "a,b,c\n1,2,3\n", "no valid data");
        refused("a file without a Bank Transaction No.", PaymentExportImport.csv(PaymentExportImport.HEADER, line(null, "", null, null, null)), "bank transaction no");
        refused("a file without a Date", PaymentExportImport.csv(PaymentExportImport.HEADER, line("", null, null, null, null)), "date");
        refused("an amount to be settled that is more than the receipt", PaymentExportImport.csv(PaymentExportImport.HEADER, line(null, null, "1.00", null, "5.00")), "cannot exceed receipt amount");
        String more = String.format("%.2f", number(balance) + 100);
        refused("an amount that is more than the balance of the bill", PaymentExportImport.csv(PaymentExportImport.HEADER, line(null, null, more, null, more)), "");
        action("unknown bill", () -> {
            String said = pe.importCsv("unknown" + pe.stamp, PaymentExportImport.csv(PaymentExportImport.HEADER, line(null, null, null, "IPB999999999", null)));
            boolean loaded = pe.rows().stream().anyMatch(r -> r.contains("IPB999999999"));
            result("Import an invoice number that does not exist", "Import a file with invoice IPB999999999", "A message is shown and the invoice is not listed", !loaded && !said.isEmpty(), "Message shown: \"" + said + "\"",
                    loaded ? "The invoice IPB999999999 does not exist, but it is accepted and listed for payment." : "No message was shown.");
        });
    }

    private void refused(String what, String content, String words) {
        action(what, () -> {
            String said = pe.importCsv("wrong" + pe.stamp, content);
            boolean listed = pe.rows().stream().anyMatch(r -> r.contains("TEST" + pe.stamp)) || said.toLowerCase().contains("successfully");
            result("Import " + what, "Choose the file and click " + IMPORT, "A message is shown and nothing is listed for payment", !said.isEmpty() && !listed && said.toLowerCase().contains(words), "Message shown: \"" + said + "\"", listed ? "The file was accepted." : "No clear message was shown.");
        });
    }

    private void rightFiles() {
        action("import csv", () -> imported("Import a filled file (.csv)", pe.importCsv("payment" + pe.stamp, PaymentExportImport.csv(PaymentExportImport.HEADER, line(null, null, null, null, null)))));
        action("import xlsx", () -> imported("Import a filled file (.xlsx)", pe.importFile("payment" + pe.stamp + ".xlsx", PaymentExportImport.workbook(PaymentExportImport.HEADER, line(null, null, null, null, null)))));
    }

    private boolean imported(String name, String said) {
        List<String> rows = pe.rows();
        boolean right = rows.size() == 1 && rows.get(0).contains(bill) && rows.get(0).contains("TEST" + pe.stamp) && pe.amount("billsettledamount", bill) == number(AMOUNT);
        return result(name, "Fill in the date, bank transaction no., receipt amount and amount to be settled for bill " + bill + " and click " + IMPORT, "A success message appears and the bill is listed with RM " + AMOUNT + " to be settled",
                right && said.toLowerCase().contains("successfully") && pe.usable("Save"), "Message shown: \"" + said + "\". Listed: " + first(rows), "The bill is not listed as it is in the file. Listed: " + first(rows) + ".");
    }

    /** With nothing entered there is nothing to pay. Should the screen send it all the same, the browser stops it. */
    private void saveChecks() {
        action("save with nothing entered", () -> {
            pe.display();
            pe.stoppedBills = -1;
            String said = pe.tapAndWait("Save", 5000);
            int sent = pe.stoppedBills;
            if (sent >= 0) pe.lastToast = ""; // the "Error" comes from the request this test stopped, not from a check of the screen
            result("Save without any payment entered", "Click Display, then Save, without importing a file", "A message says that no payment is entered", sent < 0 && !said.isEmpty(), "Message shown: \"" + said + "\"",
                    sent < 0 ? "No message was shown." : "The screen shows no message and sends " + sent + " bill(s) with nothing to pay. This test stopped it, so nothing was recorded.");
            pe.fresh();
        });
    }

    private void settle() {
        String how = "Click Save";
        if (INVOICE.isEmpty()) {
            action("save", () -> {
                pe.fresh();
                manual("Save the payment", how, "The success message appears and the balance of the bill is lower", "No payment was recorded: it cannot be taken back, so the test only saves for a bill that was made for it. Please note that Save records the payment at once, without asking \"Are you sure?\".");
            });
            return;
        }
        action("save", () -> {
            reopen();
            pe.payor(PAYOR);
            pe.paymode(PAYMODE);
            pe.display();
            boolean there = pe.rows().stream().anyMatch(r -> r.contains(INVOICE));
            if (!result("Save the payment - find the bill", "Display the bills of " + PAYOR, "The test bill " + INVOICE + " is listed", there, "Bill " + INVOICE + " is listed", "The bill " + INVOICE + " is not listed, so nothing was paid.")) return;
            bill = INVOICE;
            total = pe.cell("totalbillamount", bill).replace(",", "");
            balance = pe.cell("balanceamtnonselfbeforesettlement", bill).replace(",", "");
            if (!imported("Save the payment - import the file", pe.importCsv("pay" + pe.stamp, PaymentExportImport.csv(PaymentExportImport.HEADER, line(null, null, null, null, null))))) return;
            pe.allow(INVOICE);
            pe.saveOnScreen("Save");
            pe.allow("");
            if (!saved(pe, "Verify success toast message", "Click Save; read the message shown")) return;
            reopen();
            pe.payor(PAYOR);
            pe.paymode(PAYMODE);
            pe.display();
            double left = number(balance) - number(AMOUNT), now = pe.rows().stream().anyMatch(r -> r.contains(INVOICE)) ? pe.amount("balanceamtnonselfbeforesettlement", INVOICE) : 0;
            result("Verify entered data is stored", "Display the bills again and read the balance of " + INVOICE, "The balance is RM " + AMOUNT + " lower", Math.abs(left - now) < 0.005, "Balance before " + balance + ", now " + String.format("%.2f", now), "The balance was " + balance + " and is now " + String.format("%.2f", now) + ".");
        });
    }

    private static double number(String s) { try { return Double.parseDouble(s.replace(",", "").trim()); } catch (NumberFormatException e) { return -1; } }
}
