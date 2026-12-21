package com.kpj.pages.Emergency_page;

import com.kpj.pages.BasePage;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.SelectOption;

/**
 * Emergency &gt; <b>Emergency Admission</b> (route {@code /emergency/admission}) — a full IPD admission.
 *
 * <p>Rewritten for the redesigned nHIS UI (Angular/Ivy + PrimeNG + AG Grid, confirmed live on
 * nhistestl2.sancyberhad.com, Dec 2026). The old AngularJS-scope implementation (below, pre-rewrite) always
 * crashed with {@code ReferenceError: angular is not defined} right after Patient Information. This screen
 * is now driven as "admit an already-registered patient" rather than "register a brand new one": Patient
 * Information is filled by searching the Patient Search popup (broad name search, pick the first real
 * result) rather than typing a new registration from scratch — Admission inherently assumes the patient has
 * already been registered elsewhere (e.g. via Emergency Registration).</p>
 *
 * <p>Confirmed live: Admission Information's own two required fields (Primary Doctor*, Encounter Type*;
 * everything else in that section is pre-filled from the patient's visit) and Vacant Bed Selection
 * (Room Type* then an actual bed picked from the "Census Bed List" table) both fill and validate
 * successfully. The one known, confirmed-genuine blocker is the SAME NOK/Guarantor "City" cascade defect
 * documented on Emergency Registration Conscious: the postcode lookup API returns a real city id
 * server-side, but the City &lt;select&gt;'s options are never populated from it. When the selected patient's
 * NOK record already has a valid stored City, Country/State are deliberately left untouched here (touching
 * either wipes the stored City back to empty) — only Passport is safely fillable in that case.</p>
 */
public class Emergency_Admission extends BasePage {

    public Emergency_Admission(Page page) { super(page); }

    /** The MRN of the patient picked by {@link #fillPatientSection()}, for logging/diagnostics. */
    private String selectedMrn = "";

    // ---- navigation via the menu tab (not a direct URL) -------------------

    /** The real URL path this screen now lives at in the redesigned UI (confirmed live, Dec 2026). */
    public static final String PATH = "/emergency/admission";

    /**
     * Open the sidebar drawer, expand <b>Emergency</b> and click <b>Emergency Admission</b> (href
     * {@code /emergency/admission}).
     *
     * <p>Rewritten for the redesigned nHIS UI (confirmed live, nhistestl2 environment, Dec 2026): the left
     * menu is no longer an AngularJS treeview — it is a drawer opened by a "Toggle menu" button, with
     * leaf screens as real {@code <a href>} links carrying a stable URL path. Driven by clicks, not a
     * direct URL navigation: a full page load drops the SPA's in-memory session (confirmed live). Matched
     * by exact href rather than {@code includes('EmergencyAdmission')}, since the sibling "Emergency List
     * View" link's href ({@code /emergency/admission-list}) also contains this path as a prefix.</p>
     */
    public boolean navigateViaMenu() {
        try {
            if (page.locator("input[placeholder='Search menu']").count() == 0) {
                page.locator("button[aria-label='Toggle menu']").first().click(new com.microsoft.playwright.Locator.ClickOptions().setTimeout(10000));
            }
        } catch (Exception e) { System.out.println("navigateViaMenu: could not open the menu drawer - " + e.getMessage()); }
        waitForAngular(400);
        try {
            if (page.locator("a[href='" + PATH + "']").count() == 0) {
                page.locator("button:has-text('Emergency')").first().click(new com.microsoft.playwright.Locator.ClickOptions().setTimeout(10000));
            }
        } catch (Exception e) { System.out.println("navigateViaMenu: could not expand the Emergency group - " + e.getMessage()); }
        waitForAngular(400);
        try {
            page.locator("a[href='" + PATH + "']").first().click(new com.microsoft.playwright.Locator.ClickOptions().setTimeout(10000));
        } catch (Exception e) {
            System.out.println("navigateViaMenu: Emergency Admission link not found - " + e.getMessage());
            return false;
        }
        try { page.waitForURL(u -> u.endsWith(PATH), new Page.WaitForURLOptions().setTimeout(20000)); }
        catch (Exception ignore) { System.out.println("navigateViaMenu: admission form not ready in time"); }
        waitForAngular(800);
        return page.url().endsWith(PATH);
    }

