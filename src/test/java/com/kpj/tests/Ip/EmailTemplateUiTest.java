package com.kpj.tests.Ip;

/** Application Configuration > General > E-mail Template on the redesigned UI. Creates a real record. */
public class EmailTemplateUiTest extends GeneralMasterUiBase {

    public EmailTemplateUiTest() { super("ApplicationConfiguration_General_EmailTemplate", "E-mail Template", "/config/general/email-templates"); }

    @Override
    protected void screen() {
        if (!checkList() || !openAdd("#et-code")) return;
        String code = type("#et-code", "AUTO_" + stamp), name = type("#et-name", "Auto Template " + stamp), subject = type("#et-sub", "Auto Subject " + stamp);
        check("Enter code, template name and subject", "Type the Code, Template Name and Subject", "All three are entered", code + " / " + name + " / " + subject,
                !code.isEmpty() && !name.isEmpty() && !subject.isEmpty());
        com.microsoft.playwright.Locator editor = page.locator("main [contenteditable=true]").first();
        editor.click();
        editor.pressSequentially("Automated test message " + stamp);
        String body = editor.innerText().trim();
        check("Enter the message", "Type into the Message editor", "The message holds the text", body, body.contains("Automated test message " + stamp));
        submit("Save");
        verifyStored("Code", code, "Code", code, "Template Name", name, "Subject", subject);
    }
}
