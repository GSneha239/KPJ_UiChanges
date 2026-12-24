package com.kpj.tests.Ip;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.options.SelectOption;

/** Nursing Station > EMR Protocol (/nursing/emr-protocol) on the redesigned UI: list, New, name, gender, form, Save, then search the new template. A REAL template is created. */
public class EmrProtocolUiTest extends IpUiBase {

    public EmrProtocolUiTest() { super("NursingStation_EMRProtocol", "EMR Protocol", "/nursing/emr-protocol"); }

    @Override
    protected String area() { return "Nursing Station"; }

    @Override
    protected String description() { return "Open EMR Protocol, New: enter a template name, choose Gender and Form, Save, then search for the new template."; }

    private String toasts() { return String.join(" | ", page.locator(".toast:visible, .p-toast-message:visible").allInnerTexts()).replaceAll("\\s+", " ").trim(); }

    @Override
    protected void screen() {
        page.waitForTimeout(2000);
        check("Template list", "Look at the filters, Search, New and the list", "They are shown",
                "Heading=" + heading() + " | New=" + has("New") + " Search=" + has("Search") + " | Forms=" + page.locator("#emr-f-form option").allInnerTexts(), has("New") && has("Search"));

        page.locator("main#main button:visible").filter(new Locator.FilterOptions().setHasText("New")).first().click();
        page.waitForTimeout(2000);
        boolean form = page.locator("#emr-new-name").count() > 0;
        check("Click New", "Click New", "The New popup opens", form ? "Popup opened" : "Popup did not open", form);
        if (!form) return;

        String name = "EMR Auto " + new java.text.SimpleDateFormat("ddMM-HHmmss").format(new java.util.Date());
        page.locator("#emr-new-name").fill(name);
        check("Enter template name", "Type " + name, "The name is entered", "Template name=" + page.locator("#emr-new-name").inputValue(), page.locator("#emr-new-name").inputValue().equals(name));
        page.locator("#emr-new-gender").selectOption(new SelectOption().setLabel(System.getProperty("gender", "Female")));
        page.waitForTimeout(1000);
        String gender = chosen("emr-new-gender");
        pass("Select gender", "Choose the Gender", "A gender is selected", "Gender=" + gender);
        String frm = pick("emr-new-form");
        check("Select form", "Choose the Form", "A form is selected", frm.isEmpty() ? "No form to choose" : "Form=" + frm, !frm.isEmpty());

        page.locator("[role=dialog]:visible button:has-text('Save')").first().click();
        String said = "";
        for (int i = 0; i < 15 && said.isEmpty(); i++) { page.waitForTimeout(1000); said = toasts(); }
        String low = said.toLowerCase();
        boolean ok = (low.contains("succes") || low.contains("saved") || low.contains("added")) && !low.contains("error");
        check("Click Save", "Click Save", "A success message appears", said.isEmpty() ? "No message within 15 s. " + dialogText() : said, ok);
        page.waitForTimeout(2000);
        if (page.locator("[role=dialog]:visible").count() > 0) closeDialog();

        page.locator("#emr-f-name").fill(name);
        page.locator("main#main button:visible").filter(new Locator.FilterOptions().setHasText("Search")).first().click();
        page.waitForTimeout(3500);
        String body = page.locator("main#main").innerText().replaceAll("\\s+", " ");
        int at = body.indexOf("List of Template");
        check("Search the new template", "Type the name in Template and click Search", "The new template is listed",
                at >= 0 ? body.substring(at, Math.min(body.length(), at + 220)) : body, body.substring(Math.max(0, at)).contains(name));
        addSummary("Template", name);
        addSummary("Gender / Form", gender + " / " + frm);
        addSummary("Result", ok ? said : "Not confirmed");
    }
}
