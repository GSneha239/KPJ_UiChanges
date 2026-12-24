package com.kpj.pages;

import java.util.Scanner;
import java.util.regex.Pattern;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;

/**
 * LoginPage - Page Object for the redesigned nHIS sign-in screen.
 *
 * <p>Observed live (nhistestl2.sancyberhad.com): {@code /login} shows "Welcome back" with a
 * <b>Login name</b> box (placeholder "Enter your login name"), a <b>Password</b> box (placeholder "Case-sensitive",
 * type=password), "Show password", "Remember me" and ONE <b>Sign in</b> button. There is no Location / counter
 * dropdown: a successful sign-in goes straight to {@code /dashboard}.</p>
 *
 * <p>Credentials are never hard-coded here. {@code login(base, user, pass)} uses what the caller supplies
 * ({@code DevHisBase} reads {@code -Ddevhis.user/-Ddevhis.pass}). Optional extra accounts to try, in order, when the
 * primary one is rejected: {@code -Ddevhis.cred.fallbacks=user1:pass1,user2:pass2}. Optional location to choose if a
 * build ever asks for one after sign-in: {@code -Ddevhis.location=...} (or the {@code counter} argument).</p>
 */
public class LoginPage extends BasePage {

    // ---- locators (role / placeholder based - no framework-specific selectors) ----

    private static final String LOGIN_PLACEHOLDER = "Enter your login name";
    private static final String PASSWORD_PLACEHOLDER = "Case-sensitive";
    private static final Pattern SIGN_IN = Pattern.compile("^\\s*(sign in|login|log in)\\s*$", Pattern.CASE_INSENSITIVE);
    private static final Pattern DASHBOARD_URL = Pattern.compile(".*/dashboard(/.*|\\?.*|#.*)?$", Pattern.CASE_INSENSITIVE);

    private static final Pattern TOO_MANY = Pattern.compile("too many", Pattern.CASE_INSENSITIVE);
    private static final int TOO_MANY_RETRIES = 3;

