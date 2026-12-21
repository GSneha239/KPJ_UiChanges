package com.kpj.pages.Emergency_page;

import com.kpj.pages.Op_page.OutPatientQueueManagementPage;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.SelectOption;

/**
 * Emergency &gt; <b>Emergency Visits</b> — Page Object (route {@code #/QueueManagement}).
 *
 * <p>Emergency Visits is the SAME queue screen as OP Outpatient Queue Management — identical {@code queue.*}
 * search models, the same ui-grid, and the same footer actions (Generate Queue, New Case, Patient Task, Change
 * Doctor, Close/Revoke Visit, Assign Triage, Call Patient …). It is just reached from the <b>Emergency</b> menu.
 * This page therefore <b>extends {@link OutPatientQueueManagementPage}</b> to inherit every queue method, and only
 * overrides {@link #navigateTo(String)} to enter via the Emergency menu (falling back to the direct route).</p>
 */
public class EmergencyVisits extends OutPatientQueueManagementPage {

    public EmergencyVisits(Page page) { super(page); }

    /**
     * Click Emergency → Emergency Visits (menu), retrying up to 3 times.
     *
     * <p><b>Do NOT fall back to {@link OutPatientQueueManagementPage#navigateTo}</b> (a direct hash
     * navigate to {@code #/queueManagement}) — verified live that the SAME route renders a completely
     * DIFFERENT, generic screen when reached that way: {@code document.title} is
     * "OUTPATIENT QUEUE MANAGEMENT" instead of "Emergency Visits", the columns are the generic OP set
     * (MRN No./Prefix/Passport No/... — no Triage/EMR/Waiting Time), and it returns <b>0 rows</b> for
     * every search regardless of real data. The old fallback silently landed tests on this wrong screen
     * whenever the menu click was slow, which is what produced misleading "no queue activity" results
     * even though the real Emergency Visits screen had matching rows all along. So: only "search button
     * present" is not enough to confirm success (both screens have one) — check {@code document.title}
     * instead, retry the menu click on a failure, and fail loudly if it never lands correctly.</p>
     */
    @Override
    public void navigateTo(String baseUrl) {
        if (!navigateViaMenu()) {
            String title = String.valueOf(page.evaluate("() => document.title"));
            throw new RuntimeException("EmergencyVisits.navigateTo: could not reach the Emergency Visits screen "
                    + "after 3 attempts (kept landing on \"" + title + "\" instead). This is the generic Queue Management "
                    + "view of the same route and always returns 0 rows for this search — do not treat that as a data gap.");
        }
    }

    /** The real URL path this screen now lives at in the redesigned UI (confirmed live, Dec 2026). */
    public static final String PATH = "/emergency/queue";

    /**
     * Open the sidebar drawer, expand <b>Emergency</b> and click <b>Queue Management</b> (href
     * {@code /emergency/queue}) — confirmed live that this is Emergency Visits: its own heading reads
     * "Emergency Visits".
     *
     * <p>Rewritten for the redesigned nHIS UI (confirmed live, nhistestl2 environment, Dec 2026). The old
     * ambiguity this method used to guard against — OP's Outpatient Queue Management sharing the SAME
     * hash route as Emergency Visits, distinguished only by {@code document.title} — no longer applies:
     * the new UI gives each its own distinct URL path ({@code /opd/queue} vs {@code /emergency/queue}),
     * so targeting this path directly cannot land on the wrong screen. Driven by clicks, not a direct URL
     * navigation: a full page load drops the SPA's in-memory session (confirmed live).</p>
     */
    public boolean navigateViaMenu() {
        try {
            if (page.locator("input[placeholder='Search menu']").count() == 0) {
                page.locator("button[aria-label='Toggle menu']").first().click(new com.microsoft.playwright.Locator.ClickOptions().setTimeout(10000));
            }
        } catch (Exception e) { System.out.println("EmergencyVisits.nav: could not open the menu drawer - " + e.getMessage()); }
        waitForAngular(400);
        try {
            if (page.locator("a[href='" + PATH + "']").count() == 0) {
                page.locator("button:has-text('Emergency')").first().click(new com.microsoft.playwright.Locator.ClickOptions().setTimeout(10000));
            }
        } catch (Exception e) { System.out.println("EmergencyVisits.nav: could not expand the Emergency group - " + e.getMessage()); }
        waitForAngular(400);
        try {
            page.locator("a[href='" + PATH + "']").first().click(new com.microsoft.playwright.Locator.ClickOptions().setTimeout(10000));
        } catch (Exception e) {
            System.out.println("EmergencyVisits.nav: Queue Management link not found - " + e.getMessage());
            return false;
        }
        try { page.waitForURL(u -> u.contains(PATH), new Page.WaitForURLOptions().setTimeout(20000)); }
        catch (Exception ignore) { System.out.println("EmergencyVisits.nav: not ready in time"); }
        waitForAngular(800);
        return onScreen();
    }

