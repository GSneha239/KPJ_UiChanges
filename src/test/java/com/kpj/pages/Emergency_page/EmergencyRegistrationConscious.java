package com.kpj.pages.Emergency_page;

import com.kpj.pages.BasePage;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.SelectOption;

/**
 * Emergency &gt; <b>Emergency Registration (Conscious)</b>.
 *
 * <p>Rewritten against the redesigned nHIS UI (confirmed live on nhistestl2.sancyberhad.com, Dec 2026):
 * the screen is now plain Angular (Ivy) with stable field {@code id}s, not AngularJS {@code ng-model} —
 * it no longer shares the old UI's {@code RegistrationPage} implementation at all ({@code window.angular}
 * does not exist here). A conscious patient must give full identification, so this form has roughly 24
 * required fields (vs. Unconscious's ~8) — Patient Information, Address, Visit Information, and a
 * Cash/Credit payment-mode choice.</p>
 */
public class EmergencyRegistrationConscious extends BasePage {

    public EmergencyRegistrationConscious(Page page) { super(page); }

    /** The real URL path this screen now lives at in the redesigned UI (confirmed live, Dec 2026). */
    public static final String PATH = "/emergency/registration-conscious";

    /**
     * Open the sidebar drawer, expand <b>Emergency</b> and click <b>Emergency Registration Conscious</b>
     * (href {@code /emergency/registration-conscious}).
     */
    public boolean navigateViaMenu() {
        try {
            if (page.locator("input[placeholder='Search menu']").count() == 0) {
                page.locator("button[aria-label='Toggle menu']").first().click(new Locator.ClickOptions().setTimeout(10000));
            }
        } catch (Exception e) { System.out.println("EmergencyRegistrationConscious.nav: could not open the menu drawer - " + e.getMessage()); }
        waitForAngular(400);
        try {
            if (page.locator("a[href='" + PATH + "']").count() == 0) {
                page.locator("button:has-text('Emergency')").first().click(new Locator.ClickOptions().setTimeout(10000));
            }
        } catch (Exception e) { System.out.println("EmergencyRegistrationConscious.nav: could not expand the Emergency group - " + e.getMessage()); }
        waitForAngular(400);
        try {
            page.locator("a[href='" + PATH + "']").first().click(new Locator.ClickOptions().setTimeout(10000));
        } catch (Exception e) {
            System.out.println("EmergencyRegistrationConscious.nav: link not found - " + e.getMessage());
            return false;
        }
        try { page.waitForURL(u -> u.contains(PATH), new Page.WaitForURLOptions().setTimeout(20000)); }
        catch (Exception ignore) { System.out.println("EmergencyRegistrationConscious.nav: form not ready in time"); }
        waitForAngular(800);
        return onScreen();
    }

    /** On this screen: the URL path, so a bounce elsewhere cannot pass. */
    public boolean onScreen() {
        return page.url().contains(PATH);
    }

    // ---- registration -----------------------------------------------------

    /** Pick a {@code <select id=id>}'s first real (non-"Select") option via Playwright's native
     *  {@code selectOption()} (a raw JS value-poke gets silently reverted by Angular's own change
     *  detection, confirmed live) — returns the chosen label, or a marker string if missing/empty/already set. */
    private String pickFirstReal(String id) { return pickReal(id, null); }

    /**
     * Pick a dropdown's option by Playwright's native {@code selectOption()} — {@code preferred}, if it
     * exists among the real options, else the first real one. ALWAYS performs a genuine selectOption()
     * (never skipped just because a value looks already set): confirmed live that a cascading field
     * (e.g. Doctor/Visit Type after Department changes) can keep showing a stale previously-valid label
     * while the bound FormControl is no longer considered filled, so Save still rejects it as missing —
     * a real re-selection is the only way to make it commit.
     */
    private String pickReal(String id, String preferred) { return pickReal(id, preferred, null); }

