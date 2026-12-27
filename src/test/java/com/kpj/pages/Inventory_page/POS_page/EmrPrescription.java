package com.kpj.pages.Inventory_page.POS_page;

import com.kpj.pages.BasePage;
import com.kpj.pages.newui.PurchaseUi;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Response;
import com.microsoft.playwright.options.SelectOption;

/** Nursing Station &gt; EMR Workspace: saves a drug prescription for a test patient, so that CDR Dispense Process has one of its own to dispense. */
public class EmrPrescription extends BasePage {

    public static final String ROUTE = "/nursing/emr/workspace";

    private final PurchaseUi ui;

    /** The server's status for the last Save; 0 when it was not sent. */
    public int status = 0;

    /** The number of the prescription saved last ("PRESC-KPJ-0000602"), and what the screen itself put in Additional Instruction. */
    public String number = "", defaultInstruction = "";

    public EmrPrescription(Page page, PurchaseUi ui) { super(page); this.ui = ui; }

    private Locator one(String css) { return page.locator("main " + css + " >> visible=true").first(); }

    private boolean section(String name) {
        Locator item = page.locator("button.emr-nav-i:visible").filter(new Locator.FilterOptions().setHas(page.locator("span.lbl:text-is('" + name + "')")));
        if (item.count() == 0) {
            Locator all = page.locator("main button:visible").filter(new Locator.FilterOptions().setHasText("Sections"));
            if (all.count() > 0) { all.first().click(); ui.pause(1000); }
        }
        if (item.count() == 0) return false;
        item.first().click();
        ui.pause(2500);
        return true;
    }

    /** Opens the patient's EMR on a visit that has a doctor, sets the Normal EMR tag and the allergy status; "" when ready, else what is missing. */
    public String openPatient(String mrn) {
        if (!ui.openNested(ROUTE, "Nursing Station")) return "EMR Workspace did not open";
        page.locator("#emr-mrn").fill(mrn);
        page.locator("main button:text-is('Open EMR'):visible, button[aria-label='Search Patient']:visible").first().click();
        for (int i = 0; i < 30 && !PurchaseUi.clean(page.locator("#main").innerText()).contains("MRN " + mrn); i++) ui.pause(500);
        Locator discard = page.locator("[role=dialog]:visible button:has-text('Discard'), [role=alertdialog]:visible button:has-text('Discard')");
        if (discard.count() > 0) { discard.first().click(); ui.pause(1500); }
        Locator visits = page.locator("main tbody tr").filter(new Locator.FilterOptions().setHas(page.locator("input[aria-label^='Select visit']")));
        for (int i = 0; i < 40 && visits.count() == 0; i++) ui.pause(500);
        ui.pause(1000);
        int with = -1;
        for (int i = 0; i < visits.count() && with < 0; i++) if (!ui.cell(visits.nth(i), "Doctor").isEmpty()) with = i;
        if (with < 0) return "MRN " + mrn + " has no visit with a doctor";
        if (visits.count() > 1) { visits.nth(with).locator("input[aria-label^='Select visit']").first().click(); ui.pause(4000); }
        Locator tag = one("select");
        if (!"Normal EMR".equals(String.valueOf(tag.evaluate("s => s.options[s.selectedIndex]?.text.trim() || ''")))) {
            tag.selectOption(new SelectOption().setLabel("Normal EMR"));
            ui.pause(1500);
            Locator yes = page.locator("[role=dialog]:visible button:text-is('Yes'), [role=alertdialog]:visible button:text-is('Yes')");
            if (yes.count() > 0) yes.first().click();
            ui.pause(6000);
        }
        if (!section("Allergy")) return "The EMR sections are not shown for this visit";
        Locator none = page.locator("main label:has-text('No Known Drug Allergy') input[type=checkbox]:visible").first();
        if (none.isEnabled() && !none.isChecked()) {
            none.check();
            ui.act(page.locator("main button[aria-label='Save allergy']:visible").first(), 6000);
        }
        return "";
    }

