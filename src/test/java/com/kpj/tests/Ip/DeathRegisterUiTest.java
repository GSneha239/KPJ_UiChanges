package com.kpj.tests.Ip;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.options.SelectOption;

/**
 * Nursing Station > Death Register (/nursing/death-register) on the redesigned UI: load a test patient without a death register, fill the deceased form, informant and body claimant,
 * Submit, then load the patient again. SAVES a death register record. Only test-looking patients are used. Option: -Ddr.mrn=
 */
public class DeathRegisterUiTest extends IpUiBase {

    public DeathRegisterUiTest() { super("NursingStation_DeathRegister", "Death Register", "/nursing/death-register"); }

    @Override
    protected String area() { return "Nursing Station"; }

    @Override
    protected String description() { return "Open Death Register, load a test patient, fill the deceased form, doctors, informant and body claimant, Submit and verify that the record is saved."; }

    private String toasts() { return String.join(" | ", page.locator(".toast:visible, .p-toast-message:visible").allInnerTexts()).replaceAll("\\s+", " ").trim(); }

    private String text() { return page.locator("main#main").innerText().replaceAll("\\s+", " "); }

    private String val(String id) { return page.locator("#" + id).inputValue(); }

    /** Picks an option whose label matches, else the first real one; waits for dependent lists to fill. */
    private void choose(String id, String... preferred) {
        Locator s = page.locator("#" + id);
        for (int i = 0; i < 16 && s.locator("option").count() < 2; i++) page.waitForTimeout(500);
        java.util.List<String> all = s.locator("option").allInnerTexts();
        if (all.size() < 2) return;
        for (String p : preferred)
            for (int i = 1; i < all.size(); i++)
                if (all.get(i).trim().equalsIgnoreCase(p)) { s.selectOption(new SelectOption().setIndex(i)); page.waitForTimeout(700); return; }
        s.selectOption(new SelectOption().setIndex(1));
        page.waitForTimeout(700);
    }

    private void type(String id, String value) {
        Locator f = page.locator("#" + id);
        if (f.count() > 0 && f.isEditable() && f.inputValue().isEmpty()) { f.fill(value); f.press("Tab"); }
    }

    /** The date boxes are read-only: open the calendar and click today. */
    private void today(String id) {
        Locator f = page.locator("#" + id);
        if (f.count() == 0 || !f.inputValue().isEmpty()) return;
        f.click();
        Locator day = page.locator(".p-datepicker-panel:visible td.p-datepicker-today > span").first();
        day.click();
        page.waitForTimeout(400);
        if (page.locator(".p-datepicker-panel:visible").count() > 0) page.keyboard().press("Escape");
    }

    private boolean load(String mrn) {
        page.locator("#dr-mrn").fill(mrn);
        page.locator("button[aria-label='Find patient by MRN']").click();
        page.waitForTimeout(4500);
        return !text().contains("No patient selected");
    }

    /** Country used for both addresses: Malaysia unless none of its states lists a city. */
    private String country = "Malaysia";

    private boolean stateAndCity(String state, String city, int limit) {
        Locator s = page.locator("#" + state);
        for (int i = 0; i < 16 && s.locator("option").count() < 2; i++) page.waitForTimeout(500);
        int states = s.locator("option").count();
        for (int i = 1; i < Math.min(states, limit + 1); i++) {
            s.selectOption(new SelectOption().setIndex(i));
            page.waitForTimeout(1000);
            if (page.locator("#" + city + " option").count() > 1) { choose(city); return true; }
        }
        return false;
    }

    private void person(String p, String name, String idNo, String relation) {
        choose("dr-" + p + "px", "Mr.", "Mr", "Mrs", "Mrs.");
        type("dr-" + p + "nm", name);
        type("dr-" + p + "s1", "No 12 Jalan SS 2/10");
        type("dr-" + p + "s2", "Petaling Jaya");
        type("dr-" + p + "pc", "47300");
        choose("dr-" + p + "co", country);
        stateAndCity("dr-" + p + "st", "dr-" + p + "ci", 3);
        choose("dr-" + p + "it", "Malaysia Identity Card");
        type("dr-" + p + "in", idNo);
        choose("dr-" + p + "oc", "Engineer", "Teacher");
        type("dr-" + p + "ph", "123456789");
        choose("dr-" + p + "rl", relation);
    }

