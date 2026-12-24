package com.kpj.pages.AncillaryServices_page.CSSD_page;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Ancillary Services &gt; CSSD &gt; <b>Sterilization Machine Quality Control</b> in the redesigned application
 * ({@code /ancillary/cssd/machine-quality-control}, entry form {@code .../new}).
 *
 * <p>Confirmed on L2 (23/12/2026) without saving: New, the "Quality Template" and "Machine QC" tabs, the template drop-down, Add, the formatted
 * text box, Time, Machine. Save was never clicked, so what follows a Save (message, return to the list) is <b>not confirmed</b>.</p>
 */
public class SterilizationMachineQualityControl extends CssdScreen {

    public static final String ROUTE = "/ancillary/cssd/machine-quality-control";

    public SterilizationMachineQualityControl(Page page) { super(page); }

    @Override
    protected String routePath() { return ROUTE; }

    public boolean openForm() {
        try {
            button(main(), "New").click(click());
            page.waitForURL(Pattern.compile(".*" + ROUTE + "/new.*"), new Page.WaitForURLOptions().setTimeout(30000));
            tab("Quality Template").waitFor(new Locator.WaitForOptions().setTimeout(30000));
        } catch (Exception e) { return false; }
        page.waitForTimeout(1500);
        return true;
    }

    private Locator tab(String name) { return main().getByRole(AriaRole.TAB, new Locator.GetByRoleOptions().setName(Pattern.compile("^\\s*" + name))).first(); }

    public List<String> tabNames() { return main().getByRole(AriaRole.TAB).allInnerTexts(); }

    public boolean clickTab(String name) {
        tab(name).click(click());
        page.waitForTimeout(800);
        return "true".equals(tab(name).getAttribute("aria-selected"));
    }

    public String selectTemplate(String name) { return chooseOption(selectByLabel("Quality Template"), name); }

    private Locator editor() { return main().getByRole(AriaRole.TEXTBOX, new Locator.GetByRoleOptions().setName("Quality Template description")).first(); }

    public String editorText() { return editor().innerText().replaceAll("\\s+", " ").trim(); }

    /** Clicks Add (loads the template's text into the editor; nothing is saved). @return the editor's text */
    public String addTemplate() {
        button(main(), "Add").click(click());
        for (int i = 0; i < 20 && editorText().isEmpty(); i++) page.waitForTimeout(300);
        return editorText();
    }

    public boolean appendDetails(String details) {
        editor().click(click());
        page.keyboard().press("Control+End");
        page.keyboard().press("Enter");
        page.keyboard().insertText(details);
        page.waitForTimeout(500);
        return editorText().contains(details);
    }

    public String enterTime(String hhmm) {
        Locator box = main().getByLabel("Time", new Locator.GetByLabelOptions().setExact(true)).first();
        box.fill(hhmm);
        return box.inputValue();
    }

    public String selectMachine(String name) { return chooseOption(selectByLabel("Machine"), name); }

    public String selectTestType(String name) { return chooseOption(selectByLabel("Test Type"), name); }

    public boolean tickStatus(String label) {
        Locator radio = main().getByRole(AriaRole.RADIO, new Locator.GetByRoleOptions().setName(Pattern.compile("^\\s*" + label, Pattern.CASE_INSENSITIVE))).first();
        try { radio.check(new Locator.CheckOptions().setTimeout(8000)); } catch (Exception e) { return false; }
        return radio.isChecked();
    }

    /** Today's records on the list (which defaults to today). */
    public List<String> records() {
        await("/ancillary/cssd/[a-z-]+(/list|/records)?", () -> button(main(), "Search").click(click()));
        page.waitForTimeout(1500);
        List<String> out = new ArrayList<>();
        for (Map<String, String> r : gridRows()) out.add(String.join(" / ", r.values()));
        return out;
    }

    /** WRITE: saves the quality control record. Only called when the write steps are approved. @return the messages shown */
    public String save() {
        if (!writesApproved()) throw new IllegalStateException("write steps are not approved");
        clearMessages();
        button(main(), "Save").click(click());
        return String.join("; ", messages(6000));
    }
}
