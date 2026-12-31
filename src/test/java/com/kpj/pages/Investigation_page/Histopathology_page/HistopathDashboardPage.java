package com.kpj.pages.Investigation_page.Histopathology_page;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Histopathology &gt; Histopath Dashboard. Counts stay blank until Search is pressed. */
public class HistopathDashboardPage extends HistoScreen {

    public static final List<String> CARDS = List.of("No. of Order", "Completed Order", "Pending Order",
            "Collected Count", "Not Collected Count", "Grossing Done", "Sliding Done");
    public static final List<String> RESULT_COLUMNS = List.of("Test Name", "Result Entry", "Authenticated Test");

    public HistopathDashboardPage(Page page) { super(page); }

    @Override public String route() { return "/investigation/histo/dashboard"; }
    @Override public String heading() { return "Histopath Dashboard"; }

    public void patientType(String name) {
        main().getByRole(AriaRole.RADIO, new Locator.GetByRoleOptions().setName(name).setExact(true)).check();
    }

    public boolean sectionShown(String startsWith) {
        return main().getByRole(AriaRole.HEADING, new Locator.GetByRoleOptions()
                .setName(Pattern.compile("^" + startsWith))).count() > 0;
    }

    private Locator card(String name) {
        return main().getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions()
                .setName(Pattern.compile("(^|\\d\\s*)" + Pattern.compile("[.]").matcher(name).replaceAll("\\\\.") + "$"))).first();
    }

    /** Card name to its number; -1 while a card shows no number. */
    public Map<String, Integer> counts() {
        Map<String, Integer> out = new LinkedHashMap<>();
        for (String c : CARDS) {
            int v = -1;
            if (card(c).count() > 0) {
                Matcher m = Pattern.compile("\\d+").matcher(card(c).innerText().replace(c, ""));
                if (m.find()) v = Integer.parseInt(m.group());
            }
            out.put(c, v);
        }
        return out;
    }

    public List<String> resultHeaders() {
        List<String> out = new ArrayList<>();
        for (String s : main().locator("table th").allInnerTexts()) out.add(s.trim());
        return out;
    }

    public String resultText() { return main().locator("table").first().innerText().replaceAll("\\s+", " "); }

    public String bodyText() { return main().innerText().replaceAll("\\s+", " "); }

    public void searchAndWait() {
        search();
        page.waitForTimeout(5000);
    }
}