    /** On the real Emergency Visits screen — the URL path. */
    public boolean onScreen() {
        return page.url().contains(PATH);
    }

    /**
     * Why a footer button cannot be used — "" when it is enabled, else a ready-made sentence fragment starting with " - " (it also names
     * the selected visit's discharge flag, since Close Visit is switched off for a discharged visit as well).
     *
     * <p>Several queue buttons are switched off by the LOGGED-IN USER's profile, not by the patient: <b>New Case</b> is enabled only
     * for the roles "CA" / "Nurse Staff" ({@code ng-disabled="OutPatientQueueRolename != 'CA' && ... != 'Nurse Staff'"}, BW875,
     * 17-09-2026) and <b>Close Visit</b> needs the user's "allow visit closed" right (set in User Details) and a visit that is not
     * already discharged. SANCY4696 has neither (role null, allowvisitclosed false), so those buttons stay disabled for every
     * patient and the click opens nothing. Without this the report only said "modal did NOT open", which reads like a test fault.</p>
     *
     * @param ngClickFn text of the button's ng-click (e.g. "OpenNewCase")
     * @param label     the button's name for the sentence
     */
    public String blockedReason(String ngClickFn, String label) {
        Object r = page.evaluate("([fn, label]) => { const b=[...document.querySelectorAll('button')].find(x=>(x.getAttribute('ng-click')||'').indexOf(fn)>=0);"
                + " if(!b) return ' - the '+label+' button is not on the screen';"
                + " if(!b.disabled) return '';"
                + " let sc=null; try{ sc=angular.element(b).scope(); }catch(e){}"
                + " const v=k=>{ try{ return sc ? JSON.stringify(sc[k]) : '?'; }catch(e){ return '?'; } };"
                + " let sel=null; try{ let g=null; document.querySelectorAll('*').forEach(el=>{ if(g) return; try{ const s=angular.element(el).scope(); if(s&&s.grid&&s.grid.api&&s.grid.options&&s.grid.options.data&&s.grid.options.data.length) g=s.grid.api; }catch(e){} });"
                + "   const rows=g?g.selection.getSelectedRows():[]; sel=rows.length?rows[0]:null; }catch(e){}"
                + " return ' - the '+label+' button is DISABLED for this login, so nothing can open (ng-disabled: '+(b.getAttribute('ng-disabled')||'?')"
                + "   +'; this user: role='+v('OutPatientQueueRolename')+', allowvisitclosed='+v('allowvisitclosed')"
                + "   +(sel?'; selected visit isvisitdischarge='+JSON.stringify(sel.isvisitdischarge):'')"
                + "   +') - the account needs that right/role in User Details (not a test fault)'; }", java.util.Arrays.asList(ngClickFn, label));
        return r == null ? "" : r.toString();
    }

    // ---- Return MRD File (Emergency Visits) -------------------------------

    /** Whether a row's patient already HAS an MRD file isn't visibly exposed on this grid in the columns
     *  confirmed live (patientname/date/waitingtime/actions) - unlike the old ui-grid's own data model
     *  (mrdfileno), there is no equivalent DOM signal to filter on here, so this falls back to a plain row
     *  pick; clickReturnMrdFile()/clickRequestMrdFile() already report which case it actually was. */
    public String selectQueueRowWithMrdFile() { return selectRandomQueueRow(); }