    /** A drug the pharmacy substituted must be acknowledged (View All) before a new one can be added. */
    private void acknowledgeSubstitutions() {
        ui.pause(1500);
        Locator all = page.locator("#main button:visible").filter(new Locator.FilterOptions().setHasText("View All"));
        if (all.count() == 0) return;
        all.first().click();
        Locator list = page.locator("[role=dialog]:visible").filter(new Locator.FilterOptions().setHasText("All Prescriptions"));
        for (int i = 0; i < 16 && list.count() == 0; i++) ui.pause(500);
        if (list.count() == 0) return;
        ui.pause(1500);
        Locator open = list.locator("tbody tr").filter(new Locator.FilterOptions().setHasText("Substituted:")).locator("input[aria-label^='Acknowledge ']:not(:disabled):not(:checked)");
        for (int i = 0; i < 10 && open.count() > 0; i++) { open.first().click(); ui.pause(2500); }
        list.locator("button[aria-label='Close'], button:text-is('Close')").first().click();
        ui.pause(1500);
    }

    /** "This Medication has been ordered by ... Do you want to continue ?" comes when the patient already has the drug: Yes. */
    private void orderedBefore() {
        Locator yes = page.locator("[role=dialog]:visible, [role=alertdialog]:visible").filter(new Locator.FilterOptions().setHasText("Do you want to continue")).locator("button:text-is('Yes')");
        for (int i = 0; i < 6 && yes.count() == 0; i++) ui.pause(400);
        if (yes.count() > 0) { yes.last().click(); ui.pause(1500); }
    }

    /** Prescribes one tablet a day for {@code days} days from the store and clicks Save; returns the messages shown. */
    public String prescribe(String store, String drug, String days) {
        status = 0;
        if (!section("CPOE Prescription")) return "CPOE Prescription is not shown";
        acknowledgeSubstitutions();
        one("select#emr-rx-type").selectOption(new SelectOption().setLabel("Regular Prescription"));
        ui.pause(1000);
        one("select#emr-rx-store").selectOption(new SelectOption().setLabel(store));
        ui.pause(1200);
        Locator box = one("input#emr-rx-drug");
        box.fill("");
        box.pressSequentially(drug, new Locator.PressSequentiallyOptions().setDelay(60));
        Locator hit = box.locator("xpath=following::ul[1]/li").first();
        try { hit.waitFor(new Locator.WaitForOptions().setTimeout(8000)); } catch (RuntimeException e) { return "No drug is listed for " + drug; }
        hit.click();
        ui.pause(2500);
        orderedBefore();
        one("select#emr-rx-route").selectOption(new SelectOption().setLabel("Oral"));
        one("select#emr-rx-unit").selectOption(new SelectOption().setLabel("TABLET"));
        one("input#emr-rx-dose").fill("1");
        one("select#emr-rx-freq").selectOption(new SelectOption().setLabel("OD"));
        one("input#emr-rx-dur").fill(days);
        one("select#emr-rx-day").selectOption(new SelectOption().setLabel("DAY(S)"));
        ui.pause(800);
        one("input#emr-rx-qty").fill(days);
        // the screen fills "0" here by itself, and the server refuses to save the prescription with it
        defaultInstruction = one("input#emr-rx-own").inputValue();
        one("input#emr-rx-own").fill("After food");
        orderedBefore();
        String added = ui.act(page.locator("main button[aria-label='Add drug line']:visible").first(), 3000);
        if (page.locator("main button[aria-label='Remove unsaved line']").count() == 0) return "The drug line was not added: " + added;
        java.util.Set<String> said = new java.util.LinkedHashSet<>();
        try {
            Response r = page.waitForResponse(x -> x.url().contains("/emr/rx/save"), new Page.WaitForResponseOptions().setTimeout(25000), () -> one("button:text-is('Save')").click());
            status = r.status();
        } catch (RuntimeException e) { said.add("Save was not sent to the server"); }
        for (int i = 0; i < 10; i++) {
            for (String t : page.locator(".toast:visible, .p-toast-message:visible").allInnerTexts()) said.add(PurchaseUi.clean(t));
            ui.pause(400);
        }
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("PRESC-[A-Z]+-\\d+").matcher(page.locator("#main").innerText());
        number = "";
        while (status == 200 && m.find()) if (m.group().compareTo(number) > 0) number = m.group();
        return String.join(" | ", said);
    }
}
