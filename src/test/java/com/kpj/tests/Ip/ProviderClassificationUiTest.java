package com.kpj.tests.Ip;

/** Application Configuration > General > Provider Classification on the redesigned UI. Creates a real record. */
public class ProviderClassificationUiTest extends GeneralMasterUiBase {

    public ProviderClassificationUiTest() { super("ApplicationConfiguration_General_ProviderClassification", "Provider Classification", "/config/general/provider-classifications"); }

    @Override
    protected void screen() {
        if (!checkList() || !openAdd("#ge-Code")) return;
        String code = type("#ge-Code", "PC" + stamp), name = type("#ge-Description", "Auto Provider Class " + stamp);
        check("Enter code and provider classification", "Type the Code and Provider Classification", "Both are entered", code + " / " + name, !code.isEmpty() && !name.isEmpty());
        java.util.List<String> service = cascade("Service");
        check("Select service", "Choose the Service", "A service is selected", service == null ? "No service to choose" : service.get(0), service != null);
        submit();
        verifyStored("Code", code, "Code", code, "Provider Classification", name, "Service", service == null ? "" : service.get(0));
    }
}