    /** Like {@link #pickReal(String, String)}, but skips any option containing {@code excludeSubstring}
     *  (case-insensitive) when picking the fallback "first real" option - e.g. Visit Type's "Cross
     *  Consultation" entry, confirmed live to be rejected by Save with "Cross Consultation Visit Type Not
     *  Allowed For this Patient" for a patient with no prior/active encounter to consult against. */
    private String pickReal(String id, String preferred, String excludeSubstring) {
        Locator sel = page.locator("#" + id);
        if (sel.count() == 0) return "(no field)";
        java.util.List<String> labels = sel.locator("option").allTextContents();
        String chosen = null, firstReal = null;
        for (String l : labels) {
            String norm = l == null ? "" : l.trim();
            if (norm.isEmpty() || norm.equalsIgnoreCase("Select") || norm.matches("(?i)-*\\s*select\\s*-*")) continue;
            if (excludeSubstring != null && norm.toLowerCase().contains(excludeSubstring.toLowerCase())) continue;
            if (firstReal == null) firstReal = norm;
            if (preferred != null && norm.equalsIgnoreCase(preferred)) { chosen = norm; break; }
        }
        if (chosen == null) chosen = firstReal;
        if (chosen == null) return "(no options)";
        // Verify-and-retry: a cascading field can silently revert back to "--Select--" a moment after
        // selectOption() if a LATER field's change (e.g. Sub Dept) triggers its own async master-data
        // reload - confirmed live (Doctor/Visit Type reported missing by Save despite being "selected"
        // moments earlier). Re-check the committed value and retry a few times before giving up.
        for (int attempt = 0; attempt < 4; attempt++) {
            try {
                sel.selectOption(new SelectOption().setLabel(chosen));
            } catch (Exception e) {
                return chosen + " (selectOption failed - " + e.getMessage().split("\n")[0] + ")";
            }
            page.waitForTimeout(400);
            String nowText = sel.locator("option:checked").textContent();
            if (nowText != null && !nowText.trim().isEmpty() && !nowText.trim().matches("(?i)-*\\s*select\\s*-*")) return chosen;
            page.waitForTimeout(600);
        }
        return chosen + " (reverted after selection - retried 4x)";
    }

    /** Fill a text/textarea {@code #id} only if it is currently empty. Returns the final value. */
    private String fillIfEmpty(String id, String value) {
        Locator f = page.locator("#" + id);
        if (f.count() == 0) return "(no field)";
        String current = f.inputValue();
        if (current != null && !current.trim().isEmpty()) return current + " (kept)";
        try { f.fill(value); } catch (Exception e) { return "(fill failed: " + e.getMessage().split("\n")[0] + ")"; }
        return value;
    }

    /** Wait until {@code <select id=id>} has at least one real (non-"Select") option — cascading lists
     *  (e.g. Doctor after Department, City/State after Country) populate asynchronously. */
    private void waitForRealOption(String id, int timeoutMs) {
        try {
            page.waitForFunction(
                    "(id) => { const e=document.getElementById(id); if(!e) return false;"
                            + " return [...e.options].some(o => { const t=(o.textContent||'').trim(); return o.value && t && !/^-*\\s*select\\s*-*$/i.test(t); }); }",
                    id, new Page.WaitForFunctionOptions().setTimeout(timeoutMs));
        } catch (Exception ignore) { System.out.println("waitForRealOption: #" + id + " had no options within " + timeoutMs + "ms"); }
    }

