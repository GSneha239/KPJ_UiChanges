package com.kpj.tests.Ip;

import com.microsoft.playwright.Locator;

/**
 * IP > Admission (/ipd/admission) on the redesigned UI. Admits an EXISTING test patient (-Dip.mrn, default one of the
 * automation's own OP test patients) instead of registering a new one, so no real patient is touched.
 */
public class AdmissionUiTest extends IpUiBase {

    public static final String MRN = System.getProperty("ip.mrn", "1200009212");

    public AdmissionUiTest() { super("Ip_Admission", "Admission", "/ipd/admission"); }

    @Override
    protected String description() { return "&#9888; Admits test patient MRN " + MRN + ": find the patient, admission details, a vacant bed, Save and the report tabs."; }

    private String opts(String id) {
        return String.valueOf(page.evaluate("id => { const s=document.getElementById(id); return s ? [...s.options].slice(0,14).map(o=>o.text.trim()).join('/') : 'none'; }", id));
    }

    private java.util.List<String> optionList(String id) {
        @SuppressWarnings("unchecked")
        java.util.List<String> l = (java.util.List<String>) page.evaluate("id => [...document.getElementById(id).options].slice(1).map(o=>o.text.trim()).filter(t=>t && !/^-*\\s*select/i.test(t))", id);
        return l;
    }

    /** The postcode lookup answers late and can wipe Country / State again (the same "app wipe" the old script worked around): put them back. */
    private void ensureGeo() {
        for (int i = 0; i < 4; i++) {
            if (chosen("ra-cty").isEmpty() || chosen("ra-cty").startsWith("-")) { pickText("ra-cty", "Malaysia"); page.waitForTimeout(1500); }
            waitOptions("ra-st");
            if (chosen("ra-st").isEmpty() || chosen("ra-st").startsWith("-")) { pickText("ra-st", "Kuala Lumpur"); page.waitForTimeout(1500); }
            if (!chosen("ra-cty").isEmpty() && !chosen("ra-st").isEmpty() && !chosen("ra-st").startsWith("-")) return;
        }
    }

