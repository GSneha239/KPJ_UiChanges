package com.kpj.tests.ApplicationConfiguration_page.Nursing_page;

import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/**
 * Application Configuration &gt; Nursing &gt; <b>Diagnosis</b>: search an existing diagnosis in the table, then check the Add form.
 * The new site lets only the SDM site add diagnoses, so nothing is saved.
 */
public class Diagnosis extends MasterSaveFlow {

    public Diagnosis() { super("ApplicationConfig_Nursing_Diagnosis Master"); }

    public static void main(String[] args) {
        Diagnosis t = new Diagnosis();
        try { t.run(); } finally { t.stop(); }
    }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("Application Configuration - Nursing - Diagnosis Master", "Application Configuration > Nursing > Diagnosis Master",
                "Search an existing diagnosis in the table, then check whether a new one can be entered.");
        signIn();
        com.kpj.pages.ApplicationConfiguration_page.Nursing_page.Diagnosis screen =
                new com.kpj.pages.ApplicationConfiguration_page.Nursing_page.Diagnosis(page);
        if (!open(screen, "Nursing", "Diagnosis")) return;
        String row = screen.findSavedRow();
        step(page, "Search a diagnosis in the table", "Search the Code " + screen.lastCode + " in the table's search box", screen.lastRemark + " is listed",
                row.isEmpty() ? screen.lastRemark + " was not found in the table" : "Found in the table: " + row, row.isEmpty() ? "FAIL" : "PASS");
        if (!add(screen)) return;
        String reason = screen.lockedReason();
        step(page, "Enter a new diagnosis", "Check whether Code and Description can be entered", "The form is open, or the screen explains why it is locked",
                reason.isEmpty() ? "The form is open for entry now; the save steps still need to be written" : "Nothing can be entered from a hospital login. The screen says: \"" + reason + "\"", "MANUAL");
        addSummary("Result", row.isEmpty() ? "FAILED — the diagnosis is not listed" : reason.isEmpty() ? "Listed; the form is open but the save steps still need to be written" : "Listed; a new diagnosis can be added only at the SDM site");
    }
}
