package com.kpj.tests.Ip;

import com.kpj.pages.newui.DoctorSharePage;

/**
 * Billing &gt; Doctor Share &gt; Doctor Share on the new UI: search, tick one charge, set the doctor share % (2, 10, 50),
 * change the doctor, Save. It re-splits one real charge on the test server: the bill given with -Dds.bill if listed, else a
 * charge of a test-looking patient. -Dds.from sets the From date.
 */
public class DoctorShareUiTest extends IpUiBase {

    private static final String FROM = System.getProperty("ds.from", "01/04/2026");
    private static final String BILL = System.getProperty("ds.bill", "");
    private static final String WHO = "(?i).*(\\bTs |test|auto ).*";
    private static final String DEPARTMENT = "ACCIDENT & EMERGENCY", DOCTOR = "Datuk Wira Doctor 67";

    public DoctorShareUiTest() { super("Billing_DoctorShare", "Doctor Share", "/billing/doctor-share", "Doctor Share"); }

    @Override
    protected String area() { return "Billing"; }

    @Override
    protected void screen() {
        DoctorSharePage ds = new DoctorSharePage(page);
        check("Screen sections", "Read the screen", "Filters, the charge list and the Calculation section are shown", headers(),
                has("Search") && has("Process") && has("Save"));

        String from = ds.fromDate(FROM);
        ds.billType("ALL");
        ds.search();
        DoctorSharePage.Charge charge = ds.find(BILL, WHO);
        check("Search charges", "From date " + from + ", Search", "Charges are listed",
                ds.counts() + (charge == null ? " | no usable charge" : " | picked " + charge.bill() + ": " + charge.text()), charge != null);
        if (charge == null) return;

        ds.tick(charge);
        check("Select the charge", "Tick " + charge.bill(), "One row is ticked", ds.counts(), ds.counts().endsWith("1 ticked"));

        for (String percent : new String[] {"2", "10", "50"}) {
            String before = ds.row(charge.rowIndex());
            ds.doctorSharePercent(percent);
            String after = ds.row(charge.rowIndex());
            check("Doctor share " + percent + "%: Process", "Type " + percent + " in Doctor share %, click Process", "The row's shares are recalculated",
                    after, !after.equals(before) || percent.equals("2"));
        }

        String department = ds.choose("ds-cdep", DEPARTMENT);
        String doctor = ds.choose("ds-cdoc", DOCTOR);
        ds.updateDoctor();
        String updated = ds.row(charge.rowIndex());
        check("Change the doctor", "Department " + department + ", Doctor " + doctor + ", Update", "The row shows the new doctor",
                updated, updated.contains(doctor));

        String message = ds.save();
        check("Save - success message", "Click Save", "A success toast message is shown", message.isEmpty() ? "No message" : message,
                message.toLowerCase().matches("(?s).*(success|saved).*") && !message.toLowerCase().matches("(?s).*(error|failed).*"));
        page.waitForTimeout(3000);
        closeDialog();

        ds.fromDate(FROM);        // Save clears the filters: set them again
        ds.billType("Processed"); // a saved charge is listed here, not under ALL
        ds.search();
        // the same bill can have other services listed: match the service and the new shares too
        // the saved list shows the doctor without the honorific ("Doctor 67" for "Datuk Wira Doctor 67")
        String wanted = updated.substring(0, updated.indexOf(doctor)), shares = updated.substring(updated.indexOf(doctor) + doctor.length()).trim();
        java.util.List<String> rows = ds.billRows(charge.bill());
        String saved = rows.stream().filter(r -> r.startsWith(wanted) && r.endsWith(shares) && r.length() > wanted.length() + shares.length()
                && doctor.endsWith(r.substring(wanted.length(), r.length() - shares.length()).trim())).findFirst().orElse("");
        check("Verify the saved row", "Bill type Processed, Search, read " + charge.bill(), "The service is listed with doctor " + doctor + " and shares " + shares,
                saved.isEmpty() ? "Not listed. Rows of this bill: " + rows : saved, !saved.isEmpty());
        addSummary("Bill", charge.bill());
        addSummary("Doctor", doctor);
    }
}
