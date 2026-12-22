package com.kpj.pages.AncillaryServices_page.Ambulance_page;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import com.microsoft.playwright.options.SelectOption;

/**
 * Ancillary Services &gt; Ambulance &gt; <b>Ambulance Staff Roster</b> (menu name; the old name was AmbulanceStaff) - Page Object for the
 * redesigned UI ({@code /ancillary/ambulance-staff-roster}).
 *
 * <p>Seen live: heading "Ambulance Staff Roster" with a Save button; a filter card with Date {@code #asDate} and Search; a "Staff" tile; the card
 * "Roster for dd/mm/yyyy" (empty text "No records found"); and the card <b>Add Staff</b> with Staff Type {@code #asType} (Doctor / Nurse) and
 * Staff Name {@code #asStaff} and an Add button. How a roster row looks once staff are added could not be seen without adding real data, so the
 * row steps (tick, Edit, change name) look for a checkbox / Edit button / dropdown inside the roster card and report what they found;
 * they must be confirmed on the first run. &#9888; Add and Save change a real roster.</p>
 */
public class AmbulanceStaff extends AmbulanceBooking {

    public AmbulanceStaff(Page page) { super(page); }

    public static final String ROUTE = "/ancillary/ambulance-staff-roster";
    public boolean selected = false;
    public String lastStaffType = "", lastStaffName = "", lastStaffNameEdited = "";

    @Override protected String listRoute() { return ROUTE; }
    @Override protected String menuLabel() { return "Ambulance Staff Roster"; }

    public boolean onScreen() { return urlIs(ROUTE) && vis(page.locator("#asType")); }

    @Override
    public boolean navigateViaMenu() {
        boolean ok = super.navigateViaMenu();
        try { page.locator("#asType").waitFor(new Locator.WaitForOptions().setTimeout(10000)); } catch (Exception ignore) { }
        return ok && onScreen();
    }

    private Locator rosterCard() { return page.locator("main").locator("section, div").filter(new Locator.FilterOptions().setHasText(java.util.regex.Pattern.compile("^\\s*Roster for"))).last(); }

    private String pickFirstReal(String id, String skip) {
        try {
            Locator s = page.locator("#" + id);
            for (String t : s.locator("option").allInnerTexts()) {
                String x = t.trim();
                if (!x.isEmpty() && !x.startsWith("-") && !x.equals(skip)) { s.selectOption(new SelectOption().setLabel(x), new Locator.SelectOptionOptions().setTimeout(6000)); waitForAngular(500); return x; }
            }
        } catch (Exception e) { System.out.println("AmbulanceStaff.pick(" + id + "): " + firstLine(e)); }
        return "";
    }

    /** Staff Type then Staff Name (the name list fills after a type is chosen). */
    public String selectStaffTypeAndName() {
        lastStaffType = pickFirstReal("asType", "");
        page.waitForTimeout(800);
        lastStaffName = pickFirstReal("asStaff", "");
        return "Staff Type=" + (lastStaffType.isEmpty() ? "(none)" : lastStaffType) + "; Staff Name=" + (lastStaffName.isEmpty() ? "(none)" : lastStaffName);
    }

    public boolean staffTypeAndNameSelected() { return !lastStaffType.isEmpty() && !lastStaffName.isEmpty(); }

    /** Click Add in the Add Staff card; returns the toast text. &#9888; changes the roster. */
    public String clickAddAndGetToast() {
        try { main().getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("Add").setExact(true)).last().click(new Locator.ClickOptions().setTimeout(8000)); }
        catch (Exception e) { return "(Add not clickable: " + firstLine(e) + ")"; }
        return toast(8000);
    }

    /** Tick the first checkbox in the roster card. Reports what was found, or a message starting "(" when nothing was. */
    public String tickSelectCheckbox() {
        try {
            Locator box = rosterCard().getByRole(AriaRole.CHECKBOX).first();
            if (box.count() == 0) return "(no checkbox found in the roster card)";
            box.check(new Locator.CheckOptions().setTimeout(5000));
            selected = true;
            return "Ticked the first roster row (" + lastStaffName + ")";
        } catch (Exception e) { return "(could not tick: " + firstLine(e) + ")"; }
    }

    /** Click Edit in the roster card (a button named Edit, or an edit icon). Returns what was clicked, "" if none. */
    public String clickEdit() {
        try {
            Locator edit = rosterCard().getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName(java.util.regex.Pattern.compile("edit", java.util.regex.Pattern.CASE_INSENSITIVE))).first();
            if (edit.count() == 0) return "";
            edit.click(new Locator.ClickOptions().setTimeout(5000));
            waitForAngular(500);
            return "Edit button";
        } catch (Exception e) { return ""; }
    }

    /** Pick another name in the row dropdown that Edit opened. */
    public String selectStaffNameForEdit() {
        try {
            Locator sel = rosterCard().locator("select").first();
            if (sel.count() == 0) return "(no dropdown in the roster card)";
            for (String t : sel.locator("option").allInnerTexts()) {
                String x = t.trim();
                if (!x.isEmpty() && !x.startsWith("-") && !x.equals(lastStaffName)) { sel.selectOption(new SelectOption().setLabel(x)); lastStaffNameEdited = x; return x; }
            }
            return "(no other name offered)";
        } catch (Exception e) { return "(error: " + firstLine(e) + ")"; }
    }

    /** Click the screen's Save button; returns the toast text. &#9888; changes the roster. */
    public String clickSaveAndGetToast() { return saveAndGetToast(); }
}