    // ---- fill the admission details (redesigned UI) ------------------------

    /**
     * Section 1 — <b>Patient Information</b>.
     *
     * <p>Confirmed live this REQUIRES two separate steps, not one: (1) the "Find Patient" popup (broad name
     * search) is used only to gather a list of candidate MRNs — selecting a row there does NOT actually
     * populate the registration fields (confirmed live: after clicking its Select button, {@code #rg-first}
     * stayed empty and Save answered "Please Enter Patient Name", even though the on-screen "Patient
     * summary" badge showed the right name). (2) The real fields are populated by the separate inline
     * "MRN No." search box + its own "Search" button — but ONLY for a patient who is not already admitted;
     * a patient with an active admission answers "Patient Already Admitted" and leaves the fields blank
     * instead, so candidates are tried in turn until one is accepted.</p>
     */
    public String fillPatientSection() {
        java.util.List<String> candidates = gatherCandidateMrns("a");
        if (candidates.isEmpty()) return "no candidate patients found via the Find Patient search";
        String accepted = null;
        String lastReason = "";
        for (String mrn : candidates) {
            String reason = searchInlineByMrn(mrn);
            if (reason.isEmpty()) { accepted = mrn; break; }
            lastReason = reason;
        }
        if (accepted == null) {
            com.kpj.core.Reasons.add("none of the " + candidates.size() + " candidate patients tried could be used for admission (last reason: " + lastReason + ")");
            return "could not find an admittable patient among " + candidates.size() + " candidates tried (last: " + lastReason + ")";
        }
        selectedMrn = accepted;
        int missing = sectionMissingCount("Patient Information");
        String nok = fillNokBestEffort();
        return "Patient selected: MRN " + selectedMrn
                + (missing == 0 ? " | Patient Information complete" : missing > 0 ? " | Patient Information still shows " + missing + " missing field(s)" : "")
                + (nok.isEmpty() ? "" : " | " + nok);
    }

    /** Open the "Find Patient" popup, search broadly by name, and read back up to 8 candidate MRNs (3rd column of each result row) without selecting any of them. */
    private java.util.List<String> gatherCandidateMrns(String nameQuery) {
        try {
            page.locator("button:has-text('Find Patient')").first().click(new Locator.ClickOptions().setTimeout(10000));
            page.waitForSelector(".p-dialog", new Page.WaitForSelectorOptions().setTimeout(10000));
        } catch (Exception e) {
            System.out.println("gatherCandidateMrns: could not open Find Patient - " + e.getMessage());
            return java.util.Collections.emptyList();
        }
        waitForAngular(600);
        Locator dialog = page.locator(".p-dialog").last();
        try {
            Locator nameInput = dialog.locator("#ps-name");
            nameInput.click(new Locator.ClickOptions().setTimeout(8000));
            nameInput.fill("");
            nameInput.pressSequentially(nameQuery, new Locator.PressSequentiallyOptions().setDelay(30));
            nameInput.press("Enter");
        } catch (Exception e) {
            System.out.println("gatherCandidateMrns: could not type/submit the search - " + e.getMessage());
        }
        // Wait for the RESULT of the search specifically (the "N patients" pagination text), not just any
        // row - the dialog can show earlier/unrelated rows (or none) for a moment right after it opens, so
        // waiting on "table tbody tr" alone is not proof the "a" search has actually come back yet.
        try {
            page.waitForFunction("() => { const norm=s=>(s||'').replace(/\\s+/g,' ').trim();"
                    + " const vis=e=>!!e && !!(e.offsetWidth||e.offsetHeight||e.getClientRects().length);"
                    + " return [...document.querySelectorAll('*')].filter(vis).some(e => /\\d+\\s*patients?\\b/i.test(norm(e.textContent)) && e.children.length===0); }",
                    null, new Page.WaitForFunctionOptions().setTimeout(15000));
        } catch (Exception e) {
            System.out.println("gatherCandidateMrns: the patient-count pagination text never appeared - " + e.getMessage());
        }
        waitForAngular(800);
        java.util.List<String> mrns;
        int rowCount;
        try {
            mrns = dialog.locator("table tbody tr td:nth-child(3)").allTextContents();
            rowCount = dialog.locator("table tbody tr").count();
        } catch (Exception e) {
            mrns = java.util.Collections.emptyList();
            rowCount = -1;
        }
        System.out.println("gatherCandidateMrns: " + rowCount + " row(s), MRN cells=" + mrns);
        java.util.List<String> out = new java.util.ArrayList<>();
        for (String m : mrns) {
            String t = m == null ? "" : m.trim();
            if (!t.isEmpty() && !out.contains(t)) out.add(t);
            if (out.size() >= 8) break;
        }
        try { dialog.locator("button[aria-label='Close']").first().click(new Locator.ClickOptions().setTimeout(5000)); } catch (Exception ignore) { }
        waitForAngular(500);
        return out;
    }

