package com.kpj.pages.AncillaryServices_page.DoctorRoster_page;

import com.kpj.pages.AncillaryServices_page.MaintenanceScreen;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.regex.Pattern;

/**
 * What the two Doctor Roster screens of the redesigned (L2) application share: menu path, dd/MM/yyyy date boxes, Add, Save,
 * Back, the roster calendar and Print. Fields are found by their visible label.
 */
public abstract class DoctorRosterScreen extends MaintenanceScreen {

    protected DoctorRosterScreen(Page page) { super(page); }

    protected static final Random RANDOM = new Random();

    public String lastControls = "";
    public String lastFromDate = "", lastToDate = "", lastDepartment = "";
    public String lastPopup = "", lastPrintPopup = "";
    /** Screenshots taken while the confirmation popup / the message / the print window were on screen. */
    public byte[] popupPng, toastPng, printPng;

    @Override
    protected String menuGroup() { return "Doctor Roster"; }

    // ---------------------------------------------------------------- navigation

    /** Ancillary Services -&gt; Doctor Roster -&gt; this screen. */
    public boolean navigateViaMenu() {
        String why = open();
        if (!why.isEmpty()) System.out.println(getClass().getSimpleName() + ".nav: " + why);
        return why.isEmpty();
    }

    public boolean clickNewRoster() { return openForm("^New Roster$", "/new"); }

    public boolean clickRosterCalendar() { return openForm("^Roster Calendar$", "/calendar"); }

    /** Field labels and drop-downs on screen, for the log. */
    public String describeControls() {
        lastControls = "labels=" + labels();
        System.out.println(getClass().getSimpleName() + " controls: " + lastControls);
        return lastControls;
    }

    // ---------------------------------------------------------------- dates, drop-downs

    /** Types both dates (given as yyyy-MM-dd) into the dd/MM/yyyy boxes; From first, because it moves To Date. */
    protected String setDates(String from, String to) {
        DateTimeFormatter f = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        String wantFrom = LocalDate.parse(from).format(f), wantTo = LocalDate.parse(to).format(f);
        enter("From Date", wantFrom);
        enter("To Date", wantTo);
        lastFromDate = held("From Date", wantFrom);
        lastToDate = held("To Date", wantTo);
        return "FromDate=" + lastFromDate + " | ToDate=" + lastToDate;
    }

    private String held(String label, String wanted) {
        String v = input(label).inputValue();
        return wanted.equals(v) ? v : "(no-date: box shows '" + v + "' instead of " + wanted + ")";
    }

    /** The real option indexes of a drop-down in random order. */
    protected List<String> shuffledOptions(String label) {
        List<String> o = new ArrayList<>(realOptions(label));
        Collections.shuffle(o, RANDOM);
        return o;
    }

    /** A random real option, or "(no-option)". */
    protected String chooseRandom(String label) {
        List<String> o = shuffledOptions(label);
        if (o.isEmpty()) return "(no-option)";
        String chosen = choose(label, o.get(0));
        return chosen.isEmpty() ? "(no-option)" : chosen;
    }

    protected static boolean isReal(String v) { return v != null && !v.isEmpty() && !v.startsWith("(no-"); }

    // ---------------------------------------------------------------- add, save, back

    /** Every roster row added to the grid carries a "Remove &lt;name&gt;" button. */
    private int stagedRows() {
        return main().getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName(Pattern.compile("^Remove .+"))).count();
    }

    public String clickAdd() {
        int before = stagedRows();
        clearMessages();
        if (!press("Add")) return "(Add could not be clicked - is a mandatory field still empty?)";
        String msg = feedback(1000);
        int total = stagedRows();
        String out = "rowsAdded=" + (total - before) + " total=" + total + (msg.isEmpty() ? "" : " | msg=" + msg);
        System.out.println(getClass().getSimpleName() + ": Add -> " + out);
        return out;
    }

    /** WRITE: clicks Save and confirms. @return the messages shown ("" if none) */
    public String saveAndGetToast() {
        lastPopup = "";
        popupPng = null;
        toastPng = null;
        clearMessages();
        try { button(main(), "Save").last().click(click()); }
        catch (Exception e) { System.out.println(getClass().getSimpleName() + ".save: " + firstLine(e)); return ""; }
        Locator ask = page.locator("[role=alertdialog], [role=dialog]").filter(new Locator.FilterOptions().setHasText(Pattern.compile("\\?"))).last();
        try {
            ask.waitFor(new Locator.WaitForOptions().setTimeout(3000));
            lastPopup = oneLine(ask.innerText());
            popupPng = snap();
            ask.getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName(Pattern.compile("^\\s*(yes|ok|confirm|save)\\s*$", Pattern.CASE_INSENSITIVE)))
                    .first().click(click());
        } catch (Exception none) { /* no confirmation popup */ }
        String message = feedback(15000);
        toastPng = snap();
        return message;
    }

    public boolean clickBack() {
        String from = route();
        if (!press("Back")) return false;
        return !route().equals(from);
    }

    protected byte[] snap() {
        try { return page.screenshot(new Page.ScreenshotOptions().setTimeout(8000)); }
        catch (Exception e) { return null; }
    }

    // ---------------------------------------------------------------- roster calendar, print

    public String selectCalendarDepartment() {
        List<String> o = realOptions("Department");
        String chosen = o.isEmpty() ? "" : choose("Department", o.contains("All") ? "All" : o.get(0));
        page.waitForTimeout(1500);
        return chosen;
    }

    public String describeCalendarControls() { return describeControls(); }

    /** Clicks Print. The browser's own print dialog cannot be seen by Playwright, so window.print() is recorded instead of opening it. */
    public String clickPrint() {
        page.evaluate("() => { window.__rosterPrinted=false; window.print=()=>{ window.__rosterPrinted=true; }; }");
        if (!press("Print")) return "";
        page.waitForTimeout(2000);
        return "Print button";
    }

    private Page printWindow() {
        for (Page p : page.context().pages()) if (p != page && !p.isClosed()) return p;
        return null;
    }

    public String capturePrintPopup() {
        lastPrintPopup = "";
        printPng = null;
        for (int i = 0; i < 12 && lastPrintPopup.isEmpty(); i++) {
            Page w = printWindow();
            if (w != null) {
                page.waitForTimeout(1500);
                try { printPng = w.screenshot(new Page.ScreenshotOptions().setTimeout(8000)); } catch (Exception ignore) { }
                lastPrintPopup = "print window (" + w.url() + ")";
            } else if (Boolean.TRUE.equals(page.evaluate("() => window.__rosterPrinted === true"))) {
                lastPrintPopup = "browser print requested (the page called window.print; no on-screen popup)";
            } else {
                Locator dialog = page.locator("[role=dialog]:visible");
                if (dialog.count() > 0 && !dialog.first().innerText().isBlank()) lastPrintPopup = "dialog: " + oneLine(dialog.first().innerText());
                else page.waitForTimeout(500);
            }
        }
        return lastPrintPopup;
    }

    /** Closes the print window or dialog. @return "" when there was nothing to close */
    public String cancelPrintPopup() {
        Page w = printWindow();
        if (w != null) { w.close(); return "closed the print window"; }
        if (page.locator("[role=dialog]:visible").count() > 0) {
            page.keyboard().press("Escape");
            page.waitForTimeout(600);
            return "closed the dialog with Escape";
        }
        return "";
    }

    public boolean printPopupClosed() { return printWindow() == null && page.locator("[role=dialog]:visible").count() == 0; }
}