    @Override
    protected void screen() {
        page.waitForTimeout(2000);
        check("Death Register form", "Look at the patient box, Deceased Form, Submit and Close", "All are shown",
                "MRN=" + (page.locator("#dr-mrn").count() > 0) + " | Cause of death=" + (page.locator("#dr-cod").count() > 0) + " | Submit=" + has("Submit") + " Close=" + has("Close")
                        + " | Doctors=" + page.locator("#dr-bd option").count(), page.locator("#dr-cod").count() > 0 && has("Submit"));

        String mrn = "";
        StringBuilder tried = new StringBuilder();
        for (String c : new String[]{System.getProperty("dr.mrn", "PRN-01-1340411"), "1100340030", "1100339428", "1100339760", "1100338847"}) {
            if (!load(c)) { tried.append(c).append(" (not loaded ").append(toasts()).append("); "); continue; }
            String t = text();
            if (!t.toLowerCase().contains("test")) { tried.append(c).append(" (not a test patient); "); continue; }
            if (!val("dr-cod").isEmpty()) { tried.append(c).append(" (already registered); "); continue; }
            mrn = c;
            break;
        }
        if (mrn.isEmpty()) {
            step(page, "Load a patient", "Search test patients for one without a death register", "One is found", "None free. Tried: " + tried + "Pass -Ddr.mrn=", "MANUAL");
            return;
        }
        String banner = text().replaceAll(".*?Episode ", "");
        check("Load the patient", "Type the MRN " + mrn + " and click the search icon", "The patient loads with no earlier death register",
                banner.substring(0, Math.min(110, banner.length())) + (tried.length() > 0 ? " | skipped: " + tried : ""), true);

        choose("dr-bd", "Doctor 111");
        type("dr-bic", "700101105555");
        today("dr-bp");
        choose("dr-pd", "Doctor 111");
        type("dr-cod", "Cardiorespiratory arrest secondary to septic shock");
        today("dr-dd");
        type("dr-sn", "SN" + (System.currentTimeMillis() % 1_000_000));
        check("Fill the Deceased Form", "Choose both doctors, IC, burial permit date, cause of death, death date and serial number", "The fields hold the values",
                "Doctor=" + chosen("dr-bd") + " | Speciality=" + val("dr-bsp") + " | Burial date=" + val("dr-bp") + " | Death date=" + val("dr-dd") + " | Serial=" + val("dr-sn"),
                !val("dr-dd").isEmpty() && !val("dr-sn").isEmpty() && !val("dr-cod").isEmpty());

        choose("dr-informantco", "Malaysia");
        boolean cities = stateAndCity("dr-informantst", "dr-informantci", 60);
        check("City list for a Malaysian address", "Choose Malaysia, then each state in the Informant block", "The City list (a required field) has cities",
                cities ? "Cities listed for " + chosen("dr-informantst") : "No city for any of the " + (page.locator("#dr-informantst option").count() - 1) + " Malaysian states, so a Malaysian address cannot be submitted", cities);
        if (!cities) country = "Australia";

        person("informant", "Auto Test Informant", "900515105234", "Son (S)");
        today("dr-ifd");
        type("dr-ifr", "Auto test informant remark");
        check("Fill the Informant", "Fill name, address, ID, occupation, phone and relationship", "The informant block is filled",
                "Name=" + val("dr-informantnm") + " | Country=" + chosen("dr-informantco") + " | State=" + chosen("dr-informantst") + " | City=" + chosen("dr-informantci") + " | Relation=" + chosen("dr-informantrl"),
                !val("dr-informantnm").isEmpty());

        person("claim", "Auto Test Claimant", "880420085678", "Brother (B)");
        check("Fill Body Claimed By", "Fill name, address, ID, occupation, phone and relationship", "The claimant block is filled",
                "Name=" + val("dr-claimnm") + " | State=" + chosen("dr-claimst") + " | City=" + chosen("dr-claimci") + " | Relation=" + chosen("dr-claimrl"), !val("dr-claimnm").isEmpty());

        today("dr-mrd");
        today("dr-mld");
        type("dr-mrk", "Automation test - body released to the claimant after verification.");
        type("dr-crk", "Automation test");

        btn("Submit").click();
        String said = "";
        for (int i = 0; i < 15 && said.isEmpty(); i++) {
            page.waitForTimeout(1000);
            Locator yes = page.locator("[role=dialog]:visible button:text-is('Yes'), [role=alertdialog]:visible button:text-is('Yes')");
            if (yes.count() > 0) yes.first().click();
            said = toasts();
        }
        String low = said.toLowerCase();
        boolean ok = (low.contains("succes") || low.contains("saved")) && !low.contains("error");
        check("Click Submit", "Click Submit", "A success message appears", said.isEmpty() ? "No message within 15 s. " + dialogText() : said, ok);
        if (!ok) return;

        page.waitForTimeout(3000);
        if (!page.url().endsWith(mrn) && page.locator("#dr-mrn").count() == 0) goTo("/nursing/death-register");
        if (page.locator("button:text-is('New record')").count() > 0) { page.locator("button:text-is('New record')").first().click(); page.waitForTimeout(1500); }
        boolean again = load(mrn);
        String cause = val("dr-cod");
        check("Reload the patient", "Search " + mrn + " again", "The saved cause of death and serial number are shown", "Cause=" + cause + " | Serial=" + val("dr-sn"), again && cause.startsWith("Cardiorespiratory"));
        addSummary("Patient", mrn);
        addSummary("Result", said);
    }
}
