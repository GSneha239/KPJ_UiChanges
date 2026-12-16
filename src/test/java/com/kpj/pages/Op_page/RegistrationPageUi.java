package com.kpj.pages.Op_page;

import com.kpj.pages.Op_page.RegistrationPage.PatientProfile;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.WaitForSelectorState;

import java.nio.file.Path;

/**
 * OP &gt; Registration on the redesigned nHIS UI (/opd/registration). Same flow as {@link RegistrationPage}
 * (the AngularJS screen), re-pointed at the new screen's element ids.
 */
public class RegistrationPageUi {

    private final Page page;

    public RegistrationPageUi(Page page) { this.page = page; }

    public void login(String base, String user, String pass) {
        page.navigate(base + "/login");
        page.getByPlaceholder("Enter your login name").fill(user);
        page.getByPlaceholder("Case-sensitive").fill(pass);
        page.locator("button[type=submit]").click();
        page.waitForURL(u -> !u.contains("/login"), new Page.WaitForURLOptions().setTimeout(60000));
    }

    public void open() {
        page.locator("button:has-text('OP')").filter(new Locator.FilterOptions().setHasText("OP")).first().click();
        page.locator("a[href='/opd/registration']").first().click();
        page.locator("#rg-first").waitFor(new Locator.WaitForOptions().setTimeout(60000));
        waitOptions("rg-nat");
        page.waitForTimeout(3000);
        clearForm();
    }

    /** The app brings back the user's last patient (even across sessions), which would turn a new registration into a second visit for that patient. */
    public void clearForm() {
        if (value("rg-first").isEmpty() && value("rg-key").isEmpty()) return;
        page.locator("button[aria-label='Clear the form'], button:text-is('Clear')").filter(new Locator.FilterOptions().setHasText("Clear")).last().click();
        page.waitForTimeout(1500);
        if (dialog().count() > 0 && dialog().locator("button:text-is('Yes')").count() > 0) dialog().locator("button:text-is('Yes')").click();
        page.waitForTimeout(1500);
        if (!value("rg-first").isEmpty()) throw new IllegalStateException("The form still holds the previous patient after Clear");
    }

    // ---- helpers ----------------------------------------------------------
    private void waitOptions(String id) {
        page.waitForFunction("id => { const s=document.getElementById(id); return s && s.options.length > 1; }", id,
                new Page.WaitForFunctionOptions().setTimeout(30000));
    }

    private void type(String id, String value) {
        Locator f = page.locator("#" + id);
        f.fill(value);
        f.press("Tab");
    }

    /** Selects the option with this exact (trimmed) text. */
    private void select(String id, String label) {
        waitOptions(id);
        Object value = page.evaluate("([id,l]) => { const o=[...document.getElementById(id).options].find(o=>o.text.trim().toLowerCase()===l.toLowerCase()); return o ? o.value : null; }",
                new Object[]{id, label});
        if (value == null) throw new IllegalStateException("No option '" + label + "' in #" + id + ": " + optionTexts(id));
        page.locator("#" + id).selectOption(value.toString());
    }

    private String optionTexts(String id) {
        return String.valueOf(page.evaluate("id => [...document.getElementById(id).options].slice(0,30).map(o=>o.text.trim()).join(' | ')", id));
    }

    /** Keeps the current choice if there is one, else picks the first real option. Returns the chosen text. */
    private String pickFirst(String id) {
        String current = selected(id);
        if (!current.isEmpty()) return current;
        try {
            waitOptions(id);
        } catch (Exception e) {
            return "";
        }
        page.locator("#" + id).selectOption(new com.microsoft.playwright.options.SelectOption().setIndex(1));
        page.waitForTimeout(800);
        return selected(id);
    }

    public String selected(String id) {
        return String.valueOf(page.evaluate("id => { const s=document.getElementById(id); const t=s&&s.selectedOptions[0] ? s.selectedOptions[0].text.trim() : '';"
                + " return /^(-+ ?select ?-+|-select-)?$/i.test(t) ? '' : t; }", id));
    }

    public String value(String id) { return page.locator("#" + id).inputValue(); }

