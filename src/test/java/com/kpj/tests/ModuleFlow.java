package com.kpj.tests;

import com.kpj.pages.ModuleScreen;
import com.kpj.tests.ApplicationConfiguration_page.MasterSaveFlow;

/** Shared steps of the screens outside Application Configuration. */
public abstract class ModuleFlow extends MasterSaveFlow {

    protected ModuleFlow(String reportName) { super(reportName); }

    protected boolean open(ModuleScreen screen) {
        boolean on = screen.navigateViaMenu();
        step(page, "Open " + screen.name + " screen", "Click " + screen.menuPath(), "The " + screen.name + " screen is shown",
                on ? "Opened " + screen.currentScreen()
                   : screen.accessDenied() ? "The login " + USER + " does not have access to this screen. Please ask the administrator to grant the right in User Details."
                   : "The screen did not open. " + String.join("; ", screen.problems), on ? "PASS" : "FAIL");
        if (!on) addSummary("Result", "FAILED — screen not reached");
        return on;
    }

    /** One step that passes when {@code ok}; the problem found by the screen is added to {@code bad}. */
    protected boolean check(ModuleScreen screen, String name, String action, String expected, boolean ok, String good, String bad) {
        String actual = ok ? good : bad + (screen.problems.isEmpty() ? "" : " Problem: " + String.join("; ", screen.problems)), status = ok ? "PASS" : "FAIL";
        byte[] png = screen.picture();
        if (png != null) step(png, name, action, expected, actual, status);
        else step(page, name, action, expected, actual, status);
        if (!ok) addSummary("Result", "FAILED — " + name);
        return ok;
    }

    /** The message shown after a save. */
    protected boolean saved(ModuleScreen screen, String name, String action) {
        boolean ok = screen.saveSucceeded();
        step(screen.toastPng != null ? screen.toastPng : page.screenshot(), name, action, "A success message appears",
                screen.lastToast.isEmpty() ? "No message appeared. " + String.join("; ", screen.problems)
                        : (ok ? "Message shown: \"" : "The save was not accepted. Message shown: \"") + screen.lastToast + "\"", ok ? "PASS" : "FAIL");
        if (!ok) addSummary("Result", "FAILED — the save was not confirmed");
        return ok;
    }
}