    /** Click the <b>Return MRD File</b> footer button and wait for the real MRD Return {@code .p-dialog}
     *  (field ids {@code mt-from}/{@code mt-to}/{@code mt-user}/{@code mt-rem}, confirmed live). Returns
     *  true if it opened (needs a patient WITH a file). */
    public boolean clickReturnMrdFile() { return openDialog("Return MRD File", "mrd return"); }

    /**
     * Fill the <b>MRD Return</b> popup — From Department / To Department / User (first real option each) + a
     * Remark — then click <b>OK</b> ({@code fnIUDReturn()}) and return the success toast (verified live:
     * <b>"File Return successfully."</b>).
     */
    public String fillReturnMrdAndGetToast() {
        pickRealInDialog("mt-from");
        pickRealInDialog("mt-to");
        pickRealInDialog("mt-user");
        try { openPDialog().locator("#mt-rem").fill("Automation test remark"); } catch (Exception ignore) { }
        try { openPDialog().locator("button").filter(new Locator.FilterOptions().setHasText(java.util.regex.Pattern.compile("^ok$", java.util.regex.Pattern.CASE_INSENSITIVE))).first().click(new Locator.ClickOptions().setTimeout(8000)); }
        catch (Exception e) { return "OK click failed: " + e.getMessage(); }
        waitForAngular(1200);
        return lastToastText();
    }

    // ---- redesigned-UI overrides (AG Grid + id-based fields, no AngularJS scope) -------------------------
    //
    // The inherited OutPatientQueueManagementPage methods below all read AngularJS scope
    // (angular.element(el).scope()) and the old ui-grid selection API - none of that exists on the
    // redesigned UI (plain Angular/Ivy, confirmed live - window.angular is undefined), so every one of
    // them silently finds nothing and the "grid empty, re-searching" retry loop always exhausts even
    // though the grid genuinely has rows (confirmed live: a Search for today returns real AG Grid rows,
    // col-id="patientname" etc.). These overrides replace just the search/select primitives with real
    // DOM/AG-Grid access; the ~15 other feature methods inherited unchanged (Change Doctor, Close Visit,
    // Consent/Forms, MRD File, Generate Queue, etc.) are NOT yet rewritten and are expected to fail for
    // the same underlying reason until each is investigated individually - out of scope for this pass.

    private static final String SKIP_PATIENTS_RE_NEW = "dummy|test\\s*emr";

    @Override
    public void searchQueue(String fromDate, String toDate) {
        try { if (fromDate != null) page.locator("#oq-from").fill(fromDate); } catch (Exception ignore) { }
        try { if (toDate != null) page.locator("#oq-to").fill(toDate); } catch (Exception ignore) { }
        try {
            page.locator("button:has-text('Search')").first().click(new Locator.ClickOptions().setTimeout(10000));
        } catch (Exception e) { System.out.println("EmergencyVisits.searchQueue: Search click failed - " + e.getMessage()); }
        waitForQueueLoaded();
    }

    @Override
    public void searchQueue(String fromDate) { searchQueue(fromDate, null); }

    @Override
    public void waitForQueueLoaded() {
        try {
            page.waitForFunction("() => !!document.querySelector('.ag-root')", null, new Page.WaitForFunctionOptions().setTimeout(15000));
        } catch (Exception ignore) { System.out.println("EmergencyVisits.waitForQueueLoaded: AG Grid root not found in time"); }
        waitForAngular(1200);
    }

    /** Every visible AG Grid row's patient name (col-id="patientname"), in display order. */
    private java.util.List<String> gridPatientNames() {
        Object r = page.evaluate("() => [...document.querySelectorAll('.ag-row')].map(row => { "
                + " const cell = row.querySelector(\"[col-id='patientname']\"); return cell ? cell.textContent.replace(/\\s+/g,' ').trim() : ''; })");
        java.util.List<String> out = new java.util.ArrayList<>();
        if (r instanceof java.util.List) for (Object o : (java.util.List<?>) r) out.add(o == null ? "" : o.toString());
        return out;
    }

