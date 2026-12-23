package com.kpj.tests.Ip;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.options.SelectOption;

/**
 * Nursing Station > Nurse Roster (/nursing/nurse-roster) on the redesigned UI: New Roster, department, nurse, station, team and shift, Add, Save, then check the roster list.
 * SAVES a real roster for a nurse who has none in the shown days. Option: -Dnr.staff=
 */
public class NurseRosterUiTest extends IpUiBase {

    public NurseRosterUiTest() { super("NursingStation_NurseRoster", "Nurse Roster", "/nursing/nurse-roster"); }

    @Override
    protected String area() { return "Nursing Station"; }

    @Override
    protected String description() { return "Open Nurse Roster, create a roster (department, nurse, dates, station, team, shift), Add, Save and check the nurse is listed."; }

    private String toasts() { return String.join(" | ", page.locator(".toast:visible, .p-toast-message:visible").allInnerTexts()).replaceAll("\\s+", " ").trim(); }

    private String text() { return page.locator("main#main").innerText().replaceAll("\\s+", " "); }

    private java.util.List<String> staffListed() {
        java.util.List<String> out = new java.util.ArrayList<>();
        for (String r : page.locator("main#main tbody tr td:first-child").allInnerTexts()) out.add(r.trim());
        return out;
    }

    private String select(int index, String... preferred) {
        Locator s = page.locator("main#main select").nth(index);
        for (int i = 0; i < 16 && s.locator("option").count() < 2; i++) page.waitForTimeout(500);
        java.util.List<String> all = s.locator("option").allInnerTexts();
        int pickAt = 1;
        for (String p : preferred)
            for (int i = 1; i < all.size(); i++) if (all.get(i).trim().startsWith(p)) { pickAt = i; s.selectOption(new SelectOption().setIndex(pickAt)); page.waitForTimeout(900); return all.get(pickAt).trim(); }
        if (all.size() < 2) return "";
        s.selectOption(new SelectOption().setIndex(pickAt));
        page.waitForTimeout(900);
        return all.get(pickAt).trim();
    }

    private String save() {
        for (Locator t : page.locator(".toast:visible, .p-toast-message:visible").all()) { try { t.waitFor(new Locator.WaitForOptions().setState(com.microsoft.playwright.options.WaitForSelectorState.HIDDEN).setTimeout(8000)); } catch (RuntimeException ignore) { } }
        btn("Save").click();
        String said = "";
        for (int i = 0; i < 15 && said.isEmpty(); i++) {
            page.waitForTimeout(1000);
            Locator yes = page.locator("[role=dialog]:visible button:text-is('Yes'), [role=alertdialog]:visible button:text-is('Yes')");
            if (yes.count() > 0) yes.first().click();
            said = toasts();
        }
        return said;
    }

