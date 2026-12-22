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
        // Fail fast with the login page's own message (e.g. "Incorrect username and/or password") instead of a 60 s URL timeout.
        long end = System.currentTimeMillis() + 60000;
        while (System.currentTimeMillis() < end) {
            if (!page.url().contains("/login")) return;
            Locator err = page.getByText("Incorrect username");
            if (err.count() > 0 && err.first().isVisible()) {
                throw new IllegalStateException("Login rejected by the application: " + err.first().innerText().trim());
            }
            page.waitForTimeout(500);
        }
        throw new IllegalStateException("Login did not leave /login within 60 s (still on " + page.url() + ")");
    }

    public void open() { open("OP", "/opd/registration"); }

    /**
     * Opens the same registration form from another side-menu group, e.g. Telemedicine > "OPD Registration"
     * ({@code open("Telemedicine", "/telemedicine/registration")}) - the form ids (rg-*, ra-*, rk-*, rv-*) are the same.
     */
    public void open(String menuGroup, String href) {
        page.locator("button:has-text('" + menuGroup + "')").filter(new Locator.FilterOptions().setHasText(menuGroup)).first().click();
        page.locator("a[href='" + href + "']").first().click();
        page.locator("#rg-first").waitFor(new Locator.WaitForOptions().setTimeout(60000));
        waitOptions("rg-nat");
        page.waitForTimeout(3000);
        clearForm();
    }

    /** The app brings back the user's last patient (even across sessions), which would turn a new registration into a second visit for that patient. */
    public void clearForm() {
        if (value("rg-first").isEmpty() && value("rg-key").isEmpty() && value("rg-nric").isEmpty()) return;
        page.locator("button[aria-label='Clear the form'], button:text-is('Clear')").filter(new Locator.FilterOptions().setHasText("Clear")).last().click();
        page.waitForTimeout(1500);
        if (dialog().count() > 0 && dialog().locator("button:text-is('Yes')").count() > 0) dialog().locator("button:text-is('Yes')").click();
        page.waitForTimeout(1500);
        if (!value("rg-first").isEmpty()) throw new IllegalStateException("The form still holds the previous patient after Clear");
    }

    // ---- helpers ----------------------------------------------------------
    private void waitOptions(String id) {
        try {
            page.waitForFunction("id => { const s=document.getElementById(id); return s && s.options.length > 1; }", id,
                    new Page.WaitForFunctionOptions().setTimeout(30000));
        } catch (RuntimeException e) {
            Object state = page.evaluate("id => { const s=document.getElementById(id); return s ? ('found, ' + s.options.length + ' option(s)') : 'NOT FOUND'; }", id);
            throw new IllegalStateException("Dropdown #" + id + " never got its options (" + state + ")", e);
        }
    }

    /** A field can be disabled for a moment while the screen reacts to the previous choice (e.g. NRIC after the ID type): wait before calling it locked. */
    private boolean enabledSoon(String id) {
        // A disabled field that already HOLDS a value was prefilled and locked (Appointment List): do not wait for it.
        // A disabled EMPTY field is only not ready yet (it opens after the screen finishes its lookups): wait for it as before.
        Object holds = page.evaluate("id => { const e=document.getElementById(id); return !!e && e.disabled && !!(e.value||'').trim(); }", id);
        if (Boolean.TRUE.equals(holds)) return false;
        try {
            page.waitForFunction("id => { const e=document.getElementById(id); return !!e && !e.disabled; }", id,
                    new Page.WaitForFunctionOptions().setTimeout(30000));
            return true;
        } catch (RuntimeException e) {
            return false;
        }
    }

    private void type(String id, String value) {
        Locator f = page.locator("#" + id);
        // Opened from the Appointment List the patient's name / NRIC are prefilled and LOCKED: keep what the appointment gave.
        if (!enabledSoon(id)) { System.out.println("RegistrationPageUi: #" + id + " is locked (prefilled from the appointment) - left as it is"); return; }
        f.fill(value);
        f.press("Tab");
    }

    /** Selects the option with this exact (trimmed) text; IP Admission lists countries as "Malaysia (MYS)", so a trailing "(code)" is ignored as a second try. */
    private void select(String id, String label) {
        if (!enabledSoon(id)) { System.out.println("RegistrationPageUi: #" + id + " is locked - left as it is"); return; }
        waitOptions(id);
        // Exact text first; else "<label> (CODE)" - e.g. the Nationality list shows "Malaysia (MYS)" on nhistestl2.
        Object value = page.evaluate("([id,l]) => { const lo=l.toLowerCase(); const all=[...document.getElementById(id).options];"
                        + " const o=all.find(o=>o.text.trim().toLowerCase()===lo) || all.find(o=>o.text.trim().toLowerCase().startsWith(lo+' ('))"
                        + " || all.find(o=>o.value && o.text.trim().toLowerCase().startsWith(lo)); return o ? o.value : null; }",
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
            // Short wait: a dependent list (e.g. City) can legitimately be empty when the environment has no master data for it.
            page.waitForFunction("id => { const s=document.getElementById(id); return s && s.options.length > 1; }", id,
                    new Page.WaitForFunctionOptions().setTimeout(6000));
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
        // NRIC FIRST: once an ID type is chosen the screen locks the NRIC box, and choosing the ID type also resets the Nationality.
        // Typing the NRIC with the ID type still empty fills Date of Birth and Gender by itself; the values stay when the type is chosen afterwards.
        type("rg-nric", p.nric);
        page.waitForTimeout(1500);
        // The ID type list differs between the screens ("MyKad / Old IC" on one, "Malaysia Identity Card" / "Old IC" on the registration opened from the list).
        selectAny("rg-idt", "MyKad / Old IC", "Malaysia Identity Card", "Old IC");
        page.waitForTimeout(800);
        // With an ID type chosen the screen also requires "Other Identification No." (Save says "ReferenceNo, Other Identification No."): the same number.
        if (page.locator("#rg-oid").count() > 0 && value("rg-oid").isEmpty()) type("rg-oid", p.nric);
        select("rg-nat", "Malaysia");    // after the ID type, which resets it
        selectTitle(titleId(), p.prefix);
        type("rg-first", p.fullName);
        page.waitForTimeout(800);
        if (page.locator("#rg-gen").isEnabled()) select("rg-gen", p.gender);
        // Date of Birth is derived from the MyKad NRIC; dates are never typed, so nothing is entered here.
        select("rg-rel", p.religion);
        select("rg-race", p.race);
        select("rg-mar", p.marital.equals("Divorced") ? "Divorce" : p.marital);
        type("rg-tin", p.tin);
        select("rg-bg", p.blood + " Positive");
        select("rg-inc", p.income);
        if (photo != null) page.locator("#rp-photo").setInputFiles(photo);
        page.waitForTimeout(800);
    }

    /** Selects the first of the wanted options that this dropdown has; fails with the last error when none exists. */
    private void selectAny(String id, String... wanted) {
        RuntimeException last = null;
        for (String w : wanted) {
            try { select(id, w); return; } catch (RuntimeException e) { last = e; }
        }
        throw last != null ? last : new IllegalStateException("No option wanted for #" + id);
    }

    /** The patient Title dropdown has no id on the new screen - find it by its aria-label ("Title"), tag it once and use that. */
    private String titleId() {
        Object id = page.evaluate("() => { const s=document.querySelector(\"select[aria-label='Title']\"); if(!s) return 'auto-title'; if(!s.id) s.id='auto-title'; return s.id; }");
        return String.valueOf(id);
    }

    /**
     * Picks the Title for a prefix from what this environment's master data offers. The list differs between environments
     * ("Mr" / "Mister" / "Encik", "Miss" / "Miss (MS)" ...), so each prefix has candidates; else the first real title is taken.
     */
    private void selectTitle(String id, String prefix) {
        String[] want = prefix.startsWith("Ms") || prefix.startsWith("Miss") ? new String[]{"Miss", "Miss (MS)", "Ms", "Cik", "Madam"}
                : prefix.startsWith("Mrs") ? new String[]{"Mrs", "Puan", "Madam"}
                : new String[]{"Mr", "Mister", "Encik", "Tuan"};
        waitOptions(id);
        Object v = page.evaluate("([id,w]) => { const all=[...document.getElementById(id).options]; for (const l of w) { const o=all.find(o=>o.text.trim().toLowerCase()===l.toLowerCase()); if (o) return o.value; }"
                + " const o=all.find(o=>o.value && !/^(title|-+\\s*select)/i.test(o.text.trim())); return o ? o.value : null; }", new Object[]{id, want});
        if (v == null) throw new IllegalStateException("No usable title in #" + id + ": " + optionTexts(id));
        page.locator("#" + id).selectOption(v.toString());
    }

    public boolean passportEnabled() { return page.locator("#rg-pp").isEnabled(); }

    public void fillCorrespondence(PatientProfile p) {
        type("ra-a1", p.houseNo + ", " + p.street);
        // On nhistestl2 typing the postcode RESETS Country/State/City, so the postcode goes in first, then Country -> State -> City.
        type("ra-pin", p.postcode);
        page.waitForTimeout(1500);
        select("ra-cty", "Malaysia");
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
        selectTitle("auto-kin-title", p.kinTitle);
        type("rk-name", p.kinName);
        select("rk-nat", "Malaysia");
        // The NOK ID box is #rk-nric on some builds; on others only #rk-pp ("Passport No. *") is present - fill whichever exists.
        page.waitForTimeout(500);
        type(page.locator("#rk-nric").count() > 0 ? "rk-nric" : "rk-pp", p.kinNric);
        select("rk-rel", p.kinTitle.startsWith("Mrs") ? "Cousin" : "Brother");
        pickFirst("rk-occ");
        type("rk-mob", p.kinMobile);
        type("rk-mail", p.kinEmail);
        type("rk-tin", p.tin);
        // The kin's own address (not "Same As Patient Address", which locks the dropdowns): city code CT0001 = Ajil, Dki Jakarta, Indonesia (ID).
        // Choosing the City fills the postcode by itself. Country first, then State, then City: each list follows the one before.
        page.getByLabel("Same As Patient Address").evaluate("e => { if (e.checked) e.click(); }");
        page.waitForTimeout(1000);
        if (value("rk-a1").isEmpty()) type("rk-a1", p.houseNo + ", " + p.street);
        select("rk-cty", "Indonesia");
        page.waitForTimeout(1500);
        select("rk-st", "Dki Jakarta");
        page.waitForTimeout(1500);
        select("rk-city", "Ajil");
        page.waitForTimeout(800);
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
        // Admission Source: "External" (the old script's Patient Source); the first list entry here is "CAMP/Loyalty", which is a campaign, not a normal source.
        try { if (selected("rv-ps").isEmpty() || !selected("rv-ps").equalsIgnoreCase("External")) select("rv-ps", "External"); }
        catch (Exception e) { pickFirst("rv-ps"); }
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

    // ---- extra controls on the redesigned screen (not part of the Save path) -----------------------------------
    /** Top "Search patient" box: pick MRN No. / NRIC, type the key, press Search patient. Returns the popup / toast text. */
    public String searchPatient(String by, String key) {
        page.locator("[role=radio]:text-is('" + by + "')").first().click();
        page.locator("#rg-key").fill(key);
        page.locator("button[aria-label='Search patient']").click();
        // The screen header ("New patient - Not registered yet") is always in popups(); the real answer is a toast that shows
        // for about 2 seconds, so wait for it (or for a patient to load) instead of taking the first non-empty text.
        String t = "";
        for (int i = 0; i < 20; i++) {
            page.waitForTimeout(400);
            t = popups();
            if (t.toLowerCase().contains("not found") || t.toLowerCase().contains("valid") || !value("rg-first").isEmpty()) break;
        }
        return t;
    }

    /** Closes any warning / info dialog that is still open (OK, Close or No), so its mask does not block the next click. */
    public void dismissPopups() {
        for (int i = 0; i < 4; i++) {
            Locator d = page.locator("[role=dialog]:visible, [role=alertdialog]:visible, dialog[open]");
            if (d.count() == 0) return;
            Locator ok = d.last().locator("button:text-is('OK'), button:text-is('Close'), button:text-is('No')").first();
            if (ok.count() == 0) page.keyboard().press("Escape"); else ok.click();
            page.waitForTimeout(700);
        }
    }

    public void clearSearchKey() {
        page.locator("#rg-key").fill("");
        page.waitForTimeout(500);
    }

    /** Provisional Diagnosis picker (ICD-10): open, search, tick the 2nd result, OK. Returns what the ICD-10 box holds afterwards. */
    public String searchDiagnosis(String query) {
        page.locator("button[aria-label='Search ICD-10 diagnosis']").first().click();
        Locator d = dialog();
        d.waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE).setTimeout(15000));
        d.locator("#dg-q").fill(query);
        d.locator("button:text-is('Search')").click();
        // The popup lists some diagnoses before the search answers; wait for rows that match the query, else a tick on the old list is lost on re-render.
        page.waitForFunction("q => [...document.querySelectorAll('[role=dialog] input[aria-label^=\"Select\"]')].some(c => c.getAttribute('aria-label').toLowerCase().includes(q.toLowerCase()))",
                query, new Page.WaitForFunctionOptions().setTimeout(15000));
        page.waitForTimeout(800);
        Locator hits = d.locator("input[aria-label^='Select'][aria-label*='" + query + "' i]");
        hits.nth(hits.count() > 1 ? 1 : 0).evaluate("e => e.click()");   // nth(0) is the group heading, nth(1) the first real diagnosis
        page.waitForTimeout(500);
        d.locator("button:text-is('OK')").click();
        for (int i = 0; i < 10 && value("rv-icd10").trim().isEmpty(); i++) page.waitForTimeout(500);
        return value("rv-icd10").trim();
    }

    private int serviceCount() {
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("(\\d+) service\\(s\\)")
                .matcher(page.locator("section:has(#rv-bill-h)").innerText());
        return m.find() ? Integer.parseInt(m.group(1)) : -1;
    }

    /** Visit Bill Details: search a service, pick a suggestion (BJ015 when present, else the first), press Add. Returns {code, before, after}. */
    public Object[] addService(String query) {
        int before = serviceCount();
        page.locator("#ss-name").fill(query);
        Locator all = page.locator("ul[role=listbox] li[role=option]");
        all.first().waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE).setTimeout(15000));
        Locator pref = all.filter(new Locator.FilterOptions().setHasText("BJ015 - "));
        Locator opt = pref.count() > 0 ? pref.first() : all.first();
        String code = opt.innerText().trim().split("\\s+")[0];
        opt.click();
        page.waitForTimeout(1000);
        page.locator("section:has(#rv-bill-h) button:text-is('Add')").click();
        page.waitForTimeout(2000);
        return new Object[]{code, before, serviceCount()};
    }

    /** Deletes the grid row of this service code; returns the service count afterwards. */
    public int deleteService(String code) {
        page.locator("section:has(#rv-bill-h) tr:has-text('" + code + "') button[aria-label='Delete service']").last().click();
        page.waitForTimeout(1500);
        return serviceCount();
    }

    /** Opens the popup behind a button (by aria-label or text), returns its text and closes it with Close / Cancel. Nothing is saved. */
    public String peekPopup(String button) {
        Locator b = page.locator("button[aria-label='" + button + "'], button:text-is('" + button + "')").first();
        b.scrollIntoViewIfNeeded();
        b.click();
        Locator d = dialog();
        try {
            d.waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE).setTimeout(10000));
        } catch (Exception e) {
            return "";
        }
        String text = d.innerText().replaceAll("\\s+", " ").trim();
        Locator close = d.locator("button:text-is('Close'), button:text-is('Cancel'), button[aria-label='Close']").first();
        if (close.count() > 0) close.click(); else page.keyboard().press("Escape");
        page.waitForTimeout(800);
        return text;
    }

    /** Whether the button (by aria-label) is enabled. */
    public boolean buttonEnabled(String ariaLabel) {
        // some buttons carry the name only as their text (Future Orders has no aria-label), so match either; a missing button counts as not enabled
        Locator b = page.locator("button[aria-label='" + ariaLabel + "'], button:text-is('" + ariaLabel + "')").first();
        return b.count() > 0 && b.isEnabled(new Locator.IsEnabledOptions().setTimeout(5000));
    }

    /** "Registration mode and payment": Cash / Credit radio. Returns "Cash=true" style state of the clicked radio. */
    public String paymentMode(String label) {
        Locator r = page.locator("[role=radio]:text-is('" + label + "')").last();
        r.click();
        page.waitForTimeout(800);
        return label + "=" + r.getAttribute("aria-checked");
    }
}
