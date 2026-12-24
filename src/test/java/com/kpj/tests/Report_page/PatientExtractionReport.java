package com.kpj.tests.Report_page;

import com.kpj.pages.ModuleScreen;
import com.kpj.tests.ModuleFlow;

/** Report &gt; Patient Extraction Report. The redesigned application does not have this screen yet, so the test stops at opening it. */
public class PatientExtractionReport extends ModuleFlow {

    public PatientExtractionReport() { super("Report_PatientExtractionReport"); }

    public static void main(String[] args) { PatientExtractionReport t = new PatientExtractionReport(); try { t.run(); } finally { t.stop(); } }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Report - Patient Extraction Report", "Report > Patient Extraction Report", "Open the screen from the menu.");
        signIn();
        if (!open(new Screen(page))) return;
        step(page, "Check the report", "Search the extractions", "The extractions are listed", "The screen now opens from the menu. The search steps have to be added to this test.", "MANUAL");
        addSummary("Result", "The screen opens; the search steps are still to be added");
    }

    private static final class Screen extends ModuleScreen {
        Screen(com.microsoft.playwright.Page page) { super(page, "Report", "", "Patient Extraction Report", "/reports/patient-extraction"); }

        @Override
        public boolean navigateViaMenu() {
            problems.clear();
            try {
                if (com.kpj.pages.SidebarMenu.openByName(page, module, group, name)) { page.waitForTimeout(4000); if (heading().toLowerCase().contains("patient extraction")) return true; }
            } catch (Exception e) { System.out.println("PatientExtractionReport: " + e.getMessage()); }
            problems.add("The Patient Extraction Report is not in the menu of the redesigned application. The application itself says this report is not available yet; please report it to the development team");
            return false;
        }
    }
}
