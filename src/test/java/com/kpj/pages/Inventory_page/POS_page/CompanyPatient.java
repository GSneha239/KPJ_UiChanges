package com.kpj.pages.Inventory_page.POS_page;

import com.kpj.pages.BasePage;
import com.kpj.pages.Op_page.RegistrationPage.PatientProfile;
import com.kpj.pages.Op_page.RegistrationPageUi;
import com.kpj.pages.newui.PurchaseUi;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.SelectOption;

import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** OP &gt; Registration: a new test patient whose first payor is a company, so that a bill of its own can be settled by that company. */
public class CompanyPatient extends BasePage {

    private final PurchaseUi ui;
    private final RegistrationPageUi reg;

    /** The payor rows after Add, and the messages shown. */
    public String payors = "", said = "";

    public CompanyPatient(Page page, PurchaseUi ui) { super(page); this.ui = ui; this.reg = new RegistrationPageUi(page); }

    /** Adds the payor (GL Approved, RM 500) in Payor Information; true when it is in the list. */
    public boolean addPayor(String type, String payor) {
        reg.scrollTo("reg-payor-h");
        Locator section = page.locator("section:has(#reg-payor-h)").first();
        if (section.locator("#py-type").count() == 0) { section.locator("button").filter(new Locator.FilterOptions().setHasText("Payor Information")).first().click(); ui.pause(1500); }
        page.locator("#py-type").selectOption(new SelectOption().setLabel(type));
        ui.pause(2000);
        Locator box = page.locator("#py-rcv");
        box.fill("");
        box.pressSequentially(payor, new Locator.PressSequentiallyOptions().setDelay(60));
        Locator hit = page.locator("li:visible, [role=option]:visible").filter(new Locator.FilterOptions().setHasText(payor)).first();
        try { hit.waitFor(new Locator.WaitForOptions().setTimeout(15000)); } catch (RuntimeException e) { said = "No payor is listed for " + payor; return false; }
        hit.click();
        ui.pause(2500);
        page.locator("#py-ps").selectOption(new SelectOption().setLabel("GL Approved"));
        page.locator("#py-gl").fill("GL" + (10000 + (int) (Math.random() * 89999)));
        page.locator("#py-gla").fill("500");
        section.locator("button:visible").filter(new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*Add\\s*$"))).first().click();
        ui.pause(2500);
        said = ui.toastNow();
        payors = PurchaseUi.clean(String.join(" // ", section.locator("table tbody tr").allInnerTexts()));
        return payors.contains(payor);
    }

    /** A company payor needs at least one document, or the patient is not saved: Attach Document in the payor's row, file, description, Add, OK. */
    private boolean attachDocument(String payor, Path file) {
        Locator row = page.locator("section:has(#reg-payor-h) tbody tr").filter(new Locator.FilterOptions().setHasText(payor)).first();
        Locator open = row.locator("button[aria-label*='Attach Document'], button[title*='Attach Document'], button:has-text('Attach Document')").first();
        if (open.count() == 0) { said = "The payor row has no Attach Document button"; return false; }
        open.click();
        Locator window = page.locator("[role=dialog]:visible").filter(new Locator.FilterOptions().setHasText("Document List")).last();
        try { window.waitFor(new Locator.WaitForOptions().setTimeout(15000)); } catch (RuntimeException e) { said = "The Attach Document window did not open"; return false; }
        window.locator("input[type=file]").setInputFiles(file);
        for (int i = 0; i < 20 && window.locator("input[aria-label='Chosen file']").inputValue().isEmpty(); i++) ui.pause(300);
        ui.pause(1000);
        window.locator("#ad-desc").fill("Guarantee letter");
        window.locator("button").filter(new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*Add\\s*$"))).first().click();
        Locator listed = window.locator("tbody tr").filter(new Locator.FilterOptions().setHasText("Guarantee letter"));
        for (int i = 0; i < 10 && listed.count() == 0; i++) ui.pause(300);
        boolean added = listed.count() > 0;
        if (!added) said = "The document was not added: " + ui.toastNow();
        window.locator("button").filter(new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*OK\\s*$"))).first().click();
        ui.pause(1500);
        return added;
    }

    /** The first Visit Type ("Elective") is refused for a new patient as a cross consultation: chooses the wanted one, in a department that offers it. */
    private void chooseVisitType(String wanted) {
        for (String department : new String[]{"ALLIED HEALTH", ""}) {
            if (!department.isEmpty()) {
                page.locator("#rv-dept").selectOption(new SelectOption().setLabel(department));
                // the first doctor of the list can be one without any visit type; Doctor 172 has them all
                Locator doctor = page.locator("#rv-doc option").filter(new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*Doctor 172\\s*$")));
                for (int i = 0; i < 30 && doctor.count() == 0; i++) ui.pause(400);
                if (doctor.count() == 0) continue;
                page.locator("#rv-doc").selectOption(new SelectOption().setLabel("Doctor 172"));
                ui.pause(1500);
            }
            if (!filled("rv-vt")) continue;
            Locator type = page.locator("#rv-vt option").filter(new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*" + wanted + "\\s*$")));
            if (type.count() == 0) continue;
            page.locator("#rv-vt").selectOption(new SelectOption().setLabel(wanted));
            // the server answers three times before the visit's service stays in the list: saved earlier, the patient gets no registration fee
            ui.pause(3000);
            Locator fee = page.locator("main").getByText("Registration Fees");
            for (int i = 0; i < 40 && fee.count() == 0; i++) ui.pause(500);
            if (fee.count() == 0) System.out.println("CompanyPatient: no registration fee is listed for the visit type " + wanted);
            return;
        }
    }

    /** Queue No is emptied some time after the department or the doctor changed (when the cabins arrive), so it is entered last and must stay for 4 seconds. */
    private void queueNumber() {
        Locator box = page.locator("#rv-tok");
        String number = String.valueOf(100 + (int) (Math.random() * 900));
        for (int i = 0, kept = 0; i < 40 && kept < 8; i++) {
            if (box.inputValue().isEmpty()) { box.fill(number); kept = 0; } else kept++;
            ui.pause(500);
        }
    }

    /** Clicks Save; false when the button stays locked. */
    private boolean clickSave() {
        try { reg.clickSave(); return true; }
        catch (RuntimeException e) { said = "The Save button stays locked. " + reg.missingFields() + " " + reg.popups(); return false; }
    }

    /** Waits for a list that depends on another one. */
    private boolean filled(String id) {
        for (int i = 0; i < 40; i++) {
            ui.pause(300);
            if (((Number) page.evaluate("id => document.getElementById(id).options.length", id)).intValue() > 1) return true;
        }
        return false;
    }

    /** Registers the patient ("" as payor: self pay only); returns the new MRN, "" when it was not saved (see {@link #said}). */
    public String register(PatientProfile p, Path photo, String type, String payor) {
        // the City list sometimes stays empty: start the form again
        for (int attempt = 1; ; attempt++) {
            try {
                reg.open();
                reg.fillPatientInformation(p, photo);
                reg.fillCorrespondence(p);
                reg.fillOtherDetails();
                reg.addNextOfKin(p);
                break;
            } catch (IllegalStateException e) {
                said = PurchaseUi.firstLine(e);
                System.out.println("CompanyPatient: attempt " + attempt + " - " + said);
                if (attempt == 3) return "";
                ui.open("Inventory", "Point Of Sale", "/inventory/item-sale");
                ui.pause(1500);
            }
        }
        if (!payor.isEmpty() && !addPayor(type, payor)) { said = "The payor was not added: " + said; return ""; }
        if (!payor.isEmpty() && !attachDocument(payor, photo)) return "";
        java.util.Iterator<String> types = java.util.List.of("New", "No Information").iterator();
        reg.fillVisitInformation();
        chooseVisitType(types.next());
        queueNumber();
        System.out.println("CompanyPatient: visit " + reg.selected("rv-dept") + " / " + reg.selected("rv-doc") + " / " + reg.selected("rv-vt") + ", queue " + reg.value("rv-tok"));
        if (!clickSave()) return "";
        // answers every question and keeps every message: an error message is only shown for a few seconds
        java.util.Set<String> seen = new java.util.LinkedHashSet<>();
        Matcher mrn = Pattern.compile("Saved: MRN ([A-Za-z0-9][A-Za-z0-9-]*)").matcher("");
        String number = "";
        long end = System.currentTimeMillis() + 60000;
        while (number.isEmpty() && System.currentTimeMillis() < end) {
            String shown = reg.popups();
            for (String s : shown.split(" \\|\\| ")) if (!s.trim().isEmpty() && !s.contains("Not registered yet") && !s.startsWith("MIMS Service")) seen.add(s.trim());
            if (mrn.reset(shown).find()) { number = mrn.group(1); break; }
            if (shown.contains("Visit Type Not Allowed") && types.hasNext()) {
                chooseVisitType(types.next());
                for (int i = 0; i < 20 && reg.popups().contains("Visit Type Not Allowed"); i++) ui.pause(500);
                queueNumber();
                if (!clickSave()) return "";
                end = System.currentTimeMillis() + 60000;
                continue;
            }
            Locator go = page.locator("[role=dialog]:visible button, [role=alertdialog]:visible button").filter(new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*(Save|Yes|OK)\\s*$", Pattern.CASE_INSENSITIVE)));
            if (go.count() > 0) try { go.last().click(new Locator.ClickOptions().setTimeout(3000)); ui.pause(900); } catch (RuntimeException ignore) { }
            ui.pause(300);
        }
        said = seen.isEmpty() ? "Nothing was shown after Save" : String.join(" | ", seen);
        if (number.isEmpty()) return "";
        reg.waitDialog(10000);
        ui.pause(3000);
        ui.closeOtherTabs();
        for (int i = 0; i < 4 && page.locator("[role=dialog]:visible, [role=alertdialog]:visible").count() > 0; i++) {
            Locator close = page.locator("[role=dialog]:visible button, [role=alertdialog]:visible button").filter(new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*(Close|Cancel|No|OK)\\s*$", Pattern.CASE_INSENSITIVE)));
            if (close.count() > 0) close.last().click(); else page.keyboard().press("Escape");
            ui.pause(1000);
        }
        return number;
    }
}
