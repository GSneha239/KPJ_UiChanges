package com.kpj.pages.Investigation_page.Histopathology_page;

import com.kpj.pages.BasePage;
import com.microsoft.playwright.Download;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;

import com.microsoft.playwright.options.WaitForSelectorState;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.regex.Pattern;

/**
 * What the four Histopathology screens share on the redesigned nHIS UI: menu navigation (never a typed address, which signs
 * the user out), date boxes, messages, the write guard and the error log. Seen live on nhistestl2 on 29/30 Dec 2026.
 */
public abstract class HistoScreen extends BasePage {

    public static final DateTimeFormatter DMY = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final Pattern WRITE_URL = Pattern.compile("(?i)(iud|save|insert|update|delete|approve)");

    public final List<String> consoleErrors = new CopyOnWriteArrayList<>();
    public final List<String> apiFailures = new CopyOnWriteArrayList<>();
    public final List<String> postCalls = new CopyOnWriteArrayList<>();
    public final List<String> blockedCalls = new CopyOnWriteArrayList<>();
    private volatile boolean writesAllowed = false;
    private boolean watching = false;

    protected HistoScreen(Page page) { super(page); }

    public abstract String route();
    public abstract String heading();

    // ---- safety and evidence ------------------------------------------------

    /**
     * Records errors and, until {@link #allowWrites()}, aborts PUT / PATCH / DELETE and any POST whose address looks like a
     * save. The application's save addresses have not been observed, so this is a second line of defence only: the first is
     * that read-only runs never select a row.
     */
    public void watch() {
        if (watching) return;
        watching = true;
        page.onConsoleMessage(m -> { if ("error".equals(m.type())) consoleErrors.add(shorten(m.text())); });
        page.onPageError(e -> consoleErrors.add("Uncaught: " + shorten(String.valueOf(e))));
        page.onResponse(r -> { if (r.url().contains("/api/") && r.status() >= 400) apiFailures.add(r.status() + " " + path(r.url())); });
        page.route("**/api/**", route -> {
            String method = route.request().method().toUpperCase();
            String url = path(route.request().url());
            if ("POST".equals(method)) postCalls.add(url);
            boolean write = "PUT".equals(method) || "PATCH".equals(method) || "DELETE".equals(method)
                    || ("POST".equals(method) && WRITE_URL.matcher(url).find() && !url.toLowerCase().contains("/auth"));
            if (write && !writesAllowed) { blockedCalls.add(method + " " + url); route.abort(); }
            else route.resume();
        });
    }

    public void allowWrites() { writesAllowed = true; }
    public void blockWrites() { writesAllowed = false; }

    private static String path(String url) { return url.replaceAll("^https?://[^/]+", "").replaceAll("\\?.*$", ""); }
    private static String shorten(String s) { s = s == null ? "" : s.replaceAll("\\s+", " "); return s.length() > 200 ? s.substring(0, 200) : s; }

    // ---- menu navigation ------------------------------------------------------

    public boolean signedOut() { return page.url().contains("/login"); }

    private boolean menuOpen() {
        return Boolean.TRUE.equals(page.evaluate("() => { const a = document.querySelector('aside'); if (!a) return false;"
                + " const b = a.getBoundingClientRect(); return !a.classList.contains('mini') && b.width >= 200 && b.right > 8; }"));
    }

    /** Opens the drawer, also when it is collapsed to the icon rail. */
    private void openMenu() {
        for (int i = 0; i < 3 && !menuOpen(); i++) {
            page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Toggle menu")).first().click();
            page.waitForTimeout(800);
        }
        Locator search = page.locator("input[placeholder='Search menu']").first();
        if (search.isVisible() && !search.inputValue().isEmpty()) search.fill("");
    }

    private void expand(String name) {
        // module buttons can carry a count after the name
        Locator entry = page.locator("aside nav button[aria-expanded]").filter(new Locator.FilterOptions()
                .setHasText(Pattern.compile("^\\s*" + name + "\\s*\\d*\\s*$"))).first();
        entry.waitFor(new Locator.WaitForOptions().setTimeout(15000));
        if (!"true".equals(entry.getAttribute("aria-expanded"))) entry.click();
        page.waitForTimeout(400);
    }

    /** Investigation &gt; Lab &gt; Histopathology &gt; this screen, by real clicks. Returns "" when the screen is shown. */
    public String openFromMenu() {
        if (signedOut()) return "The session is signed out";
        openMenu();
        expand("Investigation");
        expand("Lab");
        expand("Histopathology");
        page.locator("aside nav a[href='" + route() + "']").first().click();
        page.waitForURL(u -> u.replaceAll("[?#].*$", "").endsWith(route()), new Page.WaitForURLOptions().setTimeout(30000));
        try { title().waitFor(new Locator.WaitForOptions().setTimeout(30000)); }
        catch (Exception e) { return "The heading '" + heading() + "' did not appear"; }
        page.waitForTimeout(1500);
        return "";
    }