    private Locator loginNameBox() { return page.getByPlaceholder(LOGIN_PLACEHOLDER); }
    private Locator passwordBox() { return page.getByPlaceholder(PASSWORD_PLACEHOLDER); }
    private Locator signInButton() { return page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName(SIGN_IN)); }

    public LoginPage(Page page) {
        super(page);
    }

    // ---- actions ----------------------------------------------------------

    /**
     * Sign in: <b>enter the login name -&gt; enter the password -&gt; click Sign in</b>, then wait for
     * {@code /dashboard}. If the primary account is rejected, the accounts in {@code -Ddevhis.cred.fallbacks}
     * (if any) are tried in turn.
     *
     * @param baseUrl   e.g. "https://nhistestl2.sancyberhad.com"
     * @param username  login name
     * @param password  password
     * @param counter   location to choose if a build asks for one after sign-in; null/empty to use -Ddevhis.location or the first
     */
    public void login(String baseUrl, String username, String password, String counter) {
        java.util.LinkedHashMap<String, String> candidates = new java.util.LinkedHashMap<>();
        if (!Boolean.getBoolean("devhis.login.fallbacksOnly")) candidates.put(username, password);
        for (String[] fb : resolveCredFallbacks()) candidates.putIfAbsent(fb[0], fb[1]);

        String lastError = "";
        int attempt = 0;
        boolean reload = false;      // set after an attempt THREW: start the next one from a fresh login page
        for (java.util.Map.Entry<String, String> cred : candidates.entrySet()) {
            attempt++;
            boolean isPrimary = attempt == 1;
            if (!isPrimary) System.out.println("login: '" + lastError + "' for a prior account - trying fallback credentials (" + cred.getKey() + ")");

            AttemptResult result;
            try {
                result = attemptLogin(baseUrl, cred.getKey(), cred.getValue(), counter, isPrimary || reload);
                reload = false;
            } catch (RuntimeException e) {
                String m = String.valueOf(e.getMessage()).replaceAll("\\s+", " ");
                lastError = "attempt threw: " + m.substring(0, Math.min(120, m.length()));
                System.out.println("login: attempt for '" + cred.getKey() + "' threw - " + lastError + " - continuing with the next account");
                reload = true;
                continue;
            }
            if (result.success) return;
            lastError = result.errorText.isEmpty() ? "still on login page after the attempt" : result.errorText;
        }

        throw new IllegalStateException(
                "Login failed: still on login page after authentication (tried " + attempt + " account(s)). "
                + "URL=" + page.url() + (lastError.isEmpty() ? "" : " - last error: \"" + lastError + "\"")
                + " - check credentials.");
    }

    private static final class AttemptResult {
        final boolean success;
        final String errorText;
        AttemptResult(boolean success, String errorText) { this.success = success; this.errorText = errorText; }
    }

    /** One sign-in attempt. Never throws for a rejected sign-in: returns success + the visible error text. */
    private AttemptResult attemptLogin(String baseUrl, String username, String password, String counter, boolean isFirstNavigation) {
        if (isFirstNavigation) {
            page.navigate(baseUrl + "/login");
            waitForAngular(1000);
            // Already authenticated? Decide on the FORM, not the URL.
            if (!waitForLoginForm(8000)) return new AttemptResult(true, "");
        }

        // A retry reuses the form after a rejected attempt: dismiss a leftover error dialog first.
        if (!isFirstNavigation) {
            page.evaluate("() => { [...document.querySelectorAll('[role=alertdialog],[role=dialog]')].filter(m=>m.getClientRects().length>0).forEach(box=>{"
                    + " const btn=[...box.querySelectorAll('button')].find(x=>/^(ok|yes|close|cancel|dismiss)$/i.test((x.textContent||'').trim())); if(btn) btn.click(); }); }");
            waitForAngular(500);
        }

        fillAndVerify(loginNameBox(), username, false);
        fillAndVerify(passwordBox(), password, true);

        clickSignIn();
        waitForAngular(1500);
        // Some builds ask for a location after the credentials are accepted.
        chooseLocationIfAsked(counter);

        for (int retry = 1; retry <= TOO_MANY_RETRIES && tooManyAttempts(); retry++) {
            // the message asks for a minute; the extra seconds keep tests that run together from clicking at the same moment
            int seconds = 61 + java.util.concurrent.ThreadLocalRandom.current().nextInt(20);
            System.out.println("login: too many sign-in attempts - waiting " + seconds + " seconds, then clicking Sign in again (" + retry + " of " + TOO_MANY_RETRIES + ")");
            page.waitForTimeout(seconds * 1000);
            if (!isLoginFormVisible()) break;
            // the login name, password and location are still filled in, so only the button is clicked
            if (loginNameBox().inputValue().isEmpty()) fillAndVerify(loginNameBox(), username, false);
            if (passwordBox().inputValue().isEmpty()) fillAndVerify(passwordBox(), password, true);
            clickSignIn();
            waitForAngular(4000);
            chooseLocationIfAsked(counter);
        }

        // Success = the URL reached /dashboard AND the form is gone. Poll: the back end can be slow to answer.
        try { page.waitForURL(DASHBOARD_URL, new Page.WaitForURLOptions().setTimeout(30000)); } catch (Exception ignore) { }
        page.waitForLoadState(com.microsoft.playwright.options.LoadState.DOMCONTENTLOADED);
        for (int i = 0; i < 15 && isLoginFormVisible(); i++) page.waitForTimeout(1000);

        if (!isLoginFormVisible() && DASHBOARD_URL.matcher(page.url()).matches()) return new AttemptResult(true, "");
        String errorText = readLoginErrorText();
        System.out.println("login: attempt for '" + username + "' failed" + (errorText.isEmpty() ? "" : " - \"" + errorText + "\"")
                + " (URL=" + page.url() + ")");
        return new AttemptResult(false, errorText);
    }

    /** Waits for the answer to a sign-in: true when it is "Too many sign-in attempts", false when signed in or refused for another reason. */
    private boolean tooManyAttempts() {
        for (int i = 0; i < 40 && isLoginFormVisible(); i++) {
            String message = readLoginErrorText();
            if (TOO_MANY.matcher(message).find()) return true;
            // "Credentials verified. Choose where you are working." is not an answer yet
            if (!message.isEmpty() && !message.toLowerCase().contains("verified")) return false;
            page.waitForTimeout(500);
        }
        return false;
    }

    /**
     * Fill a box and verify the value stuck (re-fill up to 3x). The password is typed key by key when a plain fill does
     * not stick, because some builds keep their own input state.
     */
    private void fillAndVerify(Locator box, String value, boolean secret) {
        for (int attempt = 0; attempt < 3; attempt++) {
            box.fill("", new Locator.FillOptions().setTimeout(30000));
            if (attempt == 0) {
                box.fill(value, new Locator.FillOptions().setTimeout(30000));
            } else {
                box.click(new Locator.ClickOptions().setTimeout(30000));
                box.pressSequentially(value, new Locator.PressSequentiallyOptions().setDelay(60).setTimeout(60000));
            }
            if (value.equals(box.inputValue())) return;
            System.out.println("login: the " + (secret ? "password" : "login name") + " box did not keep the value - retrying");
            waitForAngular(400);
        }
    }

    private void clickSignIn() {
        try {
            signInButton().first().click(new Locator.ClickOptions().setTimeout(8000));
        } catch (Exception e) {
            System.out.println("login: Sign in button by role not clickable (" + String.valueOf(e.getMessage()).split("\\n")[0] + ") - trying the submit button");
            try { page.locator("button[type=submit]").first().click(new Locator.ClickOptions().setTimeout(6000)); }
            catch (Exception ignore) { System.out.println("login: Sign in button not clickable at all"); }
        }
    }

    /**
     * If a location chooser (dialog or labelled dropdown) is showing instead of the dashboard, pick
     * {@code counter} / -Ddevhis.location (else the first option) and confirm. A no-op on the current build.
     */
    private void chooseLocationIfAsked(String counter) {
        try {
            if (DASHBOARD_URL.matcher(page.url()).matches() || !isLoginFormVisible() && !page.getByText(Pattern.compile("select (a )?location|choose (a )?location", Pattern.CASE_INSENSITIVE)).first().isVisible()) return;
        } catch (Exception e) { return; }
        String want = counter != null && !counter.isBlank() ? counter : System.getProperty("devhis.location", "");
        try {
            Locator trigger = page.getByRole(AriaRole.COMBOBOX).first();
            if (!trigger.isVisible()) return;
            trigger.click(new Locator.ClickOptions().setTimeout(5000));
            Locator opts = page.getByRole(AriaRole.OPTION);
            opts.first().waitFor(new Locator.WaitForOptions().setTimeout(5000));
            Locator pick = want.isEmpty() ? opts.first()
                    : opts.filter(new Locator.FilterOptions().setHasText(Pattern.compile(Pattern.quote(want), Pattern.CASE_INSENSITIVE)));
            if (pick.count() == 0) pick = opts.first();
            System.out.println("login: location chooser shown - picked \"" + pick.first().innerText().trim() + "\"");
            pick.first().click(new Locator.ClickOptions().setTimeout(5000));
            waitForAngular(500);
            Locator go = page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions()
                    .setName(Pattern.compile("^\\s*(continue|confirm|ok|sign in|login|proceed)\\s*$", Pattern.CASE_INSENSITIVE)));
            if (go.count() > 0 && go.first().isVisible()) go.first().click(new Locator.ClickOptions().setTimeout(5000));
        } catch (Exception e) {
            System.out.println("login: location chooser step skipped - " + String.valueOf(e.getMessage()).split("\\n")[0]);
        }
    }

    /** Any visible alert / inline validation text on the form (static hints such as "Case-sensitive" are ignored). */
    private String readLoginErrorText() {
        Object r = page.evaluate("() => { const norm=s=>(s||'').replace(/\\s+/g,' ').trim();"
                + " const sels='[role=alert],[role=alertdialog],[role=status],[class*=error i],[class*=toast i],[class*=invalid i]';"
                + " const els=[...document.querySelectorAll(sels)].filter(e=>e.getClientRects().length>0);"
                + " return els.map(e=>norm(e.textContent)).filter(Boolean).filter(t=>t.length<300)"
                + "   .filter(t=>!/^(passwords? (is|are) )?case-sensitive\\.?$/i.test(t)).join(' | '); }");
        return r == null ? "" : r.toString();
    }

    /** Parses {@code -Ddevhis.cred.fallbacks=user1:pass1,user2:pass2}; empty (no built-in accounts) when unset. */
    private static java.util.List<String[]> resolveCredFallbacks() {
        java.util.List<String[]> out = new java.util.ArrayList<>();
        String raw = System.getProperty("devhis.cred.fallbacks", "");
        if (raw.trim().isEmpty()) return out;
        for (String pair : raw.split(",")) {
            String[] parts = pair.split(":", 2);
            if (parts.length == 2 && !parts[0].trim().isEmpty()) out.add(new String[]{parts[0].trim(), parts[1].trim()});
        }
        return out;
    }

    /** Wait for the sign-in form. true = it is showing (login needed), false = it never appeared (already signed in). */
    private boolean waitForLoginForm(int timeoutMs) {
        long end = System.currentTimeMillis() + timeoutMs;
        while (System.currentTimeMillis() < end) {
            if (isLoginFormVisible()) return true;
            if (DASHBOARD_URL.matcher(page.url()).matches()) return false;
            page.waitForTimeout(300);
        }
        return isLoginFormVisible();
    }

    /** Login with only username + password (no explicit location). */
    public void login(String baseUrl, String username, String password) {
        login(baseUrl, username, password, null);
    }

    /**
     * Login using the configured account: {@code -Ddevhis.user/-Ddevhis.pass} or {@code DEVHIS_USER/DEVHIS_PASS}.
     * No account is built in; throws when none is configured.
     */
    public void loginWithDefaults(String baseUrl) {
        String u = System.getProperty("devhis.user", System.getenv("DEVHIS_USER"));
        String p = System.getProperty("devhis.pass", System.getenv("DEVHIS_PASS"));
        if (u == null || u.isBlank() || p == null || p.isBlank())
            throw new IllegalStateException("No credentials configured: set -Ddevhis.user/-Ddevhis.pass (or DEVHIS_USER/DEVHIS_PASS)");
        login(baseUrl, u.trim(), p.trim(), null);
    }

    /** Manual login - open the URL and wait for the person to sign in, then press ENTER in the console. */
    public void loginManual(String url) {
        page.navigate(url);
        System.out.println("\n>>> Log in manually in the browser, then press ENTER here to continue...");
        try (Scanner scanner = new Scanner(System.in)) {
            scanner.nextLine();
        }
        page.waitForLoadState();
    }

    /** True while the sign-in form is on screen (not yet authenticated). */
    public boolean isLoginFormVisible() {
        try { return loginNameBox().first().isVisible(); } catch (Exception e) { return false; }
    }
}
