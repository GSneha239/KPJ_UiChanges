package com.kpj.tests.Op_Page;

import com.kpj.core.DevHisBase;
import com.kpj.pages.newui.NewUi;

/** OP > Landing Page (/opd/landing): a view-only picture screen. */
public class LandingPageUiTest extends DevHisBase {

    public LandingPageUiTest() { super("Op_LandingPage"); }

    @org.junit.jupiter.api.Test
    void execute() { try { run(); } finally { stop(); } }

    @Override
    protected void body() {
        meta("OP - Landing Page", "OP > Landing Page", "View-only screen.");
        NewUi ui = new NewUi(page);
        ui.login(BASE, USER, PASS);
        step("Login", USER + " login", "Signed in", "Logged in as " + USER, "PASS");
        ui.go("/opd/landing");
        boolean opened = page.locator("main .landing").count() > 0;
        step("Open Landing Page", "OP > Landing Page", "Screen opens", page.url(), opened ? "PASS" : "FAIL");
        if (!opened) return;
        String image = String.valueOf(page.evaluate("async () => { const u=getComputedStyle(document.querySelector('main .landing')).backgroundImage.replace(/^url\\(\"|\"\\)$/g,''); const i=new Image(); i.src=u; try { await i.decode(); } catch(e) { return ''; } return i.naturalWidth+' x '+i.naturalHeight+' '+u; }"));
        step("Background image", "Look at the screen's picture", "The KPJ image loads", image.isEmpty() ? "Image did not load" : image, image.isEmpty() ? "FAIL" : "PASS");
        int controls = page.locator("main input, main select, main textarea, main button").count();
        step("View only", "Look for fields and buttons", "None", controls + " controls", controls == 0 ? "PASS" : "FAIL");
    }
}