    /**
     * Fill the Emergency Registration (Conscious) form's required fields: Title, First Name, NRIC,
     * Nationality, Gender, DOB, Mobile (Patient Information); Address line + Country (Correspondence
     * Details); Encounter Type, Cash Counter, Location, Department, Doctor, Visit Type, Payor/Source
     * (Visit Information); a Cash/Credit payment-mode choice. Unique NRIC/mobile values are stamped per
     * run so repeat runs do not collide. Returns a summary for the report.
     */
    public String fillRequiredFields() {
        StringBuilder out = new StringBuilder();
        String ts = String.valueOf(System.currentTimeMillis()).substring(5);

        // Title select has no id - the first <select> after the Reg.type dropdown.
        try {
            Locator title = page.locator("#rg-type ~ select, select").nth(1);
            java.util.List<String> labels = title.locator("option").allTextContents();
            String chosen = labels.stream().map(String::trim)
                    .filter(l -> !l.isEmpty() && !l.matches("(?i)-*\\s*select\\s*-*") && !l.startsWith("Title"))
                    .findFirst().orElse(null);
            if (chosen != null) { title.selectOption(new SelectOption().setLabel(chosen)); out.append("Title=").append(chosen); }
            else out.append("Title=(no options)");
        } catch (Exception e) { out.append("Title=(failed: ").append(e.getMessage().split("\n")[0]).append(")"); }

        out.append(" | FirstName=").append(fillIfEmpty("rg-first", "AutoTest" + ts));
        // ID Type defaults to "Passport" on this build, which then requires Visa Details before Save - set
        // it to "MyKad / Old IC" (the standard Malaysian NRIC type) to match the NRIC number filled below.
        out.append(" | IdType=").append(pickReal("rg-idt", "MyKad / Old IC"));
        out.append(" | NRIC=").append(fillIfEmpty("rg-nric", "90010100" + ts.substring(0, Math.min(4, ts.length()))));
        out.append(" | Nationality=").append(pickReal("rg-nat", "Malaysia"));
        out.append(" | Gender=").append(pickFirstReal("rg-gen"));
        out.append(" | DOB=").append(fillIfEmpty("rg-dob", "01/01/1990"));
        out.append(" | Race=").append(pickFirstReal("rg-race"));
        // Mobile has its own separate country-code <select> (aria-label "Mobile country code") next to the
        // number field, same pattern confirmed live on NOK's Mobile - select "60" (Malaysia). For the number
        // itself: the OLD AngularJS build's proven 10-digit ("1" + 9 digits) format was tried here too and
        // failed deterministically on TWO separate runs (zero successes) on this rewritten app, while a
        // 9-digit number with a leading zero (matching the local "0XX-XXXXXXX" Malaysian mobile shape) has a
        // CONFIRMED real success on this exact app (MRN ED000459) - so that format, not the old app's, is
        // what's used here. Remaining intermittent rejections of this same format are a genuine backend
        // flake (saveAndGetMessage() retries once for exactly this), not a format problem.
        try {
            Locator mobCode = page.locator("select[aria-label='Mobile country code']");
            if (mobCode.count() > 0) mobCode.selectOption("60");
        } catch (Exception ignore) { /* no separate country-code select on this build */ }
        String patientMobileNo = ts.length() >= 9 ? ts.substring(ts.length() - 9) : ("0" + ts);
        out.append(" | Mobile=").append(fillIfEmpty("rg-mob", patientMobileNo));
        out.append(" | Email=").append(fillIfEmpty("rg-mail", "autotest" + ts + "@example.com"));
        out.append(" | Address=").append(fillIfEmpty("ra-a1", "123 Test Street"));
        // Prefer Malaysia - a country most likely to have a populated State list (confirmed live: the
        // first-real country, often a small/no-state country, left State with zero options to pick).
        out.append(" | AddrCountry=").append(pickReal("ra-cty", "Malaysia"));
        waitForRealOption("ra-st", 8000);
        out.append(" | AddrState=").append(pickFirstReal("ra-st"));
        out.append(" | Postcode=").append(fillIfEmpty("ra-pin", "50000"));

        // Prefer "Emergency" - this is an EMERGENCY registration, and confirmed live that Visit Type's
        // options stayed empty under the default Encounter Type ("DayCare"), so it must cascade from this.
        out.append(" | Encounter=").append(pickReal("rv-enc", "Emergency"));
        out.append(" | CashCounter=").append(pickFirstReal("rv-cc"));
        out.append(" | Location=").append(pickFirstReal("rv-loc"));
        out.append(" | Department=").append(pickFirstReal("rv-dept"));
        waitForRealOption("rv-sd", 10000);
        out.append(" | SubDept=").append(pickFirstReal("rv-sd"));
        waitForRealOption("rv-doc", 10000);
        out.append(" | Doctor=").append(pickFirstReal("rv-doc"));
        waitForRealOption("rv-vt", 8000);
        try {
            java.util.List<String> vtOpts = page.locator("#rv-vt").locator("option").allTextContents();
            System.out.println("Visit Type options available: " + vtOpts);
        } catch (Exception ignore) { }
        // Confirmed live: this screen's real Visit Type options are only "Elective", "New", and
        // "No Information" - "Cross Consultation" is NOT even one of them, yet Save still rejects "Elective"
        // with "Cross Consultation Visit Type Not Allowed For this Patient". The error message itself is
        // disconnected from this field - trying "New" next to see whether a different literal choice changes
        // the outcome, or whether (as strongly suspected) every option fails identically, confirming the
        // error has nothing to do with which Visit Type is picked.
        out.append(" | VisitType=").append(pickReal("rv-vt", "New", "Cross Consultation"));
        out.append(" | AdmissionSource=").append(pickFirstReal("rv-ps"));
        out.append(" | QueueNo=").append(fillIfEmpty("rv-tok", "Q" + ts));

        out.append(" | ").append(addNokGuarantor(ts));

        try {
            page.locator("button:has-text('Cash')").first().click(new Locator.ClickOptions().setTimeout(5000));
            out.append(" | PaymentMode=Cash");
        } catch (Exception e) { out.append(" | PaymentMode=(click failed: ").append(e.getMessage().split("\n")[0]).append(")"); }

        waitForAngular(500);
        return out.toString();
    }