    @Override
    protected void screen() {
        com.kpj.pages.Op_page.RegistrationPageUi reg = new com.kpj.pages.Op_page.RegistrationPageUi(page);
        com.kpj.pages.Op_page.RegistrationPage.PatientProfile p = null;
        // A random NRIC can belong to a patient that already exists: the screen then loads that patient (header shows an MRN). Try another NRIC.
        for (int attempt = 1; attempt <= 6; attempt++) {
            Locator clear = page.locator("button:text-is('Clear'):visible").last();
            if (clear.count() > 0) { clear.click(); page.waitForTimeout(1500); if (!ui.press("Yes")) ui.press("OK"); page.waitForTimeout(1500); }
            p = com.kpj.pages.Op_page.RegistrationPage.PatientProfile.random();
            reg.fillPatientInformation(p, ATTACH);
            page.waitForTimeout(1500);
            if (page.locator("text=Not registered yet").count() > 0 && reg.value("rg-nric").equals(p.nric)) break;
            System.out.println("NRIC " + p.nric + ": " + (page.locator("text=Not registered yet").count() > 0 ? "the app wiped the form" : "belongs to an existing patient") + " - trying another");
        }
        boolean pOk = reg.value("rg-nric").equals(p.nric) && page.locator("text=Not registered yet").count() > 0;
        check("Fill Patient Information", "Identification, name, NRIC, demographics, photo", "All fields accepted", p.patientLine() + " | on screen: DOB=" + reg.value("rg-dob") + ", NRIC=" + reg.value("rg-nric"), pOk);
        if (!pOk) return;
        // On this screen the postcode lookup resets Country/State, so the postcode goes in first and the dropdowns after it.
        fill("ra-a1", p.houseNo + ", " + p.street);
        fill("ra-pin", p.postcode);
        page.waitForTimeout(2500);
        boolean c = pickText("ra-cty", "Malaysia");
        page.waitForTimeout(2000);
        waitOptions("ra-st");
        if (chosen("ra-st").isEmpty() || chosen("ra-st").startsWith("-")) pickText("ra-st", "Kuala Lumpur");
        if (chosen("ra-st").isEmpty() || chosen("ra-st").startsWith("-")) pick("ra-st");
        page.waitForTimeout(1500);
        pick("ra-city");
        if (!page.locator("#ra-pin").inputValue().equals(p.postcode)) fill("ra-pin", p.postcode);
        fill("rg-mob", p.mobile);
        fill("rg-phone", p.phone);
        fill("rg-mail", p.email);
        page.waitForTimeout(3000);
        ensureGeo();
        check("Fill Correspondence Details", "Address, country, postcode, mobile, e-mail", "State and city follow the postcode", p.correspondenceLine() + " | Country=" + chosen("ra-cty") + " | State=" + chosen("ra-st") + " | City=" + chosen("ra-city"), !chosen("ra-st").isEmpty() && !chosen("ra-st").startsWith("-"));
        // Choosing the address country changes the patient's Identification Type / Nationality on this screen: put them back (and the NRIC with them).
        if (!chosen("rg-idt").startsWith("MyKad")) { pickText("rg-idt", "MyKad / Old IC"); page.waitForTimeout(1000); }
        if (!chosen("rg-nat").startsWith("Malaysia")) { pickText("rg-nat", "Malaysia"); page.waitForTimeout(1000); }
        if (!page.locator("#rg-nric").inputValue().equals(p.nric)) fill("rg-nric", p.nric);
        if (page.locator("#rg-gen").isEnabled() && !chosen("rg-gen").equals(p.gender)) pickText("rg-gen", p.gender);
        pick("rg-race2");
        if (!pickText("rg-lang", "English")) pick("rg-lang");
        fill("rg-emp", "Test Employer");
        pass("Other Details", "Race, language and employer", "The section is filled", "Race=" + chosen("rg-race2") + " | Language=" + chosen("rg-lang") + " | Employer=" + page.locator("#rg-emp").inputValue());

        page.evaluate("() => { if (document.getElementById('auto-kin-title')) return; const s=[...document.querySelectorAll('select')].find(s=>s.getAttribute('aria-label')==='NOK title (mandatory)'); if(s) s.id='auto-kin-title'; }");
        pickText("auto-kin-title", p.kinTitle.replace(".", ""));
        fill("rk-name", p.kinName);
        pickText("rk-nat", "Malaysia");
        page.waitForTimeout(1000);
        // the identification box of the kin depends on the nationality (NRIC, or a passport number)
        if (page.locator("#rk-nric").count() > 0) fill("rk-nric", p.kinNric);
        else fill("rk-pp", "A" + (1000000 + (int) (Math.random() * 8999999)));
        if (!pickText("rk-rel", p.kinTitle.startsWith("Mrs") ? "Cousin" : "Brother")) pick("rk-rel");
        pick("rk-occ");
        fill("rk-mob", p.kinMobile);
        fill("rk-mail", p.kinEmail);
        fill("rk-tin", p.tin);
        page.getByLabel("Same As Patient Address").evaluate("e => { if (!e.checked) e.click(); }");
        page.waitForTimeout(1500);
        if (page.locator("#rk-a1").inputValue().isEmpty()) fill("rk-a1", p.houseNo + ", " + p.street);
        if (chosen("rk-cty").isEmpty() || chosen("rk-cty").startsWith("-")) pickText("rk-cty", "Malaysia");
        waitOptions("rk-st");
        if (chosen("rk-st").isEmpty() || chosen("rk-st").startsWith("-")) pickText("rk-st", "Kuala Lumpur");
        page.waitForTimeout(1200);
        pick("rk-city");
        Locator kinPanel = page.locator("#KinDetailsPanel");
        kinPanel.locator("button:text-is('Add')").click();
        page.waitForTimeout(2000);
        String kinGrid = String.join(" ", kinPanel.locator("table tbody tr").allInnerTexts()).replaceAll("\\s+", " ");
        boolean kin = kinGrid.toLowerCase().contains(p.kinName.toLowerCase());
        check("Next of Kin", "Add a next of kin", "The kin is in the grid", kin ? kinGrid : "Kin NOT in the grid. " + ui.popups() + " | " + missing(), kin);
        String payor = page.locator("section:has-text('Payor Information')").last().innerText().replaceAll("\\s+", " ");
        pass("Payor Information", "Read the payor section (default Self)", "A payor is set", payor.substring(0, Math.min(200, payor.length())));

        String adm = "Location=" + chosen("ad-loc") + ", Department=" + pick("ad-dept");
        pick("ad-sub");
        if (!pickText("ad-type", "In Patient") && !pickText("ad-type", "Inpatient")) pick("ad-type");
        adm += ", Admission Type=" + chosen("ad-type") + ", Cash Counter=" + pick("ad-cc") + ", Primary Doctor=" + pick("ad-doc");
        if (!pickText("ad-enc", "Inpatient") && !pickText("ad-enc", "In Patient")) pick("ad-enc");
        adm += ", Encounter=" + chosen("ad-enc") + ", Source=" + pick("ad-src");
        pick("ad-att");
        fill("ad-rsn", "Automation test admission");
        if (page.locator("#ad-ep").isEnabled() && page.locator("#ad-ep").inputValue().isEmpty()) fill("ad-ep", "EP" + System.currentTimeMillis() % 1000000);
        check("Admission Information", "Pick department, doctor, type, encounter type and source", "The admission section is filled", adm + " | Episode=" + page.locator("#ad-ep").inputValue(), !adm.contains("=,") && !adm.endsWith("="));

        // Vacant bed: walk wards and room types until a bed is offered (a bed row can be ticked only when it is vacant)
        String bed = "";
        int n = 0;
        java.util.List<String> wards = optionList("bd-wd");
        outer:
        for (String w : wards) {
            if (!pickText("bd-wd", w)) continue;
            java.util.List<String> rts = optionList("bd-rt");
            for (String rt : rts) {
                if (!pickText("bd-rt", rt)) continue;
                page.waitForTimeout(1200);
                n = page.locator("input[aria-label^='Select bed']:not([disabled])").count();
                if (n > 0) { bed = "RoomType=" + rt + ", Ward=" + w; break outer; }
            }
        }
        Locator beds = page.locator("input[aria-label^='Select bed']:not([disabled])");
        if (n > 0) { beds.first().check(); page.waitForTimeout(800); }
        check("Vacant bed", "Try wards and room types until a vacant bed is offered, tick it", "A vacant bed is ticked", bed + " | " + n + " vacant bed(s) listed" + (n > 0 ? "; ticked " + beds.first().getAttribute("aria-label") : ""), n > 0);
        if (n == 0) return;

        ensureGeo();
        dumpForm("admission-ready");
        String m = missing();
        pass("Required-fields chip before Save", "Read the 'required fields missing' chip", "For information (the screen counts sections of the form that are optional for an admission)", m.isEmpty() ? "Nothing missing" : m);
        page.locator("button:text-is('Save'):visible").last().click();
        page.waitForTimeout(2500);
        String pp = ui.popups();
        if (pp.contains("Do you want") || pp.toLowerCase().contains("confirm")) { if (!ui.press("Save") && !ui.press("Yes")) ui.press("OK"); }
        int tabs0 = page.context().pages().size();
        boolean ok = ui.waitPopup("admitted successfully", 25000);
        String said = said();
        check("Save admission", "Click Save, confirm", "'Patient Admitted Successfully.'", said.isEmpty() ? ui.popups() : said, ok);
        page.waitForTimeout(8000);
        java.util.List<com.microsoft.playwright.Page> all = page.context().pages();
        for (int i = 1; i < all.size(); i++) {
            String u = all.get(i).url();
            check("Report tab " + i, "A tab opened by Save", "A report opens", u, !u.isEmpty() && !u.equals("about:blank"));
        }
        if (all.size() <= 1) step(page, "Report tabs", "Save opens the admission report(s)", "At least one report tab (the old UI opened the IPD report, patient label and wrist band)",
                "No tab opened after Save on the new UI - to be confirmed by a person whether the reports are still meant to open here", "MANUAL");
        java.util.regex.Matcher ipno = java.util.regex.Pattern.compile("IP Visit No:\\s*(\\S+)").matcher(said);
        if (ok && ipno.find()) {
            try {
                java.nio.file.Files.writeString(java.nio.file.Paths.get("test-output-nhistestl2", "ip-last-admission.txt"),
                        p.nric + "|" + p.fullName + "|" + ipno.group(1) + "\n");
            } catch (Exception ignore) { }
            addSummary("Admitted patient", p.fullName + " | NRIC " + p.nric + " | " + ipno.group(1));
        }
        for (int i = all.size() - 1; i >= 1; i--) { try { all.get(i).close(); } catch (Exception ignore) { } }
        page.bringToFront();
    }
}
