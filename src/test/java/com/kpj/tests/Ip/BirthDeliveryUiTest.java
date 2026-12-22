package com.kpj.tests.Ip;

import com.microsoft.playwright.Locator;

/** Nursing Station > Birth Delivery Details (/nursing/birth-delivery) on the redesigned UI: load the mother by MRN, fill delivery data and the newborn, Add, Submit. */
public class BirthDeliveryUiTest extends IpUiBase {

    public BirthDeliveryUiTest() { super("NursingStation_BirthDeliveryDetails", "Birth Delivery Details", "/nursing/birth-delivery"); }

    @Override
    protected String area() { return "Nursing Station"; }

    @Override
    protected String description() { return "Load the mother by MRN, fill the delivery data and the newborn's mandatory details, Add the baby, Submit; wait for the success message."; }

    private String mainText() { return page.locator("main").innerText().replaceAll("\\s+", " "); }

    @Override
    protected void screen() {
        dumpForm("birth");
        String[] candidates = System.getProperty("bd.mrn") != null ? System.getProperty("bd.mrn").split(",") : new String[]{"ED000144", "ED000182", "1000000746"};
        String mrn = "";
        for (String c : candidates) {
            Locator box = page.locator("#bd-mrn");
            box.click();
            box.press("Control+a");
            box.pressSequentially(c);
            box.press("Tab");
            page.locator("#bd-mrn").locator("xpath=following::button[1]").click();
            page.waitForTimeout(4000);
            String visit = page.locator("#bd-visit").count() > 0 ? page.locator("#bd-visit").inputValue() : "";
            String t = mainText();
            System.out.println("MOTHER " + c + " visit=[" + visit + "] msg=" + said() + " | " + (t.contains("No mother selected") ? "No mother selected" : "mother shown"));
            if (!t.contains("No mother selected") || !visit.isEmpty()) { mrn = c; break; }
        }
        int at = mainText().indexOf("Visit");
        check("Load the mother", "Type the mother's MRN and click search", "The mother and her visit are loaded",
                mrn.isEmpty() ? "No candidate MRN loaded a mother. " + said() : "MRN " + mrn + " | Visit=" + page.locator("#bd-visit").inputValue() + " | " + (mainText().contains("No mother selected") ? "banner still says no mother selected" : "mother banner shown"), !mrn.isEmpty());
        if (mrn.isEmpty()) return;

        // delivery data
        fill("bd-gr", "1");
        fill("bd-pa", "0");
        pick("bd-an");
        pick("bd-tob");
        pick("bd-dby");
        fill("bd-cbn", "Automation midwife");
        page.locator("input[type=radio]").first().check();
        pass("Delivery data", "Gravida, para, antenatal care, type of birth, delivered by, conducted by, mother's condition", "The delivery section is filled",
                "Gravida=" + page.locator("#bd-gr").inputValue() + " | Antenatal=" + chosen("bd-an") + " | Type of birth=" + chosen("bd-tob") + " | Delivered by=" + chosen("bd-dby"));

        // newborn
        String baby = "BABY" + System.currentTimeMillis() % 100000;
        fill("bb-n", baby);
        pick("bb-ds");
        pick("bb-lm");
        pick("bb-lt");
        pick("bb-dep");
        page.waitForTimeout(1500);
        String doc = pick("bb-doc");
        pick("bb-g");
        pick("bb-bp");
        pick("bb-pl");
        fill("bb-w", "3.2");
        fill("bb-l", "50");
        fill("bb-a1", "9");
        String info = "Name=" + baby + " | Delivery status=" + chosen("bb-ds") + " | Department=" + chosen("bb-dep") + " | Paediatrician=" + chosen("bb-doc") + " | Gender=" + chosen("bb-g") + " | Weight=" + page.locator("#bb-w").inputValue() + " | DOB=" + page.locator("#bb-dob").inputValue() + " | Time=" + page.locator("#bb-tob").inputValue();
        check("Newborn details", "Name, delivery status, labour mode and type, department, paediatrician, gender, birth procedure and place, weight, length, APGAR", "The newborn's mandatory fields are filled", info, !chosen("bb-g").isEmpty() && !chosen("bb-g").startsWith("-") && !doc.isEmpty());

        page.locator("button:text-is('Add'):visible").first().click();
        page.waitForTimeout(2500);
        String t = mainText();
        String chip = t.replaceFirst(".*(Babies \\d+ Admitted \\d+ Unsaved \\d+).*", "$1");
        boolean added = t.contains("Unsaved 1") || t.contains(baby);
        check("Add the baby", "Click Add", "The baby is added to the list of birth data", chip + " | " + said(), added);

        page.locator("button:text-is('Submit'):visible").first().click();
        String toast = "";
        for (int i = 0; i < 15 && toast.isEmpty(); i++) { page.waitForTimeout(1500); toast = said(); }
        page.waitForTimeout(1000);
        String all = String.join(" | ", page.locator(".p-toast-message:visible, [role=alert]:visible, [role=dialog]:visible, [class*=toast]:visible").allInnerTexts()).replaceAll("\\s+", " ").trim();
        if (all.length() > toast.length()) toast = all;
        String tl = toast.toLowerCase();
        boolean ok = (tl.contains("saved") || tl.contains("succes") || tl.contains("added") || tl.contains("report")) && !tl.contains("error") && !tl.contains("mandatory") && !tl.contains("please");
        check("Submit", "Click Submit; wait for the success message", "A success message appears", toast.isEmpty() ? "No message within 22 s" : ok ? toast : "Submit not confirmed - the screen answered: \"" + toast + "\"", ok);
        addSummary("Mother MRN", mrn);
        addSummary("Baby Name", baby);
        addSummary("Result", ok ? toast : "Not confirmed");
    }
}
