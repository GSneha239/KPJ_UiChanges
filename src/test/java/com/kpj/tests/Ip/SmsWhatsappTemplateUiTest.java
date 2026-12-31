package com.kpj.tests.Ip;

/** Application Configuration > General > SMS/WhatsApp Template on the redesigned UI. Creates a real record. */
public class SmsWhatsappTemplateUiTest extends GeneralMasterUiBase {

    public SmsWhatsappTemplateUiTest() { super("ApplicationConfiguration_General_SmsWhatsappTemplate", "SMS/WhatsApp Template", "/config/general/sms-templates"); }

    @Override
    protected void screen() {
        if (!checkList() || !openAdd("#ge-smscode")) return;
        String code = type("#ge-smscode", "SW" + stamp), name = type("#ge-smstemplatename", "Auto SMS Template " + stamp);
        String message = type("#ge-smsdescrption", "Automated template remark " + stamp);
        check("Enter code, template name and message", "Type the Code, Template Name and Message", "All three are entered", code + " / " + name + " / " + message,
                !code.isEmpty() && !name.isEmpty() && !message.isEmpty());
        com.microsoft.playwright.Locator sms = page.getByLabel("SMS", new com.microsoft.playwright.Page.GetByLabelOptions().setExact(true));
        sms.check();
        check("Tick the SMS checkbox", "Tick SMS", "The checkbox is ticked", "SMS", sms.isChecked());
        submit();
        verifyStored("Code", code, "Code", code, "Template Name", name, "Message", message);
    }
}
