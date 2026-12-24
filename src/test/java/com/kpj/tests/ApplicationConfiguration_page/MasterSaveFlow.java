package com.kpj.tests.ApplicationConfiguration_page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.ApplicationConfiguration_page.MasterScreen;
import com.kpj.pages.LoginPage;

import java.util.function.Supplier;

/** Shared steps of the simple master screens: open, (Add), fill, Submit, success toast, search the saved record. */
public abstract class MasterSaveFlow extends DevHisBase {

    protected MasterSaveFlow(String reportName) { super(reportName); }

    protected void signIn() {
        new LoginPage(page).login(BASE, USER, PASS);
        step("Login", USER + " login", "Authenticated; Patient Dashboard", "Logged in", "PASS");
    }

    protected boolean open(MasterScreen screen, String module, String name) {
        screen.module(module);
        boolean on = screen.navigateViaMenu();
        step(page, "Open " + name + " screen", "Click Application Configuration -> " + module + " -> " + name, "The " + name + " screen is shown",
                on ? "Opened " + screen.currentScreen()
                   : screen.accessDenied() ? "The login " + USER + " does not have access to this screen. Please ask the administrator to grant the right in User Details."
                   : "The screen did not open. " + String.join("; ", screen.problems), on ? "PASS" : "FAIL");
        if (!on) addSummary("Result", screen.accessDenied() ? "FAILED — the login " + USER + " does not have access to this screen" : "FAILED — screen not reached");
        return on;
    }

    protected boolean add(MasterScreen screen) { return add(screen, "Click Add"); }

    protected boolean add(MasterScreen screen, String action) {
        boolean added = screen.clickAdd();
        step(page, action, action, "The Add form opens", added ? "The Add form opened" : "Problem — " + screen.problems, added ? "PASS" : "FAIL");
        if (!added) addSummary("Result", "FAILED — the Add form did not open");
        return added;
    }

    /** Fills and submits, using new details up to three times when the record already exists. */
    protected boolean fillAndSubmit(MasterScreen screen, String fields, Supplier<String> fill) { return fillAndSubmit(screen, fields, fill, "Submit"); }

    protected boolean fillAndSubmit(MasterScreen screen, String fields, Supplier<String> fill, String button) {
        String rejected = "";
        for (int attempt = 1; attempt <= 3; attempt++) {
            String entered = fill.get();
            boolean filled = screen.ok();
            if (attempt == 1 || !filled)
                step(page, "Enter " + fields, "Enter " + fields, "All required details are entered",
                        filled ? entered : "Problem — " + screen.problems, filled ? "PASS" : "FAIL");
            if (!filled) { addSummary("Result", "FAILED — " + screen.problems); return false; }
            screen.submit(button);
            if (!screen.rejectedAsDuplicate() || attempt == 3) break;
            rejected += " (first tried " + entered + ": \"" + screen.lastToast + "\")";
        }
        return toastStep(screen, button, rejected);
    }

    protected boolean toastStep(MasterScreen screen, String button, String note) {
        boolean ok = screen.saveSucceeded();
        step(screen.toastPng != null ? screen.toastPng : page.screenshot(), "Verify success toast message", "Click " + button + "; read the message shown",
                "A success message appears",
                (screen.lastToast.isEmpty() ? "No message appeared after clicking " + button
                        : screen.lastToast.startsWith("Http failure") ? "The server rejected the save (error " + screen.lastToast.replaceAll("(?s).*: (\\d{3}) .*", "$1") + "), so nothing was stored. Please report this to the development team"
                        : (ok ? "Message shown: \"" : "The save was not accepted. Message shown: \"") + screen.lastToast + "\"") + note,
                ok ? "PASS" : "FAIL");
        if (!ok) addSummary("Result", "FAILED — the save was not confirmed");
        return ok;
    }

    protected void verifyStored(MasterScreen screen) { verifyStored(screen, "Search the entered Code " + screen.lastCode + " in the table's search box"); }

    protected void verifyStored(MasterScreen screen, String action) {
        String row = screen.findSavedRow();
        step(page, "Verify entered data is stored in the table", action,
                "The saved record is listed", row.isEmpty() ? "The record was not found in the table, although the save showed a success message" : "Found in the table: " + row,
                row.isEmpty() ? "FAIL" : "PASS");
        addSummary("Code / Remark", screen.lastCode + " / " + screen.lastRemark);
        addSummary("Result", row.isEmpty() ? "FAILED — saved but not found in the table" : "Saved and found in the table");
    }
}