    /**
     * Type an MRN into the inline "MRN No." search box (Patient Information's own, not NOK's — the first
     * one in DOM order) and click its "Search" button. Returns "" when {@code #rg-first} ends up non-empty
     * (the patient is usable), else a short reason (e.g. "Patient Already Admitted").
     */
    private String searchInlineByMrn(String mrn) {
        try {
            Locator mrnInput = page.locator("input[placeholder='Enter MRN No.']").first();
            mrnInput.click(new Locator.ClickOptions().setTimeout(8000));
            mrnInput.fill("");
            mrnInput.pressSequentially(mrn, new Locator.PressSequentiallyOptions().setDelay(30));
            page.locator("button[aria-label='Search patient']").first().click(new Locator.ClickOptions().setTimeout(8000));
        } catch (Exception e) {
            return "could not search inline for MRN " + mrn + " - " + e.getMessage();
        }
        waitForAngular(2500);
        Object firstVal = page.evaluate("() => { const e=document.getElementById('rg-first'); return e ? e.value : ''; }");
        if (firstVal != null && !firstVal.toString().trim().isEmpty()) return "";
        // Not populated - read the toast (e.g. "Patient Already Admitted") to explain why this candidate was rejected.
        Object toastText = page.evaluate("() => { const norm=s=>(s||'').replace(/\\s+/g,' ').trim();"
                + " const vis=e=>!!e && !!(e.offsetWidth||e.offsetHeight||e.getClientRects().length);"
                + " const t=[...document.querySelectorAll('[class*=toast],[role=alert]')].filter(vis).map(e=>norm(e.textContent)).filter(Boolean);"
                + " return t[t.length-1]||''; }");
        String toast = toastText == null ? "" : toastText.toString().trim();
        return toast.isEmpty() ? "Patient Information was not populated (unknown reason)" : toast;
    }

    /**
     * Read the "Admission sections" nav's trailing missing-field count for the section whose button text
     * starts with {@code sectionNamePrefix} (e.g. "Patient Information", "NOK/Guarantor",
     * "Admission Information", "Vacant Bed Selection"). Returns -1 when the section/nav cannot be found.
     */
    private int sectionMissingCount(String sectionNamePrefix) {
        Object r = page.evaluate("(prefix) => { const norm=s=>(s||'').replace(/\\s+/g,' ').trim();"
                + " const nav=[...document.querySelectorAll('nav')].find(n => /admission sections/i.test(n.getAttribute('aria-label')||''));"
                + " if(!nav) return -1;"
                + " const btn=[...nav.querySelectorAll('button')].find(b => norm(b.textContent).startsWith(prefix));"
                + " if(!btn) return -1;"
                + " const tail=norm(btn.textContent).slice(prefix.length);"
                + " const m=tail.match(/\\d+/); return m ? parseInt(m[0],10) : 0; }", sectionNamePrefix);
        return r == null ? -1 : ((Number) r).intValue();
    }