    /**
     * Fill the NOK/Guarantor Details mini-form and click Add — the Save validation reported
     * "NOK/Guarantor Details" as a separate required section (confirmed live). Live investigation (via
     * the Claude Browser pane, clicking Add repeatedly and reading each resulting toast) found this
     * mini-form actually requires its OWN Title, Passport No. (it has no NRIC field at all) and a full
     * address, not just Name/Relationship/Mobile as first assumed.
     */
    private String addNokGuarantor(String ts) {
        StringBuilder out = new StringBuilder();
        // The Title select has no id, same as the patient's own Title field - the first <select> in this mini-form.
        try {
            Locator titleSel = page.locator("#rk-name").locator("xpath=ancestor::section[1]").locator("select").first();
            java.util.List<String> labels = titleSel.locator("option").allTextContents();
            String chosen = labels.stream().map(String::trim)
                    .filter(l -> !l.isEmpty() && !l.matches("(?i)-*\\s*select\\s*-*") && !l.startsWith("Title"))
                    .findFirst().orElse(null);
            if (chosen != null) { titleSel.selectOption(new SelectOption().setLabel(chosen)); out.append("NokTitle=").append(chosen); }
            else out.append("NokTitle=(no options)");
        } catch (Exception e) { out.append("NokTitle=(failed: ").append(e.getMessage().split("\n")[0]).append(")"); }

        out.append(" | NokName=").append(fillIfEmpty("rk-name", "Test Guarantor"));
        out.append(" | NokNationality=").append(pickReal("rk-nat", "Malaysia"));
        out.append(" | NokPassport=").append(fillIfEmpty("rk-pp", "A" + ts));
        out.append(" | NokRelationship=").append(pickFirstReal("rk-rel"));
        // Found live (inspecting the NOK section's full field list in the Claude Browser pane) alongside
        // Relationship: "rk-rec" and "rk-occ" are two more selects defaulting to "0: null" (unfilled),
        // candidates for 2 of the "3 required fields missing" the NOK tab's own badge still reported after
        // only Title/Name/Passport/Relationship/Mobile/Address/Country/State/Postcode/City were set.
        out.append(" | NokRec=").append(pickFirstReal("rk-rec"));
        out.append(" | NokOcc=").append(pickFirstReal("rk-occ"));
        // NOK Mobile has its own separate country-code <select> (aria-label "NOK mobile country code") next
        // to the number field - confirmed live that Save rejects this field when that code select is left
        // blank. Selecting "60" (Malaysia) matches the OLD AngularJS build's own proven fix
        // (setSelTxt("Registration.KinMobileCountryCode", "60")). For the number: the old build's 10-digit
        // ("1" + 9 digits) format was tried here too and failed deterministically on two separate runs (zero
        // successes) on this rewritten app, while a 9-digit number has a CONFIRMED real success on this exact
        // app (MRN ED000459) - so that format is kept. Remaining intermittent rejections of this same format
        // are a genuine backend flake (saveAndGetMessage() retries once for exactly this), not a format issue.
        try {
            Locator nokCode = page.locator("select[aria-label='NOK mobile country code']");
            if (nokCode.count() > 0) nokCode.selectOption("60");
        } catch (Exception ignore) { /* no separate country-code select on this build */ }
        String nokMobileNo = ts.length() >= 9 ? ts.substring(ts.length() - 9) : ("0" + ts);
        out.append(" | NokMobile=").append(fillIfEmpty("rk-mob", nokMobileNo));
        out.append(" | NokAddress=").append(fillIfEmpty("rk-a1", "456 Guarantor Street"));
        // Exact match "Malaysia" - "East Malaysia"/"West Malaysia" are separate entries that also match a
        // loose substring search, confirmed live.
        out.append(" | NokCountry=").append(pickReal("rk-cty", "Malaysia"));
        waitForRealOption("rk-st", 8000);
        out.append(" | NokState=").append(pickFirstReal("rk-st"));
        // Use a real, known-good postcode (81300, confirmed live via the postal/search API to resolve to
        // a real cityId=142) rather than a placeholder, and blur the field (fill() alone does not fire the
        // blur that triggers the lookup) so the City cascade gets a real chance to populate.
        try {
            Locator pinEl = page.locator("#rk-pin");
            pinEl.fill("81300");
            pinEl.press("Tab");
            out.append(" | NokPostcode=81300");
        } catch (Exception e) { out.append(" | NokPostcode=(fill failed: ").append(e.getMessage().split("\n")[0]).append(")"); }
        waitForAngular(1500);
        // City IS required. Its dropdown is confirmed empty for every State/postcode combination tried
        // live (14+ State entries, a real postcode resolving to a real cityId via the postal/search API,
        // both this NOK address and the patient's own address) - a genuine frontend defect (the lookup
        // succeeds server-side but the City <select>'s options are never populated from it), not fillable
        // from the test side. Still attempted here in case a future build fixes it.
        waitForRealOption("rk-city", 6000);
        String nokCity = pickFirstReal("rk-city");
        out.append(" | NokCity=").append(nokCity);
        if (nokCity.contains("(no options)")) {
            com.kpj.core.Reasons.add("the NOK/Guarantor City dropdown has NO options for any state/postcode "
                    + "combination in this environment (confirmed across 14+ states and a real postcode that "
                    + "resolves to a real cityId via the postal/search API), so it cannot be selected - this "
                    + "blocks completing a NOK/Guarantor entry, which Save requires. This is a frontend defect: "
                    + "the lookup API works, but the City dropdown is never populated from its result.");
        }
        try {
            Locator nokCodeCheck = page.locator("select[aria-label='NOK mobile country code']");
            if (nokCodeCheck.count() > 0) {
                System.out.println("addNokGuarantor: NOK mobile country code immediately before Add = \""
                        + nokCodeCheck.inputValue() + "\" (mobile number field = \"" + page.locator("#rk-mob").inputValue() + "\")");
            }
        } catch (Exception ignore) { }
        try {
            page.locator("button:has-text('Add')").first().click(new Locator.ClickOptions().setTimeout(5000));
            out.append(" | NokAdd=clicked");
        } catch (Exception e) { out.append(" | NokAdd=(click failed: ").append(e.getMessage().split("\n")[0]).append(")"); }
        waitForAngular(400);
        return out.toString();
    }

