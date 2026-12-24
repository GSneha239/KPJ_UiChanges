package com.kpj.tests.AncillaryServices_page.UserFeedback_page;

import com.kpj.tests.AncillaryServices_page.MaintenanceTestBase;
import com.kpj.pages.AncillaryServices_page.UserFeedback_page.UserFeedbackListPage;
/** Ancillary Services &gt; User Feedback List: Add, select a user, choose the template, answer, Save, Back, Search. -Duf.user= (KPJ0191), -Duf.name= (first name searched), -Duf.template=. */
public class UserFeedbackList extends MaintenanceTestBase {

    public UserFeedbackList() { super("AncillaryServices_UserFeedbackList"); }

    public static void main(String[] args) { new UserFeedbackList().runTest(); }

    @org.junit.jupiter.api.Test
    void execute() { runTest(); }

    @Override
    protected void body() {
        start("Ancillary Services - User Feedback List", "Ancillary Services > User Feedback List", "Add, user, template, answers, Save, Back, Search.");
        UserFeedbackListPage s = new UserFeedbackListPage(page);
        if (!open(s, "User Feedback List")) return;
        if (!check("Click Add", "Click Add", "The Add User Feedback form opens", s.add(), s.route())) return;
        String user = s.selectUser(System.getProperty("uf.name", "a"), System.getProperty("uf.user", "KPJ0191"));
        if (!check("Select the user", "Search user, Search, Select", "The user is filled in", !user.isEmpty(), user.isEmpty() ? "No user could be selected" : user)) return;
        String template = s.chooseAny("Feedback Template", System.getProperty("uf.template", "User Feedback Test Template"), 0);
        if (!check("Select the Feedback Template", "Choose the Feedback Template", "A template is selected", !template.isEmpty(), template.isEmpty() ? "No template offered" : template)) return;
        String answer = "QA feedback " + java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("ddMMyy HHmmss"));
        if (!check("Fill in the feedback", "Type the answer after the questions", "The text is accepted", s.answer(answer), answer)) return;
        saveStep(s, "Click Save", "Save the feedback", () -> s.submit(page.locator("main").first(), "Save"));
        s.clickButton(page.locator("main").first(), "Back");
        check("Back to the list", "Click Back", "The list is shown", s.onList(), s.route());
        String today = java.time.LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        s.enter("From Date", today);
        s.enter("To Date", today);
        s.search();
        if (!write || !failed.isEmpty()) { not("NOT RUN", "Verify the saved feedback", "Find the record in the list", "The record is listed", "nothing was saved"); return; }
        check("Verify the saved feedback", "Search today's list", "The list shows the template used", s.listContains(template), "List searched for " + template);
    }
}