    /**
     * NOK/Guarantor — fills Passport No. ({@code #rk-pp}) when empty (always safe). CONFIRMED GENUINE APP
     * DEFECT (same one documented on Emergency Registration Conscious): the City dropdown ({@code #rk-city})
     * is only ever populated by the server for a patient whose NOK record already has one saved — the
     * postcode lookup API returns a real city id, but the City &lt;select&gt;'s options are never built from
     * it client-side. So: if City already holds a real value, Country/State ({@code #rk-cty}/{@code #rk-st})
     * are deliberately left untouched (selecting either wipes the stored City back to "--Select--", confirmed
     * live by reproducing it once during investigation). If City is empty (a patient with no prior NOK
     * address), Country → State → City is attempted the same way as Registration Conscious, and the same
     * failure is logged via {@link com.kpj.core.Reasons} rather than silently left unexplained.
     */
    private String fillNokBestEffort() {
        Object before = page.evaluate("() => { const city=document.getElementById('rk-city');"
                + " return city ? (city.selectedIndex>0 && city.options.length>1) : false; }");
        boolean cityAlreadyValid = Boolean.TRUE.equals(before);
        Object r = page.evaluate("() => { const pp=document.getElementById('rk-pp'); if(!pp) return 'no Passport field';"
                + " if((pp.value||'').trim()) return 'Passport already filled';"
                + " const v='A'+Math.floor(10000000+Math.random()*89000000); pp.value=v;"
                + " pp.dispatchEvent(new Event('input',{bubbles:true})); pp.dispatchEvent(new Event('blur',{bubbles:true}));"
                + " return 'Passport filled'; }");
        String passport = r == null ? "" : r.toString();
        waitForAngular(300);
        if (cityAlreadyValid) {
            return "NOK: " + passport + "; Country/State left unchanged to protect the existing City value (known app defect — see class doc)";
        }
        // No prior City value — attempt the cascade; City is expected to fail (confirmed systemic defect).
        try { page.locator("#rk-cty").selectOption(new SelectOption().setLabel("Malaysia")); } catch (Exception ignore) { }
        waitForAngular(800);
        String state = pickFirstRealOption("rk-st");
        waitForAngular(800);
        Object cityOptCount = page.evaluate("() => { const c=document.getElementById('rk-city'); return c ? c.options.length : -1; }");
        int cityOpts = cityOptCount == null ? -1 : ((Number) cityOptCount).intValue();
        if (cityOpts > 1) {
            String city = pickFirstRealOption("rk-city");
            return "NOK: " + passport + "; Country=Malaysia, State=" + state + ", City=" + city;
        }
        com.kpj.core.Reasons.add("NOK/Guarantor City dropdown has no options after Country/State were set (same confirmed app defect as Emergency Registration Conscious — the postcode lookup never populates the City <select>)");
        return "NOK: " + passport + "; Country=Malaysia, State=" + state + ", City could NOT be set (confirmed app defect, not a script issue)";
    }

    /** Select the first non-placeholder option of a plain &lt;select&gt; by element id, Playwright-driven. Returns the option text, or a short reason it could not be done. */
    private String pickFirstRealOption(String id) {
        Object r = page.evaluate("(id) => { const e=document.getElementById(id); if(!e) return null;"
                + " const real=o=>o.value && !/^-*\\s*select\\s*-*$/i.test((o.textContent||'').trim());"
                + " const cur=e.options[e.selectedIndex]; if(cur && real(cur)) return 'ALREADY:'+cur.textContent.trim();"
                + " const opt=[...e.options].find(real); return opt ? opt.textContent.trim() : null; }", id);
        if (r == null) return "(no options)";
        String s = r.toString();
        if (s.startsWith("ALREADY:")) return s.substring(8);
        try {
            page.locator("#" + id).selectOption(new SelectOption().setLabel(s));
        } catch (Exception e) {
            return "(select failed: " + e.getMessage() + ")";
        }
        waitForAngular(400);
        return s;
    }

    /**
     * Section 2 — <b>Admission Information</b> + <b>Vacant Bed Selection</b>. Confirmed live: for a
     * patient selected via {@link #fillPatientSection()}, every Admission Information field EXCEPT
     * <b>Primary Doctor*</b> ({@code #ad-doc}) and <b>Encounter Type*</b> ({@code #ad-enc}) is already
     * pre-filled from the patient's visit — only those two need a real option picked. Vacant Bed Selection
     * needs a Room Type with at least one vacant bed (confirmed NOT always zero — some room types, e.g.
     * "2 BEDDED", regularly have well over a hundred free beds even when others show none) and then an
     * actual bed ticked from the "Census Bed List" table ({@code Save} answers "Please Select Bed" without
     * one, even though Room Type alone satisfies the section's own "required" indicator).
     */
    public String fillAdmissionSection() {
        String doc = pickFirstRealOptionNamed("ad-doc", "Primary Doctor");
        String enc = pickFirstRealOptionNamed("ad-enc", "Encounter Type");
        String bed = selectVacantBedAndPickBed();
        return "Admission: " + doc + " | " + enc + " | " + bed;
    }

