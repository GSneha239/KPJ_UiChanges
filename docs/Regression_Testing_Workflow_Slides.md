# Slide content: nHIS screen-level regression testing workflow

Prepared 29 Nov 2026. Remove the "Presenter note" lines before putting text on slides.

Tags: **[Confirm]** = I found no evidence for this in the sources checked. Confirm it with the team before presenting.

---

## Slide 1: Title
**Screen-Level Regression Testing for KPJ nHIS**
Project Blue Whale · AI-assisted Playwright automation · from manual walkthrough to post-deployment report

## Slide 2: Project context
- nHIS: new Hospital Information System for KPJ Healthcare
- 3 hospitals: Damansara Specialist, KPJ Klang Specialist, KPJ Kuala Selangor Specialist
- 18 functional modules
- Web application: ASP.NET MVC 5, AngularJS 1.x, SQL Server

Presenter note: modules and hospitals come from the M1 FSD (v1.6) in Cortex One. The technology stack comes from HMS agent descriptions, not Cortex.

## Slide 3: Why regression testing, and why per screen
- Each new build can break a screen that worked before
- Rechecking hundreds of screens by hand is slow and uneven
- One script per screen shows which page and which step failed
- Real example: a build on 15 Oct rejected a save with "Please Enter Days !", a new mandatory field on Multiple Appointment Booking (the unchanged script passed again on 22 Oct)

## Slide 4: End-to-end workflow (one diagram)
1. Understand the screen (manual testing)
2. Generate the script with AI and Playwright MCP
3. Run and verify on the test environment
4. Analyse failures
5. Report application defects to developers
6. Push scripts to GitHub
7. Package and copy to the remote desktop
8. Deployment of the new build **[Confirm]**
9. Run regression after deployment
10. Review reports, then fix, report or re-run (loop to step 4)

## Slide 5: Step 1, understand the screen manually
- Open the screen from the menu, as a user would
- Walk the full flow: open, search or New, fill, save, verify
- Note mandatory fields, dropdown dependencies, popups, new tabs and success or error messages
- Decide the expected result of each step
- Check whether the screen creates data or is view-only
- Output: an ordered list of steps, test data and expected results

## Slide 6: Step 2, generate the script with MCP
- Tools: Claude Code (AI agent) and the Playwright MCP server, which lets the agent control a browser
- Ways to give the agent the workflow:
  - **Prompt file:** written steps and test data (`prompts/TC01` to `TC03`)
  - **Record and replay:** the tester performs the flow in Claude's built-in browser while an injected script records clicks and typing. The tester signs in. Some dropdown picks may need confirming.
  - **Read-only probe:** a separate browser inspects the screen's fields and buttons
- Output: a **page object** (locators and actions) and a **test** (steps and checks), in Java
- New records get new names and remarks, not copies of the tester's typed text

## Slide 7: Framework and technical design
| Item | Detail |
|---|---|
| Language and build | Java 21, Maven |
| Automation | Playwright for Java 1.40.0, JUnit 5.10.2 |
| Pattern | Page Object Model: `pages/` and `tests/`, grouped by menu module |
| Shared core | `DevHisBase` (login, helpers, steps, screenshots), `HtmlReport`, `ReportAggregator` |
| Size (local checkout) | 534 Java files under `tests/`, 537 under `pages/` |
| Also in the repo | A separate TypeScript Playwright suite (`playwright-ts/`) |

Special handling for nHIS screens: select2 dropdowns, ui-grid tables, "Do You Want To Save" dialogs, short-lived toast messages, signature pads, and reports that open in new tabs.

Presenter note: file counts are not screen counts or test case counts.

## Slide 8: Screen coverage
- 593 screens in the devhis menu (20 Nov)
- 518 marked covered, 75 left out (about 87% covered)
- Covered means a script exists, or the screen is view-only and the team decided it needs none. It does not mean the script passes.
- Largest group: Application Configuration, 323 of 328
- Biggest gaps: Ancillary Services (23), Billing (15), Investigation (12)