    /** Returns the text of the "N required fields missing" button, or empty if none / Save is enabled. */
    public String missingFieldsIndicator() {
        try {
            Locator b = page.locator("button:has-text('required fields missing')");
            return b.count() > 0 ? b.first().textContent().trim() : "";
        } catch (Exception e) { return ""; }
    }

    /**
     * Use the app's own "N required fields missing" indicator as the source of truth for what still
     * needs filling, instead of relying solely on a hardcoded field order: click it (it jumps focus to
     * the first still-missing required field, confirmed live - not an expandable list), fill whatever
     * gets focused with a sensible value, and repeat. This catches anything {@link #fillRequiredFields()}
     * missed or got in the wrong order, and - just as importantly - distinguishes a real script gap from
     * a field that is genuinely unfillable (e.g. a cascading dropdown with zero options in this
     * environment, confirmed for NOK/Guarantor City): if the SAME field is focused twice in a row with no
     * drop in the missing count, that is a hard stop, not a bug to keep retrying.
     */
    public String fillUsingMissingFieldsButton(int maxIterations) {
        StringBuilder out = new StringBuilder();
        String lastFocusedId = null;
        int noProgress = 0;
        for (int i = 0; i < maxIterations; i++) {
            String indicator = missingFieldsIndicator();
            if (indicator.isEmpty()) { out.append("No missing-fields indicator present (0 missing, or Save already succeeded).\n"); break; }
            try {
                page.locator("button:has-text('required fields missing')").first().click(new Locator.ClickOptions().setTimeout(5000));
            } catch (Exception e) { out.append("Could not click the missing-fields indicator: ").append(e.getMessage().split("\n")[0]).append("\n"); break; }
            page.waitForTimeout(400);
            String focusedId = (String) page.evaluate("() => document.activeElement ? document.activeElement.id : ''");
            String focusedTag = (String) page.evaluate("() => document.activeElement ? document.activeElement.tagName : ''");
            if (focusedId == null || focusedId.isEmpty()) {
                out.append(indicator).append(" -> focused element has no id (tag=").append(focusedTag).append("); cannot auto-fill generically.\n");
                break;
            }
            if (focusedId.equals(lastFocusedId)) {
                noProgress++;
                if (noProgress >= 2) {
                    out.append(indicator).append(" -> '").append(focusedId).append("' focused again with no progress - genuinely unfillable here, stopping.\n");
                    break;
                }
            } else noProgress = 0;
            lastFocusedId = focusedId;
            String result = fillFocusedFieldGenerically(focusedId, focusedTag);
            out.append(indicator).append(" -> ").append(focusedId).append("=").append(result).append("\n");
        }
        return out.toString();
    }

