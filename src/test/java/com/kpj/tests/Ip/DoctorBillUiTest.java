package com.kpj.tests.Ip;

import com.kpj.pages.newui.DoctorBillPage;
import com.microsoft.playwright.Page;

/**
 * Billing &gt; Doctor Share &gt; Doctor Bill on the new UI: search, tick one charge, remark, Save. Each run raises a real
 * doctor bill on the test server: the smallest doctor share of a test-looking patient is picked, or the bill given with
 * -Ddb.bill. -Ddb.from sets the From date.
 */
public class DoctorBillUiTest extends IpUiBase {

    private static final String FROM = System.getProperty("db.from", "06/04/2026");
    private static final String BILL = System.getProperty("db.bill", "");
    private static final String WHO = "(?i).*(\\bTs |test|auto ).*";

    public DoctorBillUiTest() { super("Billing_DoctorBill", "Doctor Bill", "/billing/doctor-bill", "Doctor Share"); }

    @Override
    protected String area() { return "Billing"; }

    @Override
    protected void screen() {
        DoctorBillPage db = new DoctorBillPage(page);
        check("Screen sections", "Read the screen", "Filters, the charge list and Bill details are shown", headers(),
                has("Search") && has("Save") && headers().contains("Share Amount"));

        String from = db.fromDate(FROM);
        db.search();
        int before = db.count();
        DoctorBillPage.Charge charge = db.billable().stream()
                .filter(c -> BILL.isEmpty() ? c.text().matches(WHO) : c.bill().equals(BILL))
                .min(java.util.Comparator.comparingDouble(DoctorBillPage.Charge::share)).orElse(null);
        check("Search charges", "From date " + from + ", Search", "Charges with a doctor share are listed",
                before + " rows" + (charge == null ? " | no usable charge" : " | picked " + charge.text()), charge != null);
        if (charge == null) return;

        db.tick(charge);
        String details = db.billDetails(), share = String.format("%,.2f", charge.share());
        check("Select the charge", "Tick " + charge.bill(), "Payable share is " + share + " and Bill details shows the doctor", details,
                details.contains("Payable share " + share) && details.contains("Doctor "));

        String remark = "Auto doctor bill " + (System.currentTimeMillis() % 1_000_000);
        db.remark(remark);
        String counter = db.cashCounter("CREDIT COMPANY 3");
        check("Remark and cash counter", "Type a remark, choose the cash counter", "Both are filled",
                "remark: " + remark + " | cash counter: " + counter, !counter.equals("Select"));

        int tabs = page.context().pages().size();
        String message = db.save();
        check("Save - success message", "Click Save", "A success toast message is shown", message.isEmpty() ? "No message" : message,
                message.toLowerCase().matches("(?s).*(success|saved).*") && !message.toLowerCase().matches("(?s).*(error|failed).*"));
        page.waitForTimeout(3000);
        for (Page p : page.context().pages().subList(tabs, page.context().pages().size())) p.close();
        page.bringToFront();
        closeDialog();

        db.fromDate(FROM);
        db.search();
        int after = db.count();
        check("Verify the charge left the list", "Search again", "The billed charge is no longer listed (" + (before - 1) + " rows)",
                after + " rows", after == before - 1);
        addSummary("Bill", charge.bill());
        addSummary("Remark", remark);
    }
}