    @Override
    protected void screen() {
        page.waitForTimeout(3000);
        java.util.List<String> before = staffListed();
        check("Roster list", "Look at the filters, New Roster, Excel, Print and the grid", "All are shown",
                "New Roster=" + has("New Roster") + " | Excel=" + has("Excel") + " Print=" + has("Print") + " | Staff rostered in the shown days=" + before.size(),
                has("New Roster") && page.locator("main#main table").count() > 0);

        btn("New Roster").click();
        page.waitForTimeout(3000);
        boolean form = page.url().endsWith("/nurse-roster/new") && has("Add") && has("Save");
        check("Click New Roster", "Click New Roster", "The roster form opens with Add and Save", "Now on " + page.url().replaceFirst("https?://[^/]+", ""), form);
        if (!form) return;

        String dept = select(0, "ACCIDENT & EMERGENCY");
        page.waitForTimeout(1500);
        check("Select the department", "Choose ACCIDENT & EMERGENCY", "The department is selected", "Department=" + dept, !dept.isEmpty());

        Locator multi = page.locator("main#main p-multiselect").first();
        multi.click();
        page.waitForTimeout(1500);
        Locator options = page.locator("li[role=option]:visible");
        java.util.List<String> names = options.allInnerTexts();
        String wanted = System.getProperty("nr.staff", "");
        String staff = "";
        int at = -1;
        for (int i = 0; i < names.size(); i++) {
            String n = names.get(i);
            String name = n.trim().split("\\R")[0].trim();
            if (wanted.isEmpty() ? name.startsWith("Nurse") && !before.contains(name) : name.equalsIgnoreCase(wanted)) { staff = name; at = i; break; }
        }
        if (staff.isEmpty()) {
            step(page, "Select the nurse", "Pick a nurse with no roster in the shown days", "One is available", "All " + names.size() + " staff already have a roster. Pass -Dnr.staff=", "MANUAL");
            return;
        }
        options.nth(at).click();
        page.keyboard().press("Escape");
        page.waitForTimeout(800);
        check("Select the nurse", "Open Staff Name and tick " + staff, "The nurse is selected", "Staff Name=" + multi.innerText().replaceAll("\\s+", " "), multi.innerText().contains(staff));

        String station = select(1, "Automation station", "CICU");
        String team = select(2, "TA");
        String shift = select(3, "AM");
        java.util.List<String> dates = new java.util.ArrayList<>();
        for (Locator d : page.locator("main#main input").all()) { String v = d.inputValue(); if (v.matches("\\d{2}/\\d{2}/\\d{4}")) dates.add(v); }
        check("Dates, station, team and shift", "Keep the default From/To dates; choose station, team and shift", "All are set",
                "Dates=" + dates + " | Station=" + station + " | Team=" + team + " | Shift=" + shift, dates.size() == 2 && !station.isEmpty() && !shift.isEmpty());

        btn("Add").click();
        page.waitForTimeout(2500);
        boolean added = page.locator("main#main tbody").innerText().contains(staff);
        check("Click Add", "Click Add", "The nurse is added to the roster grid", (added ? "Row added for " + staff : "No row. ") + " " + toasts() + " " + dialogText(), added);
        if (!added) return;

        String said = save();
        // one roster per department, station and week: on that refusal move to the next station
        StringBuilder taken = new StringBuilder();
        String nurse = staff;
        for (int i = 1; said.toLowerCase().contains("already exists") && i < Math.min(12, page.locator("main#main select").nth(1).locator("option").count()); i++) {
            taken.append(station).append("; ");
            btn("Clear").click();
            page.waitForTimeout(1500);
            select(0, "ACCIDENT & EMERGENCY");
            page.waitForTimeout(1500);
            multi.click();
            page.waitForTimeout(1200);
            options.filter(new Locator.FilterOptions().setHasText(nurse)).first().click();
            page.keyboard().press("Escape");
            Locator stations = page.locator("main#main select").nth(1);
            stations.selectOption(new SelectOption().setIndex(i));
            station = stations.locator("option").nth(i).innerText().trim();
            select(2, "TA");
            select(3, "AM");
            btn("Add").click();
            page.waitForTimeout(2000);
            said = save();
        }
        if (taken.length() > 0) addSummary("Stations already rostered this week", taken.toString());
        String low = said.toLowerCase();
        boolean ok = (low.contains("succes") || low.contains("saved")) && !low.contains("error");
        check("Click Save", "Click Save (next station if this one already has a roster for the week)", "A success message appears", said.isEmpty() ? "No message within 15 s. " + dialogText() : said, ok);

        page.waitForTimeout(2000);
        if (!page.url().endsWith("/nursing/nurse-roster")) {
            if (has("Back")) btn("Back").click();
            page.waitForTimeout(3000);
        }
        boolean listed = staffListed().contains(staff);
        check("Verify in the roster list", "Return to the list", "The nurse is listed for the days saved", listed ? staff + " is listed (" + staffListed().size() + " staff)" : "Not listed: " + staffListed(), listed);
        addSummary("Nurse", staff);
        addSummary("Result", ok ? said : "Not confirmed");
    }
}
