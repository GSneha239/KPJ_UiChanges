package com.kpj.tests;

import com.kpj.pages.PatientActionScreen;
import com.microsoft.playwright.Page;

import java.util.List;
import java.util.function.Predicate;
import java.util.function.Supplier;

/** Shared steps of the buttons below a patient list: open the window, enter the details, save, read the message and check the record is stored. */
public abstract class PatientActionFlow extends VisitListFlow {

    protected PatientActionScreen list;
    protected int failed;

    protected PatientActionFlow(String reportName) { super(reportName); }

    /** -Dactions=... runs only the named buttons, separated by commas. */
    private static final String ONLY = System.getProperty("actions", "").toLowerCase();

    /** Runs the flow of one button; a problem in it does not stop the other buttons. */
    private boolean watched;

    protected void action(String button, Runnable flow) {
        if (!ONLY.isEmpty() && !List.of(ONLY.split(",")).contains(button.toLowerCase())) return;
        if (!watched) {
            watched = true;
            page.onFrameNavigated(f -> System.out.println("NAV " + java.time.LocalTime.now() + (f.parentFrame() == null ? " page " : " frame ") + f.url()));
        }
        System.out.println("ACTION " + java.time.LocalTime.now() + " " + button);
        try { flow.run(); }
        catch (Exception e) {
            System.out.println("ACTION-ERR " + button + ": " + e.getMessage());
            for (StackTraceElement at : e.getStackTrace()) if (at.getClassName().startsWith("com.kpj")) System.out.println("   at " + at);
            result(button + " - complete the flow", "Complete the " + button + " flow", "All steps can be done", false, "", "The flow stopped because the screen did not respond as expected.");
        }
        try { list.closeWindow(); } catch (Exception e) { System.out.println("closeWindow after " + button + ": " + e.getMessage()); }
    }

    protected boolean result(String name, String action, String expected, boolean ok, String good, String bad) {
        String why = list.problems.isEmpty() ? "" : " Problem: " + String.join("; ", list.problems) + ".";
        String said = list.lastToast.isEmpty() || bad.contains(list.lastToast) ? "" : " Message shown: \"" + list.lastToast + "\".";
        step(page, name, action, expected, ok ? good : (bad + why + said).trim(), ok ? "PASS" : "FAIL");
        if (!ok) failed++;
        return ok;
    }

    protected void manual(String name, String action, String expected, String actual) {
        step(list.toastPng != null ? list.toastPng : page.screenshot(), name, action, expected, actual, "MANUAL");
    }

    protected boolean opened(String button) {
        boolean open = list.openWindow(button);
        return result(button + " - open the window", "Select the patient and click " + button, "The " + button + " window opens", open, "The window opened: " + list.windowTitle(), "The window did not open.");
    }

    /** Enters the details, saves and verifies the success message; the window must be open. */
    protected boolean fillAndSave(String button, Supplier<String> fill, String save) {
        list.problems.clear();
        String entered = fill.get();
        if (!result(button + " - enter the details", "Enter the details", "All details are entered", list.ok(), entered, "Not all details could be entered.")) return false;
        list.saveWindow(save);
        boolean ok = saved(list, button + " - verify success toast message", "Click " + save + "; read the message shown");
        if (!ok) failed++;
        return ok;
    }

    /** Opens the window again and looks for what was saved. */
    protected void stored(String button, String what, Supplier<String> read, Predicate<String> right) {
        list.closeWindow();
        String shown = "";
        boolean open = list.openWindow(button);
        if (open) shown = read.get();
        result(button + " - verify entered data is stored", "Open " + button + " again and look for " + what, "The saved details are shown", open && right.test(shown),
                "Stored: " + shown, !open ? "The window did not open again." : shown.isEmpty() ? "The saved details are not shown, although the save showed a success message." : "The window shows \"" + shown + "\" instead of the saved details.");
    }

    protected void saveFlow(String button, Supplier<String> fill, String save, String what, Supplier<String> read, Predicate<String> right) {
        action(button, () -> { if (opened(button) && fillAndSave(button, fill, save)) stored(button, what, read, right); });
    }