## Slide 9: Step 3, run and verify the new script
- Compile, then run only the new screen against the test environment
- Every step records: description, expected, actual, PASS / FAIL / MANUAL and a screenshot
- Check that the saved record appears in the list
- A report must fail if it does not open, shows an error, is the wrong report or has no records (Report Console rule)
- Check that a PASS is real: a loose text match once gave a false pass
- Fix and re-run until the script is reliable

## Slide 10: Step 4, analyse failures
- **Failure Analysis Agent:** read-only. It gives each failed step a category and a recommended owner.
- Categories include: application bug, missing test data, dropdown or button failure, locator failure, validation, environment, authentication, network, script issue, unknown
- Owners: Developer, Manual Tester/QA, Automation Tester, DevOps or Admin team
- **Self-Healing Agent:** only for eligible script failures
  - Proposes a fix, then **stops for human approval**
  - After approval: backup, patch, compile, re-test, then keep or roll back
- Automatic analysis after supported runs never applies a change

Presenter note: automatic analysis needs the source code and Maven. A machine with only the JAR skips it. Some older runners and direct JAR runs are not covered. The shared guide also says the old JAR captured no detailed failure evidence; I did not check whether the 11 Nov JAR does.

## Slide 11: Step 5, report defects to developers
- First separate **script, data or environment problems** from **application defects**
- Re-run once to rule out a temporary failure
- A defect report should have: screen and menu path, environment and build number, steps, test data, expected and actual result, screenshot or report, date
- Track in TMS **[Confirm: that automation failures are raised in TMS, by whom, and through which channel]**
- TMS statuses that exist: Development, Pending Code Review, Internal Testing, Pending Internal Release, Pending QA Release, QA Testing In Progress, Reopen-Internal, Reopen-QA, FAT testing in Progress, UAT, Pending Production Release, Closed
- After the fix: re-run the same screen script, then close or reopen

Presenter note: the statuses are real TMS values across projects. The list is not a verified workflow order. Examples seen in testing: "Request MRD File" gave no response (30 Sep, treated as an app or backend issue) and login returned HTTP 500 on build .488 (18 Nov). I found nothing showing whether either was raised.

## Slide 12: Step 6, team collaboration on GitHub
- One shared repository; team members push their screen scripts regularly, with dated or descriptive commit messages
- History: starts 28 Aug 2026, commits on 29 different days up to 27 Nov
- Suggested daily routine: pull, merge carefully, compile, run changed scripts, commit, push
- Keep working fixes when merging; combine both sides instead of overwriting
- Not committed: JAR files, `Executables/`, build output and test reports

Presenter note: the routine is a recommendation. Review before merging matters: one past commit removed 20 files, which were restored later.

## Slide 13: Step 7, package and move to the remote desktop
- Build one runnable file: `mvn -Pshaded -DskipTests package`
- Package: the JAR, the `.bat` runners and `HOW-TO-RUN.txt`
- **The JAR is not stored in GitHub.** Pushing code does not update it. Either copy the new JAR to the remote desktop, or build it there from the pulled source.
- Remote desktop needs: JDK 21, network or VPN access to the environment, internet for the first Chromium download
- Maven is not needed to run the tests; it is needed to build and for automatic failure analysis
- Back up the old JAR before replacing it

**[Confirm: how files reach the remote desktop, and who does it]**

Presenter note: the JAR copies in this checkout are dated 11 Nov. Scripts added or changed after that are not in them until you rebuild.

## Slide 14: Step 8, CI/CD and deployment
What exists today:
- Runners return an exit code: **0 = all steps passed, 1 = failures** (also written to `aggregate-exit.txt`), so a pipeline can use it as a gate

What I did not find:
- No Jenkinsfile, GitHub Actions workflow or other pipeline file in the repository
- No document on automatic deployment or automatic test triggering (one Cortex One search; not exhaustive)