    /** Best-effort generic fill for whatever field the missing-fields indicator just focused: known field
     *  ids get their established preferred value; anything else falls back to "first real option" for a
     *  select, or placeholder text for an input. */
    private String fillFocusedFieldGenerically(String id, String tag) {
        switch (id) {
            case "rg-idt": return pickReal(id, "MyKad / Old IC");
            case "ra-cty": { String r = pickReal(id, "Malaysia"); waitForRealOption("ra-st", 8000); return r; }
            case "rv-enc": return pickReal(id, "Emergency");
            case "rk-cty": { String r = pickReal(id, "Malaysia"); waitForRealOption("rk-st", 8000); return r; }
        }
        if ("SELECT".equals(tag)) return pickFirstReal(id);
        if ("INPUT".equals(tag)) {
            try {
                Locator el = page.locator("#" + id);
                String type = el.getAttribute("type");
                String existing = el.inputValue();
                if (existing != null && !existing.isEmpty()) return existing + " (already had a value)";
                String value = "date".equals(type) ? "01/01/1990" : "Auto" + System.currentTimeMillis() % 100000;
                el.fill(value);
                return value;
            } catch (Exception e) { return "(fill failed: " + e.getMessage().split("\n")[0] + ")"; }
        }
        return "(unhandled tag " + tag + ")";
    }