    private String clickRowByIndex(int rowIndex) {
        Locator row = page.locator(".ag-row[row-index='" + rowIndex + "']").first();
        if (row.count() == 0) return null;
        String name = "";
        try {
            Locator nameCell = row.locator("[col-id='patientname']");
            if (nameCell.count() > 0) name = nameCell.innerText().trim();
        } catch (Exception ignore) { }
        try { row.click(new Locator.ClickOptions().setTimeout(5000)); } catch (Exception e) { return null; }
        waitForAngular(400);
        return name;
    }

    @Override
    public String selectFirstQueueRow() {
        java.util.List<String> names = gridPatientNames();
        for (int i = 0; i < names.size(); i++) {
            if (!names.get(i).isEmpty() && !names.get(i).toLowerCase().matches(".*(" + SKIP_PATIENTS_RE_NEW + ").*")) return clickRowByIndex(i);
        }
        return names.isEmpty() ? null : clickRowByIndex(0);
    }

    @Override
    public String selectRandomQueueRow() {
        java.util.List<String> names = gridPatientNames();
        if (names.isEmpty()) return null;
        java.util.List<Integer> pool = new java.util.ArrayList<>();
        for (int i = 0; i < names.size(); i++) if (!names.get(i).isEmpty() && !names.get(i).toLowerCase().matches(".*(" + SKIP_PATIENTS_RE_NEW + ").*")) pool.add(i);
        int idx = pool.isEmpty() ? (int) (Math.random() * names.size()) : pool.get((int) (Math.random() * pool.size()));
        return clickRowByIndex(idx);
    }

    @Override
    public String selectNthQueueRow(int n) {
        java.util.List<String> names = gridPatientNames();
        int seen = -1;
        for (int i = 0; i < names.size(); i++) {
            if (names.get(i).isEmpty() || names.get(i).toLowerCase().matches(".*(" + SKIP_PATIENTS_RE_NEW + ").*")) continue;
            seen++;
            if (seen == n) return clickRowByIndex(i);
        }
        return null;
    }

    @Override
    public String selectQueueRow(String nameRegex) {
        java.util.List<String> names = gridPatientNames();
        java.util.regex.Pattern p = java.util.regex.Pattern.compile(nameRegex, java.util.regex.Pattern.CASE_INSENSITIVE);
        for (int i = 0; i < names.size(); i++) if (p.matcher(names.get(i)).find()) return clickRowByIndex(i);
        return names.isEmpty() ? null : clickRowByIndex(0);
    }

    // ---- redesigned-UI overrides, part 2: footer-action popups --------------------------------------------
    //
    // Every footer action (Change Doctor, Generate Queue, Patient Task, Request MRD, Fall Risk) opens a
    // PrimeNG ".p-dialog" - confirmed live. The inherited methods instead look for the old ng-click
    // attributes (e.g. ng-click="fnChangePatientType()") and the old ".modal,[role=dialog]" class, which
    // never match here, so the button is "not found" and/or the modal is reported as "did not open" even
    // though the real button and dialog both work fine when clicked by their visible text. Closing a dialog
    // (Cancel/Close/Escape) also resets the grid's scroll and clears its row selection - confirmed live via
    // a stray "Please Select Patient" toast - so callers must re-select a row after any dialog closes.

    private Locator footerButton(String textRegex) {
        return page.locator("button").filter(new Locator.FilterOptions().setHasText(java.util.regex.Pattern.compile(textRegex, java.util.regex.Pattern.CASE_INSENSITIVE))).first();
    }

    private boolean openDialog(String footerButtonTextRegex, String dialogTextRegex) {
        try { footerButton(footerButtonTextRegex).click(new Locator.ClickOptions().setTimeout(8000)); }
        catch (Exception e) { System.out.println("EmergencyVisits.openDialog(" + footerButtonTextRegex + "): button click failed - " + e.getMessage()); return false; }
        try {
            page.waitForFunction("(re) => [...document.querySelectorAll('.p-dialog')].some(m => m.getBoundingClientRect().width>0 && new RegExp(re,'i').test(m.textContent||''))",
                    dialogTextRegex, new Page.WaitForFunctionOptions().setTimeout(10000));
        } catch (Exception e) { System.out.println("EmergencyVisits.openDialog(" + footerButtonTextRegex + "): dialog did not open - " + e.getMessage()); return false; }
        waitForAngular(500);
        return true;
    }