Label this slide **"Current: manual trigger. Target: CI/CD"** **[Confirm]**

Proposed target: push → build and compile → build JAR → deploy the application → smoke test → regression run → publish reports → notify team → block or approve the release

Presenter note: application deployment and test-script delivery are separate things. Do not call copying scripts to the remote desktop a "deployment pipeline" unless one exists. HMS pipeline agents (pre-commit, CI, PR review, deployment) are described in this session's tooling, but I found nothing showing this project uses them.

## Slide 15: Step 9, post-deployment regression
- Confirm deployment is finished and note the build number
- Check login and master data first (smoke check)
- Choose the scope by double-clicking or calling a runner:

| Scope | Runner |
|---|---|
| 6 core screens | `run-core-flows-<env>.bat` |
| One module | `run-<module>-<env>.bat` |
| One screen | `run.bat <package.ClassName>` (devhis; also `run-klg`, `run-dsh`, `run-nhistest`) |
| Main modules in one run | `run.bat` |

- Environments: devhis, KLG QA, DSH QA, NHIS Test
- 14 modules each have runners for all 4 environments
- **Tests create and change data. Run only on test environments.**

Presenter note: `run.bat` has a fixed list of 13 packages. Do not describe it as every screen without checking that list against the test folders. A KS core-flows runner also exists.

## Slide 16: Step 10, test reports
- **Per-screen HTML report:** summary, step table (expected, actual, status) and screenshots
- **Failed-steps summary:** page, failed step, expected result, actual reason; the current source also groups failures by category and lists pages that could not be opened
- **Exit result:** 0 or 1
- Location: `test-output-<module>-<env>/reports/`, with the summary in the folder above

Presenter note: the shared guide calls the summary `FAILED_STEPS.html`. The current source writes `SUMMARY_REPORT.html`. Check which one your rebuilt JAR produces. Add two screenshots here: one per-screen report and one summary. Hide patient data, account details and passwords.

## Slide 17: Review the results and close the loop
| Finding | Owner | Action |
|---|---|---|
| Application defect | Developer | Raise it, then re-test after the fix |
| Script or locator out of date | Automation tester | Fix or heal with approval, re-run, push |
| Missing or wrong test data | QA | Correct the data, re-run |
| Environment, login or network | DevOps or Admin | Restore, re-run |
| Unknown | QA | Investigate manually |

Sign-off: scope run, build number, passed, failed, manual, open defects, decision **[Confirm approver]**

## Slide 18: Challenges and lessons
- The application changes between builds
- Results depend on test data: no vacant bed or no eligible record
- Master data differs between environments
- Sessions expire, and slow screens cause timeouts
- A green result needs checking: a mistyped test name once ran nothing and showed success (fixed in the runner)

## Slide 19: Next steps (proposed)
1. Automate the trigger after deployment (CI/CD)
2. Rebuild the JAR as part of each release
3. Cover the 75 left-out screens, by priority
4. Agree one defect-reporting template and TMS flow
5. Move passwords out of scripts into protected settings
6. Keep a pass-rate trend across builds

## Slide 20: Summary
Understand → Script → Verify → Analyse → Report → Push → Deliver → Deploy → Regress → Review

---

# Before presenting
1. **Passwords:** 24 tracked `.bat` and `.txt` files contain a `devhis.pass=` setting, and runners and prompt files show passwords in plain text. Do not screenshot them. Ask the team to move and change these passwords, and check who can see the repository.
2. **README:** `README.md` still has unresolved Git merge conflict markers.
3. **Confirm with the team:**
   - How application builds are deployed, and by whom
   - Whether any CI/CD tool is used or only planned
   - How scripts or the JAR reach the remote desktop
   - Whether runs after deployment are started by hand or on a schedule
   - Where defects are raised, and who follows them up
   - Whether pushes really happen daily
4. **Numbers:** this file has no pass rate. Take one from a fresh run and show its date and build number.