    /**
     * Click <b>Save</b> and return whatever message appears (a success toast, or a validation/error
     * message naming the missing field) so the test can judge the real outcome rather than assume.
     */
    /**
     * Click Save, retrying a few times if the server answers with "NOK Mobile number must be 9 or 10
     * digits" - confirmed live that this is an INTERMITTENT, not deterministic, rejection: the exact same
     * country-code ("60") + 9-digit number values, verified correct immediately before the NOK Add click,
     * were accepted outright in one run (MRN ED000459 assigned) and rejected with this same message in
     * another run with no change on the test's side - the same class of backend flakiness already confirmed
     * on the Emergency List View search endpoint elsewhere in this suite.
     */
    public String saveAndGetMessage() {
        String message = saveAndGetMessageOnce();
        // Retry once if the server answered with the confirmed-flaky "NOK Mobile number must be 9 or 10
        // digits" message (identical input values accepted outright in one run, rejected in another with no
        // change on the test's side). If the retry attempt itself can't even click Save (confirmed live: a
        // leftover toast/dialog from the first attempt can block it), that's a DIFFERENT, real problem - fall
        // back to the original, clearer message instead of surfacing a confusing timeout stack trace.
        if (message != null && message.toLowerCase().contains("nok mobile number")) {
            String original = message;
            System.out.println("saveAndGetMessage: got \"" + original + "\" - retrying once (flaky backend validation)");
            try {
                page.evaluate("() => { [...document.querySelectorAll(\"[class*=toast],[class*=alert],[role=alert]\")]"
                        + ".forEach(el => { const btn = el.querySelector(\"button\"); if (btn) btn.click(); else el.remove(); }); }");
            } catch (Exception ignore) { }
            waitForAngular(1500);
            String retried = saveAndGetMessageOnce();
            if (retried != null && !retried.startsWith("(Save button not clickable")) message = retried;
            else { System.out.println("saveAndGetMessage: retry attempt itself failed (" + retried + ") - keeping the original message"); message = original; }
        }
        return message;
    }

    private String saveAndGetMessageOnce() {
        // Defensive re-check: Save has repeatedly rejected the registration with "Cross Consultation Visit
        // Type Not Allowed For this Patient" even when "Elective" (not "Cross Consultation") was the label
        // selected and re-verified right after selection - confirmed live elsewhere in this file that a
        // cascading field's committed value can silently revert after a LATER field's own async reload. Log
        // the Visit Type actually selected at the moment Save is clicked so a recurrence is diagnosable.
        try {
            Locator vt = page.locator("#rv-vt");
            if (vt.count() > 0) {
                String nowText = vt.locator("option:checked").textContent();
                System.out.println("saveAndGetMessage: Visit Type immediately before Save = \"" + nowText + "\"");
            }
        } catch (Exception ignore) { }
        page.evaluate("() => { window.__ercMsgs=[]; if(window.__ercObs) window.__ercObs.disconnect();"
                + " const grab=()=>{ document.querySelectorAll(\"[class*=toast],[class*=alert],[role=alert]\").forEach(el=>{"
                + "   const t=(el.textContent||'').replace(/\\s+/g,' ').trim(); if(t && !window.__ercMsgs.includes(t)) window.__ercMsgs.push(t); }); };"
                + " window.__ercObs=new MutationObserver(grab); window.__ercObs.observe(document.body,{childList:true,subtree:true}); grab(); }");
        try {
            page.locator("button:has-text('Save')").first().click(new Locator.ClickOptions().setTimeout(10000));
        } catch (Exception e) {
            return "(Save button not clickable: " + e.getMessage() + ")";
        }
        // Confirmed live: clicking Save opens its own confirm dialog ("Confirm! Save: Are you sure? Do you
        // want to Save?") with a second, separate Save button inside it - without clicking THAT button the
        // real save request never fires, so no toast ever appears and the attempt silently does nothing
        // (previously misread as "no message" / missing fields).
        try {
            page.waitForSelector("text=/are you sure.{0,20}save/i", new Page.WaitForSelectorOptions().setTimeout(3000));
            page.locator("button:has-text('Save')").last().click(new Locator.ClickOptions().setTimeout(4000));
        } catch (Exception ignore) { /* no confirm dialog appeared - some builds save directly */ }
        try {
            page.waitForFunction("() => (window.__ercMsgs||[]).length > 0", null, new Page.WaitForFunctionOptions().setTimeout(15000));
        } catch (Exception ignore) { page.waitForTimeout(2000); }
        Object r = page.evaluate("() => (window.__ercMsgs||[]).join(' || ')");
        waitForAngular(500);
        return r == null ? "" : r.toString().trim();
    }
}