    /** Requests the MRD file of the patient (a missing file is created first) and returns it. */
    protected void fileFlow(String request, String giveBack) {
        action(request, () -> {
            boolean open = list.openWindow(request);
            if (!open && list.lastToast.toLowerCase().contains("already requested")) {
                manual(request, "Select the patient and click " + request, "The file can be requested", "The file was already requested in an earlier run. A new request is possible only after the MRD department has processed that one, and this login has no permission to do it. Message shown: \"" + list.lastToast + "\"");
                return;
            }
            if (!result(request + " - open the window", "Select the patient and click " + request, "The " + request + " window opens", open, "The window opened: " + list.windowTitle(), "The window did not open.")) return;
            if (list.windowText().contains("File is not generated")) {
                list.pressInWindow("Yes");
                page.waitForTimeout(2000);
                if (!fillAndSave(request + " (new file)", list::fillNewFile, "Save")) return;
                list.settle(); // give the screen time after a file is created
                list.closeWindow();
                if (!opened(request)) return;
            }
            if (!fillAndSave(request, list::fillFileRequest, "OK")) return;
            list.closeWindow();
            open = list.openWindow(request);
            result(request + " - verify the request is stored", "Click " + request + " again", "The app answers that the file is already requested", !open && list.lastToast.toLowerCase().contains("already requested"), "Message shown: \"" + list.lastToast + "\"", "The request is not stored.");
        });
        action(giveBack, () -> { if (opened(giveBack)) fillAndSave(giveBack, list::fillFileReturn, "OK"); });
    }

    /** A button that only answers with a message when there is nothing to do for this patient. */
    protected void message(String button, String normal, String meaning) {
        action(button, () -> {
            boolean open = list.openWindow(button);
            String said = list.lastToast;
            if (!open && said.matches("(?is).*(do not have the right|not have the necessary permission).*")) manual(button, "Select the patient and click " + button, "The " + button + " action starts", "Not tested: this login has no permission for " + button + ". Message shown: \"" + said + "\"");
            else if (!open && said.matches("(?is).*(" + normal + ").*")) manual(button, "Select the patient and click " + button, "The " + button + " action starts", meaning + " Message shown: \"" + said + "\"");
            else result(button, "Select the patient and click " + button, "The " + button + " action starts", open || said.toLowerCase().contains("success"), open ? "The window opened: " + list.windowTitle() : "Message shown: \"" + said + "\"", "The action did not start.");
        });
    }

    protected void window(String button, String expected, Supplier<String> read, Predicate<String> right) {
        action(button, () -> {
            boolean open = list.openWindow(button);
            String shown = open ? read.get() : "";
            result(button, "Select the patient and click " + button, expected, open && right.test(shown), shown, open ? "The window opened, but it does not show the expected details: " + shown : "The window did not open.");
        });
    }

    /** A button that opens a report or a screen in a new tab. */
    protected void newTab(String button, String expected, Predicate<Page> right) {
        action(button, () -> {
            Page tab = list.openNewTab(button);
            if (tab == null) { result(button, "Select the patient and click " + button, expected, false, "", "Nothing was opened."); return; }
            try {
                String text;
                try { text = tab.locator("body").innerText(new com.microsoft.playwright.Locator.InnerTextOptions().setTimeout(5000)).replaceAll("\\s+", " ").trim(); } catch (Exception e) { text = ""; }
                boolean error = text.matches("(?is).*(server error in|exception details|runtime error|http error \\d|could not be found|refused to connect).*");
                boolean ok = !error && right.test(tab);
                step(tab, button, "Select the patient and click " + button + "; look at the new tab", expected,
                        ok ? "The new tab opened" + (text.isEmpty() ? "" : ": " + text.substring(0, Math.min(160, text.length())))
                           : tab.url().contains("://") && !tab.url().startsWith(BASE) && !tab.url().startsWith("about") ? "The button opened another site (" + tab.url().replaceAll("^(https?://[^/]+).*", "$1") + ") instead of a page of " + BASE
                           : "The new tab shows an error: " + text.substring(0, Math.min(200, text.length())), ok ? "PASS" : "FAIL");
                if (!ok) failed++;
            } finally { try { tab.close(); } catch (Exception e) { System.out.println("close tab: " + e.getMessage()); } }
        });
    }

    /** A button that opens another screen for the patient; the list is opened again afterwards. */
    protected void otherScreen(String button, String expected, String path, String mrn) {
        action(button, () -> {
            String url = list.openScreen(button);
            boolean ok = url.contains(path) && url.contains(mrn);
            result(button, "Select the patient and click " + button, expected, ok, "Opened " + list.heading() + " for MRN " + mrn, url.isEmpty() ? "No other screen opened." : "Another screen opened: " + list.heading() + ".");
            if (!url.isEmpty()) back(mrn);
        });
    }

    protected boolean back(String mrn) {
        list.navigateViaMenu();
        list.enterDates();
        return !list.showPatient(mrn).isEmpty();
    }

    protected void summary() { addSummary("Result", failed == 0 ? "All flows that can be tested work" : "FAILED — " + failed + " step(s) did not work"); }
}