    public void scrollTo(String headingId) {
        page.evaluate("id => document.getElementById(id)?.scrollIntoView({block:'start'})", headingId);
        page.waitForTimeout(500);
    }

    // ---- sections ---------------------------------------------------------
    public void fillPatientInformation(PatientProfile p, Path photo) {
        select("rg-idt", "MyKad / Old IC");
        select("rg-nat", "Malaysia");
        select(titleId(), p.prefix.equals("Ms.") ? "Miss" : p.prefix.replace(".", ""));
        type("rg-first", p.fullName);
        type("rg-nric", p.nric);
        page.waitForTimeout(800);
        if (page.locator("#rg-gen").isEnabled()) select("rg-gen", p.gender);
        if (page.locator("#rg-dob").isEditable()) type("rg-dob", p.dob);
        select("rg-rel", p.religion);
        select("rg-race", p.race);
        select("rg-mar", p.marital.equals("Divorced") ? "Divorce" : p.marital);
        type("rg-tin", p.tin);
        select("rg-bg", p.blood + " Positive");
        select("rg-inc", p.income);
        if (photo != null) page.locator("#rp-photo").setInputFiles(photo);
        page.waitForTimeout(800);
    }

    /** The patient Title dropdown has no id on the new screen - tag it once and use that. */
    private String titleId() {
        page.evaluate("() => { const s=[...document.querySelectorAll('select')].find(s=>!s.id && [...s.options].some(o=>o.text.trim()==='Baby Of')); if(s) s.id='auto-title'; }");
        return "auto-title";
    }

    public boolean passportEnabled() { return page.locator("#rg-pp").isEnabled(); }

    public void fillCorrespondence(PatientProfile p) {
        type("ra-a1", p.houseNo + ", " + p.street);
        select("ra-cty", "Malaysia");
        type("ra-pin", p.postcode);
        page.waitForTimeout(1500);
        if (selected("ra-st").isEmpty()) select("ra-st", firstState("ra-st"));
        pickFirst("ra-city");
        if (!value("ra-pin").equals(p.postcode)) type("ra-pin", p.postcode);
        type("rg-mob", p.mobile);
        type("rg-phone", p.phone);
        type("rg-mail", p.email);
    }

    private String firstState(String id) {
        waitOptions(id);
        return String.valueOf(page.evaluate("id => { const o=[...document.getElementById(id).options]; const k=o.find(o=>/kuala lumpur/i.test(o.text))||o[1]; return k.text.trim(); }", id));
    }

    public void fillOtherDetails() {
        if (selected("rg-race2").isEmpty()) pickFirst("rg-race2");
        select("rg-lang", "English");
        type("rg-emp", "Test Employer");
    }

    public boolean addNextOfKin(PatientProfile p) {
        page.evaluate("() => { const s=[...document.querySelectorAll('select')].find(s=>s.getAttribute('aria-label')==='NOK title (mandatory)'); if(s) s.id='auto-kin-title'; }");
        select("auto-kin-title", p.kinTitle.replace(".", ""));
        type("rk-name", p.kinName);
        select("rk-nat", "Malaysia");
        type("rk-nric", p.kinNric);
        select("rk-rel", p.kinTitle.startsWith("Mrs") ? "Cousin" : "Brother");
        pickFirst("rk-occ");
        type("rk-mob", p.kinMobile);
        type("rk-mail", p.kinEmail);
        type("rk-tin", p.tin);
        page.getByLabel("Same As Patient Address").evaluate("e => { if (!e.checked) e.click(); }");
        page.waitForTimeout(1000);
        if (value("rk-a1").isEmpty()) type("rk-a1", p.houseNo + ", " + p.street);
        if (selected("rk-st").isEmpty()) select("rk-st", firstState("rk-st"));
        pickFirst("rk-city");
        kinSection().locator("button:text-is('Add')").click();
        page.waitForTimeout(1500);
        return kinGrid().contains(p.kinName.toLowerCase());
    }

    private Locator kinSection() { return page.locator("section:has(#reg-kin-h)"); }

    public String kinGrid() {
        return String.join(" ", kinSection().locator("table tbody tr").allInnerTexts()).toLowerCase();
    }

