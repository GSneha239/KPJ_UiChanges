package com.kpj.tests.AncillaryServices_page.CSSD_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.AncillaryServices_page.CSSD_page.CssdScreen;
import com.kpj.pages.LoginPage;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Ancillary Services &gt; CSSD &gt; <b>Sterilization Machine Quality Control</b>: New; Quality Template tab: select a template, Add, fill in details;
 * Machine QC tab: Time, Machine, Test Type, Status; Save; verify the message. Everything before Save only fills the form. <b>Save creates a real
 * record</b> and runs only when the write steps are approved (-Dcssd.allowWrites=true or CSSD_ALLOW_WRITES=true); otherwise it is NOT RUN.
 */
public class SterilizationMachineQualityControl extends DevHisBase {

    private final List<String> attempted = new ArrayList<>();

    public SterilizationMachineQualityControl() { super("AncillaryServices_CSSD_SterilizationMachineQualityControl"); }

    public static void main(String[] args) {
        SterilizationMachineQualityControl t = new SterilizationMachineQualityControl();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        boolean write = CssdScreen.writesApproved();
        meta("Ancillary Services - CSSD - Sterilization Machine Quality Control", "Ancillary Services > CSSD > Sterilization Machine Quality Control",
                write ? "&#9888; Creates a REAL record." : "Read-only run: the form is filled but Save is NOT RUN.");
        addSummary("Environment", BASE);

        final String template = System.getProperty("sm.template", "Sterilization Quality Assurance");
        final String machine = System.getProperty("sm.machine", "Autoclave01");
        final String type = System.getProperty("sm.type", "Biological");
        final String status = System.getProperty("sm.status", "Success");

        new LoginPage(page).login(BASE, USER, PASS);
        if (!write) CssdScreen.installReadOnlyGuard(ctx, attempted::add);
        step("Login", USER + " login", "Authenticated; Patient Dashboard", "Logged in", "PASS");

        com.kpj.pages.AncillaryServices_page.CSSD_page.SterilizationMachineQualityControl sm =
                new com.kpj.pages.AncillaryServices_page.CSSD_page.SterilizationMachineQualityControl(page);

        String why = sm.open();
        if (!check("Open Sterilization Machine Quality Control", "Click Ancillary Services -> CSSD -> Sterilization Machine Quality Control",
                "The Sterilization Machine Quality Control list is shown", why.isEmpty(), why.isEmpty() ? "Opened " + sm.route() : why)) return;

        boolean opened = sm.openForm();
        if (!check("Click New", "Click New", "The form is shown with its two tabs", opened, opened ? "Form opened; tabs " + sm.tabNames() : "Form did not open")) return;

        boolean tab1 = sm.clickTab("Quality Template");
        if (!check("Click Quality Template", "Click the Quality Template tab", "The Quality Template tab is shown", tab1, tab1 ? "Active tab" : "Tab not active")) return;

        String tpl = sm.selectTemplate(template);
        if (!check("Select quality template", "Select the Quality Template \"" + template + "\"", "The template is selected", !tpl.isEmpty(),
                tpl.isEmpty() ? "\"" + template + "\" is not offered" : "Selected \"" + tpl + "\"")) return;

        String loaded = sm.addTemplate();
        if (!check("Click Add", "Click Add", "The template text is loaded into Remark", !loaded.isEmpty(),
                loaded.isEmpty() ? "Nothing was loaded" : loaded.length() + " characters: \"" + loaded.substring(0, Math.min(160, loaded.length())) + "\"")) return;

        String details = "QA auto details " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("ddMMyy HHmmss"))
                + ": administrative controls reviewed, chemical and biological indicators checked, mechanical indicators within limits.";
        boolean held = sm.appendDetails(details);
        if (!check("Fill in the details in Remark", "In Remark, fill in the details", "The details are held by Remark", held,
                held ? "The text box holds the template text and the typed details" : "The typed details are not in the text box")) return;

        boolean tab2 = sm.clickTab("Machine QC");
        if (!check("Click Sterilization Machine Quality Control", "Click the Machine QC tab", "The Sterilization Machine Quality Control tab is shown", tab2,
                tab2 ? "Active tab" : "Tab not active")) return;

        String hhmm = LocalTime.now().minusMinutes(5).format(DateTimeFormatter.ofPattern("HH:mm"));
        String time = sm.enterTime(hhmm);
        if (!check("Enter time", "Enter the Time (" + hhmm + ")", "The time is accepted", hhmm.equals(time), "Time box holds \"" + time + "\"")) return;

        String mach = sm.selectMachine(machine);
        if (!check("Select machine", "Select the Machine \"" + machine + "\"", "The machine is selected", !mach.isEmpty(),
                mach.isEmpty() ? "\"" + machine + "\" is not offered" : "Selected \"" + mach + "\"")) return;

        String tt = sm.selectTestType(type);
        if (!check("Select test type", "Select the Test Type \"" + type + "\"", "The test type is selected", !tt.isEmpty(),
                tt.isEmpty() ? "\"" + type + "\" is not offered" : "Selected \"" + tt + "\"")) return;

        boolean st = sm.tickStatus(status);
        if (!check("Tick the status radio", "Tick the Status radio \"" + status + "\"", "The status is selected", st, st ? "\"" + status + "\" ticked" : "Could not tick \"" + status + "\"")) return;

        addSummary("Write steps (Save)", write ? "RUN (approved)" : "NOT RUN");
        if (!write) {
            step("Click Save", "Click Save", "The record is saved", "NOT RUN - Save creates a real record", "NOT RUN");
            step("Verify success toast message", "Read the toast shown after Save", "A success toast appears", "NOT RUN - Save was not clicked", "NOT RUN");
        } else {
            String message = sm.save();
            step(page, "Click Save", "Click Save", "The record is saved", "Save clicked", "PASS");
            boolean ok = message.toLowerCase().contains("success") || message.toLowerCase().contains("saved");
            check("Verify success toast message", "Read the toast shown after Save", "A success toast appears", ok, message.isEmpty() ? "no message" : message);
            if (ok && sm.open().isEmpty()) addSummary("Records listed for today after saving", sm.records().toString());
        }
        addSummary("Template / Time / Machine / Test Type / Status", tpl + " / " + hhmm + " / " + mach + " / " + tt + " / " + status);
        if (!attempted.isEmpty()) addSummary("Write calls aborted by the read-only guard", String.join(", ", attempted));
    }

    private boolean check(String name, String desc, String expected, boolean ok, String actual) {
        step(page, name, desc, expected, actual, ok ? "PASS" : "FAIL");
        return ok;
    }
}