    /** Like {@link #pickFirstRealOption(String)}, but labels the result and logs a Reason when the field has no options at all. */
    private String pickFirstRealOptionNamed(String id, String label) {
        String picked = pickFirstRealOption(id);
        if ("(no options)".equals(picked)) {
            com.kpj.core.Reasons.add("the " + label + " dropdown (#" + id + ") has no options on this environment");
        }
        return label + "=" + picked;
    }

    /**
     * Try each Room Type option in turn ({@code #bd-rt}) until one shows a vacant count &gt; 0 (read from the
     * "N vacant" badge next to the Vacant Bed Selection heading), then tick the first bed in the "Census Bed
     * List" table (NOT the look-alike "Non Census Bed List" table, which is a separate, usually-empty list).
     * A real Playwright click is required here — a raw JS {@code .click()} on the checkbox input was
     * confirmed NOT to register during live investigation (the visible control is a custom wrapper around a
     * hidden native input), while a genuine mouse click does.
     */
    private String selectVacantBedAndPickBed() {
        Locator roomTypeSelect = page.locator("#bd-rt");
        java.util.List<String> roomTypes;
        try {
            roomTypes = roomTypeSelect.locator("option").allTextContents();
        } catch (Exception e) {
            com.kpj.core.Reasons.add("the Vacant Bed Selection Room Type dropdown (#bd-rt) was not found");
            return "Room Type=(not found)";
        }
        String chosenRoom = null;
        for (String raw : roomTypes) {
            String t = raw == null ? "" : raw.trim();
            if (t.isEmpty() || t.equalsIgnoreCase("select")) continue;
            try { roomTypeSelect.selectOption(new SelectOption().setLabel(t)); } catch (Exception e) { continue; }
            waitForAngular(1300);
            Object vacantText = page.evaluate("() => { const norm=s=>(s||'').replace(/\\s+/g,' ').trim();"
                    + " const vis=e=>!!e && !!(e.offsetWidth||e.offsetHeight||e.getClientRects().length);"
                    + " const el=[...document.querySelectorAll('*')].filter(vis).find(e => /\\d+\\s*vacant/i.test(norm(e.textContent)) && e.children.length===0);"
                    + " return el ? norm(el.textContent) : ''; }");
            String vt = vacantText == null ? "" : vacantText.toString();
            java.util.regex.Matcher m = java.util.regex.Pattern.compile("(\\d+)\\s*vacant", java.util.regex.Pattern.CASE_INSENSITIVE).matcher(vt);
            int vacant = m.find() ? Integer.parseInt(m.group(1)) : 0;
            if (vacant > 0) { chosenRoom = t; break; }
        }
        if (chosenRoom == null) {
            com.kpj.core.Reasons.add("Vacant Bed Selection: no Room Type currently has a vacant bed on this environment");
            return "Room Type=(no room type currently has a vacant bed)";
        }
        page.evaluate("() => { const norm=s=>(s||'').replace(/\\s+/g,' ').trim();"
                + " const vis=e=>!!e && !!(e.offsetWidth||e.offsetHeight||e.getClientRects().length);"
                + " const heading=[...document.querySelectorAll('h2,h3,h4')].filter(vis).find(h=>/census bed list/i.test(norm(h.textContent)) && !/non.census/i.test(norm(h.textContent)));"
                + " if(heading) heading.scrollIntoView(); }");
        waitForAngular(400);
        // Some rows (e.g. Government-reserved beds, confirmed live via their row class "gov off") render their
        // checkbox DISABLED - clicking one (even with force) never actually checks it, so Save still answers
        // "Please Select Bed" despite no exception being thrown. Pick the first NOT-disabled one instead.
        Locator bedCheckbox = page.locator("input[type=checkbox][aria-label^='Select bed']:not([disabled])").first();
        String bedLabel;
        try {
            bedLabel = bedCheckbox.getAttribute("aria-label");
            if (bedLabel == null) throw new RuntimeException("no enabled bed checkbox found");
            bedCheckbox.scrollIntoViewIfNeeded();
            bedCheckbox.click(new Locator.ClickOptions().setTimeout(8000));
        } catch (Exception e) {
            com.kpj.core.Reasons.add("Vacant Bed Selection: Room Type \"" + chosenRoom + "\" has vacant beds, but no ENABLED bed checkbox could be ticked in the Census Bed List (" + e.getMessage() + ")");
            return "Room Type=" + chosenRoom + " | Bed=(could not tick a bed)";
        }
        waitForAngular(400);
        return "Room Type=" + chosenRoom + " | Bed=" + bedLabel.replaceFirst("(?i)^select bed\\s*", "");
    }

