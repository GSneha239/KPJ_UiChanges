package com.kpj.tests.ApplicationConfiguration_page.Billing_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.LoginPage;

import java.util.List;

// The page object is also named SubTaxMaster — referenced by its fully-qualified name.

/**
 * Application Configuration &gt; Billing &gt; <b>SubTax Master</b>.
 *
 * <ol>
 *   <li>Click Application Configuration -> Billing -> SubTax Master; click Add.</li>
 *   <li>Enter Code, Description, Base tax, Percentage; click Save.</li>
 *   <li>Verify the success toast message.</li>
 *   <li>Verify entered data is stored, using the list's own Filter sub taxes box.</li>
 * </ol>
 */
public class SubTaxMaster extends DevHisBase {

    public SubTaxMaster() { super("ApplicationConfig_Billing_SubTaxMaster"); }

    public static void main(String[] args) {
        SubTaxMaster t = new SubTaxMaster();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Billing - SubTax Master", "Application Configuration > Billing > SubTax Master",
                "Add a Sub Tax: Add, fill Code/Description/Base tax/Percentage, Save, verify toast and storage.");

        new LoginPage(page).login(BASE, USER, PASS);
        step("Login", USER + " login", "Authenticated; Patient Dashboard", "Logged in", "PASS");

        com.kpj.pages.ApplicationConfiguration_page.Billing_page.SubTaxMaster st =
                new com.kpj.pages.ApplicationConfiguration_page.Billing_page.SubTaxMaster(page);

        boolean onScreen = st.navigateViaMenu();
        step(page, "Open SubTax Master screen", "Click Application Configuration -> Billing -> SubTax Master", "The Sub Tax Master screen is shown",
                onScreen ? "Opened " + st.currentScreen() : "Did NOT reach the screen (" + st.currentScreen() + ")", onScreen ? "PASS" : "FAIL");
        if (!onScreen) { addSummary("Result", "FAILED — screen not reached"); return; }

        boolean added = st.clickAdd();
        step(page, "Click Add", "Click Add", "The New Sub Tax form opens",
                added ? "Add form opened (" + st.currentScreen() + ")" : "Problem — " + st.problems, added ? "PASS" : "FAIL");
        if (!added) { addSummary("Result", "FAILED — Add: " + st.problems); return; }

        String fill = st.fillDetails(0);
        boolean fillOk = st.ok() && !fill.isEmpty();
        step(page, "Enter Code, Description, Base tax, Percentage", "Fill all required fields and pick the Base tax", "All required fields are filled",
                fillOk ? fill : "Problem — " + st.problems, fillOk ? "PASS" : "FAIL");
        if (!fillOk) { addSummary("Result", "FAILED — " + st.problems); return; }

        String toast = st.submitAndGetToast();
        String tl = toast == null ? "" : toast.toLowerCase();
        boolean ok = tl.contains("saved") || tl.contains("success") || tl.contains("added") || tl.contains("updated");
        step(page, "Click Save & success toast", "Click Save; wait for the success toast", "A success toast appears",
                ok ? toast : "Problem — toast was: \"" + toast + "\"", ok ? "PASS" : "FAIL");
        if (!ok) { addSummary("Result", "FAILED — Save: " + toast); return; }

        List<String> found = st.searchByCode(st.lastCode);
        boolean stored = found.stream().anyMatch(r -> r.toLowerCase().contains(st.lastCode.toLowerCase())
                && r.toLowerCase().contains(st.lastDescription.toLowerCase()));
        step(page, "Verify entered data is stored", "Search the entered Code in the list's own Filter sub taxes box",
                "The saved sub tax (" + st.lastCode + " / " + st.lastDescription + ") is found",
                stored ? "Found: " + found : "NOT found in the filtered list: " + found, stored ? "PASS" : "FAIL");

        addSummary("Code / Description", st.lastCode + " / " + st.lastDescription);
        addSummary("Result", stored ? "Saved and confirmed stored" : "Saved but NOT found in the list afterwards");
    }
}