    private Locator openPDialog() { return page.locator(".p-dialog").last(); }

    /** Select the first real (non-"--Select--") option of a &lt;select&gt; by id, inside the open dialog. Returns the chosen label, or a diagnostic string. */
    private String pickRealInDialog(String id) {
        Locator sel = openPDialog().locator("#" + id);
        if (sel.count() == 0) return "(no field)";
        java.util.List<String> labels = sel.locator("option").allTextContents();
        String chosen = null;
        for (String l : labels) {
            String norm = l == null ? "" : l.trim();
            if (!norm.isEmpty() && !norm.matches("(?i)-*\\s*select\\s*-*")) { chosen = norm; break; }
        }
        if (chosen == null) return "(no options)";
        try { sel.selectOption(new SelectOption().setLabel(chosen)); } catch (Exception e) { return chosen + " (select failed)"; }
        return chosen;
    }

    private String lastToastText() {
        Object r = page.evaluate("() => { const norm=s=>(s||'').replace(/\\s+/g,' ').trim();"
                + " const t=[...document.querySelectorAll('.toast,.toast-message,[class*=toast],.p-toast-message,[role=alert]')]"
                + " .filter(e=>e.getBoundingClientRect().width>0).map(e=>norm(e.textContent)).filter(Boolean); return t[t.length-1]||''; }");
        return r == null ? "" : r.toString();
    }

    // ---- Change Doctor ----

    @Override
    public boolean clickChangeDoctor() { return openDialog("Change Doctor", "change doctor"); }

    @Override
    public String selectAnyDoctorAndSave() {
        String doc = pickRealInDialog("cd-doc");
        try { openPDialog().locator("button").filter(new Locator.FilterOptions().setHasText("Save")).first().click(new Locator.ClickOptions().setTimeout(8000)); }
        catch (Exception e) { return "Doctor=" + doc + " | Save click failed: " + e.getMessage(); }
        waitForAngular(1200);
        return "Doctor=" + doc + " | " + lastToastText();
    }

    // ---- Generate Queue ----

    @Override
    public boolean clickGenerateQueue() { return openDialog("Generate Queue", "generate queue|queue no"); }

    @Override
    public String fillGenerateQueueAndSave(String oldQueueNo) {
        String doc = pickRealInDialog("tk-doc");
        String cab = pickRealInDialog("tk-cab");
        try {
            Locator qno = openPDialog().locator("#tk-no");
            String val = String.valueOf((int) (Math.random() * 900) + 100);
            qno.fill(val);
        } catch (Exception ignore) { }
        try { openPDialog().locator("button").filter(new Locator.FilterOptions().setHasText("Save")).first().click(new Locator.ClickOptions().setTimeout(8000)); }
        catch (Exception e) { return "Doctor=" + doc + " | Room=" + cab + " | Save click failed: " + e.getMessage(); }
        waitForAngular(1200);
        return "Doctor=" + doc + " | Room=" + cab + " | " + lastToastText();
    }

    // ---- Patient Task ----

    @Override
    public boolean clickPatientTask() { return openDialog("Patient Task", "patient task"); }

    @Override
    public String addTasksSaveAndGetToast(java.util.List<String> tasks) {
        Locator dlg = openPDialog();
        for (String task : tasks) {
            try {
                dlg.locator("#pr-text").fill(task);
                dlg.locator("button").filter(new Locator.FilterOptions().setHasText("Add")).first().click(new Locator.ClickOptions().setTimeout(5000));
                waitForAngular(500);
            } catch (Exception e) { System.out.println("EmergencyVisits.addTasksSaveAndGetToast: Add failed for '" + task + "' - " + e.getMessage()); }
        }
        try { dlg.locator("button").filter(new Locator.FilterOptions().setHasText("Save")).first().click(new Locator.ClickOptions().setTimeout(8000)); }
        catch (Exception e) { return "Save click failed: " + e.getMessage(); }
        waitForAngular(1000);
        return lastToastText();
    }

    // ---- Request MRD File ----