    protected Locator main() { return page.locator("main").first(); }

    public Locator title() {
        return main().getByRole(AriaRole.HEADING, new Locator.GetByRoleOptions().setName(heading()).setExact(true)).first();
    }

    // ---- controls ---------------------------------------------------------------

    public Locator field(String label) { return main().getByLabel(label, new Locator.GetByLabelOptions().setExact(true)).first(); }

    public Locator button(String name) {
        return main().getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName(name).setExact(true)).first();
    }

    public boolean shown(Locator l) { return l.count() > 0 && l.first().isVisible(); }

    /**
     * Chooses a date (dd/MM/yyyy) in the calendar of a date box and returns what the box shows afterwards. The boxes are
     * read-only on this UI, so typing into them is not possible.
     */
    public String pickDate(String label, String value) {
        Locator box = field(label);
        String current = box.inputValue();
        if (value.equals(current)) return current;
        LocalDate target = LocalDate.parse(value, DMY);
        YearMonth shown = current.isEmpty() ? YearMonth.from(hospitalToday()) : YearMonth.from(LocalDate.parse(current, DMY));
        box.click();
        Locator calendar = page.getByRole(AriaRole.DIALOG, new Page.GetByRoleOptions().setName("Choose Date"));
        calendar.waitFor(new Locator.WaitForOptions().setTimeout(8000));
        long months = ChronoUnit.MONTHS.between(shown, YearMonth.from(target));
        String arrow = months < 0 ? "Previous Month" : "Next Month";
        for (long i = 0; i < Math.abs(months); i++) {
            calendar.getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName(arrow)).click();
            page.waitForTimeout(250);
        }
        Locator cells = calendar.locator("[role='grid'] td");
        List<String> days = new ArrayList<>();
        for (String s : cells.allInnerTexts()) days.add(s.trim());
        int first = days.indexOf("1");   // the cells before it belong to the previous month
        cells.nth(first + target.getDayOfMonth() - 1).locator("span").first().click();
        try { calendar.waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.HIDDEN).setTimeout(5000)); }
        catch (Exception ignore) { page.keyboard().press("Escape"); }
        page.waitForTimeout(400);
        return box.inputValue();
    }

    private static final Pattern RANGE_MESSAGE = Pattern.compile("To Date should (be greater than|not be less than) From Date");

    /** The date-range message that is showing (waits up to the time given), or "" when none shows. */
    public String rangeMessage(int ms) {
        try {
            Locator m = page.getByText(RANGE_MESSAGE).first();
            m.waitFor(new Locator.WaitForOptions().setTimeout(ms));
            return m.innerText().trim();
        } catch (Exception e) { return ""; }
    }

    public void search() {
        button("Search").click();
        page.waitForTimeout(500);
    }

    /** True when a message with exactly this text shows within the time. */
    public boolean message(String text, int ms) {
        try {
            page.getByText(text, new Page.GetByTextOptions().setExact(true)).first().waitFor(new Locator.WaitForOptions().setTimeout(ms));
            return true;
        } catch (Exception e) { return false; }
    }

    /** Waits for an earlier message with this text to go, so the next check does not read it again. */
    public void messageGone(String text) {
        try {
            page.getByText(text, new Page.GetByTextOptions().setExact(true)).first()
                    .waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.HIDDEN).setTimeout(12000));
        } catch (Exception ignore) { }
    }

    public void settle() { page.waitForTimeout(3000); }

    /** File name of the download the button starts, or "" when none starts. */
    public String download(String name) {
        try {
            Download d = page.waitForDownload(new Page.WaitForDownloadOptions().setTimeout(10000), () -> button(name).click());
            return d.suggestedFilename();
        } catch (Exception e) { return ""; }
    }

    public List<String> missing(List<String> labels, boolean buttons) {
        List<String> out = new ArrayList<>();
        for (String s : labels) if (!shown(buttons ? button(s) : field(s))) out.add(s);
        return out;
    }

    public static final String HOSPITAL_ZONE = "Asia/Kuala_Lumpur";

    /** Today on the hospital's clock, whatever the clock of the computer running the test. */
    public static LocalDate hospitalToday() {
        String zone = System.getProperty("devhis.timezone", "").trim();
        return LocalDate.now(ZoneId.of(zone.isEmpty() ? HOSPITAL_ZONE : zone));
    }

    public static String today(int minusDays) { return hospitalToday().minusDays(minusDays).format(DMY); }
}