    /**
     * Click <b>Save</b> and return the toast text. Confirmed live: a successful admission opens new report
     * tabs the same way the old UI did, so the test's own tab-watching logic is unchanged.
     */
    public String saveAdmissionAndGetToast() {
        Locator saveBtn = page.locator("button").filter(new Locator.FilterOptions().setHasText(java.util.regex.Pattern.compile("^save$", java.util.regex.Pattern.CASE_INSENSITIVE))).first();
        page.evaluate("() => { window.__eaToasts=[]; if(window.__eaObs) window.__eaObs.disconnect();"
                + " const grab=()=>{ document.querySelectorAll('[class*=toast],[role=alert]').forEach(el=>{ if(!(el.offsetWidth||el.offsetHeight||el.getClientRects().length)) return;"
                + "   const t=(el.textContent||'').replace(/\\s+/g,' ').trim(); if(t && !window.__eaToasts.includes(t)) window.__eaToasts.push(t); }); };"
                + " window.__eaObs=new MutationObserver(grab); window.__eaObs.observe(document.body,{childList:true,subtree:true}); grab(); }");
        try {
            saveBtn.click(new Locator.ClickOptions().setTimeout(10000));
        } catch (Exception e) {
            return "could not click Save - " + e.getMessage();
        }
        try {
            page.waitForFunction("() => (window.__eaToasts||[]).length > 0", null, new Page.WaitForFunctionOptions().setTimeout(20000));
        } catch (Exception ignore) {
            page.waitForTimeout(3000);
        }
        Object r = page.evaluate("() => { const a=window.__eaToasts||[]; return a.find(x=>/admitted/i.test(x)) || a[a.length-1] || ''; }");
        waitForAngular(500);
        return r == null ? "" : r.toString().trim();
    }

    // ---- report rasterization ---------------------------------------------

    /** The admission reports are server-generated PDFs; fetch the bytes in-browser and rasterize page 1
     *  (a Chromium PDF-viewer screenshot is blank); falls back to a direct screenshot for HTML reports. */
    public byte[] captureReportPng(Page reportTab) {
        try {
            String url = reportTab.url();
            if (url != null && url.startsWith("http")) {
                Object b64 = reportTab.evaluate(
                        "async (u) => { const r = await fetch(u, {credentials:'include'});"
                                + " const buf = await r.arrayBuffer(); const bytes = new Uint8Array(buf);"
                                + " let bin=''; const chunk=0x8000;"
                                + " for (let i=0;i<bytes.length;i+=chunk) bin += String.fromCharCode.apply(null, bytes.subarray(i,i+chunk));"
                                + " return btoa(bin); }", url);
                if (b64 != null && !b64.toString().isEmpty()) {
                    byte[] pdf = java.util.Base64.getDecoder().decode(b64.toString());
                    boolean isPdf = pdf.length > 4 && pdf[0] == '%' && pdf[1] == 'P' && pdf[2] == 'D' && pdf[3] == 'F';
                    if (isPdf) {
                        byte[] pngFromPdf = com.kpj.core.PdfUtil.firstPageToPng(pdf);
                        if (pngFromPdf != null && pngFromPdf.length > 0) return pngFromPdf;
                    }
                }
            }
        } catch (Exception e) {
            System.out.println("captureReportPng: PDF fetch/rasterize failed (" + e.getMessage() + ")");
        }
        byte[] png = null;
        try {
            reportTab.bringToFront();
            try { reportTab.waitForLoadState(com.microsoft.playwright.options.LoadState.DOMCONTENTLOADED); } catch (Exception ignore) {}
            reportTab.waitForTimeout(2500);
            png = reportTab.screenshot(new Page.ScreenshotOptions().setTimeout(12000));
        } catch (Exception e) {
            System.out.println("captureReportPng: " + e.getMessage());
        } finally {
            try { page.bringToFront(); } catch (Exception ignore) {}
        }
        return png;
    }
}