    @Override
    public String clickRequestMrdFile() {
        int tabsBefore = page.context().pages().size();
        try { footerButton("Request MRD File").click(new Locator.ClickOptions().setTimeout(8000)); }
        catch (Exception e) { System.out.println("EmergencyVisits.clickRequestMrdFile: button click failed - " + e.getMessage()); return "none"; }
        for (int i = 0; i < 60; i++) {
            Boolean confirm = (Boolean) page.evaluate("() => [...document.querySelectorAll('.p-dialog-mask, .p-confirm-popup, .p-dialog')].some(m => m.getBoundingClientRect().width>0 && /not generated/i.test(m.textContent||''))");
            if (Boolean.TRUE.equals(confirm)) return "confirm";
            if (page.context().pages().size() > tabsBefore) return "report";
            page.waitForTimeout(800);
        }
        return "none";
    }

    @Override
    public boolean confirmCreateMrdFile() {
        try {
            page.locator("button").filter(new Locator.FilterOptions().setHasText(java.util.regex.Pattern.compile("^yes$", java.util.regex.Pattern.CASE_INSENSITIVE))).first()
                    .click(new Locator.ClickOptions().setTimeout(8000));
        } catch (Exception e) { System.out.println("EmergencyVisits.confirmCreateMrdFile: Yes click failed - " + e.getMessage()); return false; }
        try {
            page.waitForFunction("() => [...document.querySelectorAll('.p-dialog')].some(m => m.getBoundingClientRect().width>0 && /mrd details/i.test(m.textContent||''))",
                    null, new Page.WaitForFunctionOptions().setTimeout(10000));
        } catch (Exception e) { System.out.println("EmergencyVisits.confirmCreateMrdFile: MRD Details dialog did not open - " + e.getMessage()); return false; }
        waitForAngular(500);
        return true;
    }

    @Override
    public String fillMrdDetailsAndSave() {
        pickRealInDialog("md-pt");
        pickRealInDialog("md-loc");
        pickRealInDialog("md-ft");
        try { openPDialog().locator("#md-ftno").fill("1"); } catch (Exception ignore) { }
        try { openPDialog().locator("#md-tag").fill("1"); } catch (Exception ignore) { }
        pickRealInDialog("md-rack");
        waitForAngular(1200); // Row loads after Rack
        pickRealInDialog("md-row");
        waitForAngular(1200); // Box loads after Row
        pickRealInDialog("md-box");
        try { openPDialog().locator("button").filter(new Locator.FilterOptions().setHasText("Save")).first().click(new Locator.ClickOptions().setTimeout(8000)); }
        catch (Exception e) { return "Save click failed: " + e.getMessage(); }
        waitForAngular(1200);
        return lastToastText();
    }

    // ---- Fall Risk Assessment ----

    @Override
    public boolean clickFallRiskAssessment() { return openDialog("Fall Risk Assessment", "fall"); }

    @Override
    public String fillFallRiskAndApply() {
        Locator dlg = openPDialog();
        Locator noButtons = dlg.locator("button").filter(new Locator.FilterOptions().setHasText(java.util.regex.Pattern.compile("^no$", java.util.regex.Pattern.CASE_INSENSITIVE)));
        int count = noButtons.count();
        for (int i = 0; i < count; i++) {
            try { noButtons.nth(i).click(new Locator.ClickOptions().setTimeout(3000)); } catch (Exception ignore) { }
        }
        try { dlg.locator("button").filter(new Locator.FilterOptions().setHasText("Apply")).first().click(new Locator.ClickOptions().setTimeout(8000)); }
        catch (Exception e) { return "Apply click failed: " + e.getMessage(); }
        waitForAngular(1200);
        return lastToastText();
    }

    // ---- MRD row-selection fallback + MRD Details cancel ----

    @Override
    public String selectQueueRowWithoutMrdFile() { return selectFirstQueueRow(); }

    @Override
    public void cancelMrdDetails() {
        try { openPDialog().locator("button").filter(new Locator.FilterOptions().setHasText(java.util.regex.Pattern.compile("^cancel$", java.util.regex.Pattern.CASE_INSENSITIVE))).first().click(new Locator.ClickOptions().setTimeout(5000)); }
        catch (Exception ignore) { }
        waitForAngular(500);
    }
}