    /** Header to value of the first NOK grid row. */
    public String kinRowByHeader() {
        return String.valueOf(page.evaluate("() => { const t=document.getElementById('reg-kin-h').closest('section').querySelector('table'); if(!t) return 'no grid';"
                + " const h=[...t.querySelectorAll('thead th')].map(x=>x.innerText.trim()); const r=t.querySelector('tbody tr'); if(!r) return 'no row';"
                + " return [...r.children].map((c,i)=>[h[i],c.innerText.trim()]).filter(x=>x[1]).map(x=>x.join('=')).join('; '); }"));
    }

    public String payorText() { return page.locator("section:has(#reg-payor-h)").innerText().replaceAll("\\s+", " "); }

    /** Picks department, then doctor and visit type; tries further departments until one has a doctor and a visit type. */
    public String fillVisitInformation() {
        select("rv-enc", "Outpatient");
        pickFirst("rv-cc");
        int departments = ((Number) page.evaluate("() => document.getElementById('rv-dept').options.length")).intValue();
        for (int i = 1; i < Math.min(departments, 12); i++) {
            page.locator("#rv-dept").selectOption(new com.microsoft.playwright.options.SelectOption().setIndex(i));
            page.waitForTimeout(1500);
            pickFirst("rv-sd");
            pickFirst("rv-doc");
            pickFirst("rv-vt");
            if (!selected("rv-doc").isEmpty() && !selected("rv-vt").isEmpty()) break;
        }
        pickFirst("rv-ps");
        type("rv-tok", String.valueOf(100 + (int) (Math.random() * 900)));
        return "Department=" + selected("rv-dept") + ", Sub Dept=" + selected("rv-sd") + ", Doctor=" + selected("rv-doc")
                + ", Visit Type=" + selected("rv-vt") + ", Admission Source=" + selected("rv-ps") + ", Queue=" + value("rv-tok");
    }

    // ---- save -------------------------------------------------------------
    /** Text of the screen's "N required fields missing" chip, or "" when nothing is missing. */
    public String missingFields() {
        Locator chip = page.locator("button:has-text('required field')").filter(new Locator.FilterOptions().setHasText("missing"));
        if (chip.count() == 0 || !chip.first().isVisible()) return "";
        Object empty = page.evaluate("() => [...document.querySelectorAll('main input, main select, main textarea')].filter(e=>e.getClientRects().length && !e.disabled)"
                + ".filter(e=>{ const l=(e.labels&&e.labels[0]?e.labels[0].textContent:'')+(e.getAttribute('aria-label')||''); return (l.includes('*')||/mandatory/.test(l)||e.required||e.getAttribute('aria-required')==='true') && (!e.value || /^0: null$/.test(e.value) || /select/i.test(e.selectedOptions?.[0]?.text||'')); })"
                + ".map(e=>e.id||e.getAttribute('aria-label')).join(', ')");
        return chip.first().innerText().trim() + " (" + empty + ")";
    }

    public void clickSave() {
        page.locator("button:text-is('Save'), button:has-text('Save')").last().click();
        page.waitForTimeout(2000);
    }

    /** Presses "Save" in the "Do you want to Save?" confirmation. */
    public boolean confirmSave() {
        if (!popups().contains("Do you want to Save")) return false;
        dialog().locator("button:text-is('Save')").click();
        return true;
    }

    /** Visible dialogs and toasts, for the report and for finding the next button. */
    public String popups() {
        return String.valueOf(page.evaluate("() => [...document.querySelectorAll('[role=dialog],[role=alertdialog],dialog[open],[role=alert],[role=status],[class*=toast]')]"
                + ".filter(e=>e.getClientRects().length).map(e=>e.innerText.replace(/\\s+/g,' ').trim()).filter(Boolean).map(t=>t.slice(0,300)).join(' || ')"));
    }

    public Locator dialog() { return page.locator("[role=dialog]:visible, [role=alertdialog]:visible, dialog[open]").last(); }

    public boolean waitDialog(int ms) {
        try {
            dialog().waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE).setTimeout(ms));
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
