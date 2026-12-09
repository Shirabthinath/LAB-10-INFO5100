package proof.service;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.util.List;
import org.junit.Before;
import org.junit.Test;
import proof.model.RequestStatus;
import proof.model.RequestType;
import proof.model.User;
import proof.model.WorkRequest;
import proof.role.RoleType;

public class ReportServiceTest extends DatabaseTest {

    private final ReportService reports = new ReportService();

    private User safety;
    private User owner;
    private User student;

    @Before
    public void createPeople() {
        safety = seeded("safety_admin");
        owner = newUser("owner", RoleType.BUSINESS_OWNER, true);
        student = newUser("stud", RoleType.STUDENT, true);
    }

    private static void assertRejected(Runnable action, String messagePart) {
        try {
            action.run();
            fail("Expected a BusinessRuleException containing: " + messagePart);
        } catch (BusinessRuleException e) {
            assertTrue("Message was: " + e.getMessage(), e.getMessage().contains(messagePart));
        }
    }

    private WorkRequest reportFrom(User reporter, User about) {
        for (WorkRequest r : reports.listReports(safety)) {
            if (r.getSenderId() == reporter.getId() && r.getSubjectUserId() != null && r.getSubjectUserId() == about.getId()) {
                return r;
            }
        }
        throw new AssertionError("Report not found in the Trust and Safety queue");
    }

    @Test
    public void aReportLandsInTheTrustAndSafetyQueueAndCrossesEnterprises() {
        reports.send(owner, student.getId(), "Spam", "Pitch link did not match the project.");
        WorkRequest r = reportFrom(owner, student);
        assertEquals(RequestType.REPORT, r.getType());
        assertEquals(RequestStatus.PENDING, r.getStatus());
        assertEquals(safety.getId(), r.getReceiverId());
        assertEquals("Spam - Pitch link did not match the project.", r.getMessage());
        assertEquals(RoleType.STUDENT, r.getSubjectRole());
        assertEquals(student.getFullName(), r.getSubjectName());
    }

    @Test
    public void studentsCanReportOwnersToo() {
        reports.send(student, owner.getId(), "Harassment", "Rude messages after my pitch.");
        assertEquals(RoleType.BUSINESS_OWNER, reportFrom(student, owner).getSubjectRole());
    }

    @Test
    public void reportRulesAreEnforced() {
        assertRejected(() -> reports.send(owner, owner.getId(), "Spam", "Reporting myself by mistake."), "yourself");
        assertRejected(() -> reports.send(owner, student.getId(), "Not a reason", "Some details here."), "choose a reason");
        assertRejected(() -> reports.send(owner, student.getId(), "Spam", "abc"), "Details");
        assertRejected(() -> reports.send(owner, seeded("platform_admin").getId(), "Spam", "Reporting an admin."), "Admin accounts");
        assertRejected(() -> reports.send(owner, 999999, "Spam", "Reporting nobody at all."), "no longer exists");
        assertRejected(() -> reports.send(safety, student.getId(), "Spam", "Admins use the queue instead."), "not allowed");
    }

    @Test
    public void thePairCanOnlyBeReportedOnce() {
        reports.send(owner, student.getId(), "Spam", "Pitch link did not match the project.");
        assertRejected(() -> reports.send(owner, student.getId(), "Fake work", "Reporting the same person again."),
                "already reported");
        // a different reporter is fine
        User other = newUser("owner2", RoleType.BUSINESS_OWNER, true);
        reports.send(other, student.getId(), "Spam", "Same problem seen by someone else.");
    }

    @Test
    public void removingVerificationRestrictsTheStudentAndCanBeRestored() {
        reports.send(owner, student.getId(), "Fake work", "Not a student at all.");
        WorkRequest r = reportFrom(owner, student);
        assertTrue(reports.actionsFor(r).contains(ReportAction.REMOVE_VERIFICATION));
        assertTrue(reports.actionsFor(r).contains(ReportAction.DISABLE_ACCOUNT));

        reports.takeAction(safety, r.getId(), ReportAction.REMOVE_VERIFICATION, "Email is not a college address.");

        WorkRequest closed = reportFrom(owner, student);
        assertEquals(RequestStatus.APPROVED, closed.getStatus());
        assertEquals("Verification removed: Email is not a college address.", closed.getResolution());
        assertFalse(reload(student.getId()).isVerified());
        assertTrue(reload(student.getId()).isActive());
        LoginResult login = new AuthService().login(student.getUsername(), PASSWORD);
        assertTrue(login.isSuccess());
        assertTrue(login.getMessage().contains("Trust and Safety"));

        RestrictedAccount row = reports.listRestricted(safety).stream()
                .filter(a -> a.getUser().getId() == student.getId()).findFirst().get();
        assertEquals("Verification removed", row.getRestriction());
        assertEquals(closed.getId(), row.getReport().getId());

        reports.restore(safety, student.getId());
        assertTrue(reload(student.getId()).isVerified());
        assertFalse(reports.listRestricted(safety).stream().anyMatch(a -> a.getUser().getId() == student.getId()));
    }

    @Test
    public void disablingAnAccountStopsLoginAndCanBeRestored() {
        reports.send(student, owner.getId(), "Harassment", "Rude messages after my pitch.");
        WorkRequest r = reportFrom(student, owner);
        assertFalse(reports.actionsFor(r).contains(ReportAction.REMOVE_VERIFICATION)); // owners have no student verification

        reports.takeAction(safety, r.getId(), ReportAction.DISABLE_ACCOUNT, "");

        assertEquals("Account disabled", reportFrom(student, owner).getResolution());
        LoginResult blocked = new AuthService().login(owner.getUsername(), PASSWORD);
        assertFalse(blocked.isSuccess());
        assertTrue(blocked.getMessage().contains("disabled"));
        assertTrue(reports.listRestricted(safety).stream().anyMatch(a -> a.getUser().getId() == owner.getId()
                && a.getRestriction().equals("Account disabled")));

        reports.restore(safety, owner.getId());
        assertTrue(new AuthService().login(owner.getUsername(), PASSWORD).isSuccess());
    }

    @Test
    public void dismissingLeavesTheAccountAlone() {
        reports.send(owner, student.getId(), "Other", "Not sure about this one.");
        WorkRequest r = reportFrom(owner, student);
        reports.dismiss(safety, r.getId(), "Normal disagreement.");
        WorkRequest closed = reportFrom(owner, student);
        assertEquals(RequestStatus.REJECTED, closed.getStatus());
        assertEquals("No action: Normal disagreement.", closed.getResolution());
        assertTrue(reload(student.getId()).isVerified());
        assertTrue(reload(student.getId()).isActive());
    }

    @Test
    public void aReportCanOnlyBeDecidedOnceAndOnlyByItsReceiver() {
        reports.send(owner, student.getId(), "Spam", "Pitch link did not match the project.");
        WorkRequest r = reportFrom(owner, student);
        assertRejected(() -> reports.dismiss(owner, r.getId(), ""), "not allowed");
        assertRejected(() -> reports.takeAction(seeded("platform_admin"), r.getId(), ReportAction.DISABLE_ACCOUNT, ""), "not allowed");
        reports.dismiss(safety, r.getId(), "");
        assertRejected(() -> reports.dismiss(safety, r.getId(), ""), "already decided");
        assertRejected(() -> reports.takeAction(safety, r.getId(), ReportAction.DISABLE_ACCOUNT, ""), "already decided");
        assertTrue(reload(student.getId()).isActive());
    }

    @Test
    public void actionThatDoesNotFitTheAccountIsRefusedAndNothingChanges() {
        reports.send(student, owner.getId(), "Spam", "Looks like an advert, not a project.");
        WorkRequest r = reportFrom(student, owner);
        assertRejected(() -> reports.takeAction(safety, r.getId(), ReportAction.REMOVE_VERIFICATION, ""), "verified student");
        assertEquals(RequestStatus.PENDING, reportFrom(student, owner).getStatus());
        assertTrue(reload(owner.getId()).isActive());
    }

    @Test
    public void restrictedListOnlyForTrustAndSafety() {
        assertRejected(() -> reports.listRestricted(owner), "not allowed");
        assertRejected(() -> reports.restore(owner, student.getId()), "not allowed");
        assertRejected(() -> reports.listReports(student), "not allowed");
        List<RestrictedAccount> seededRestricted = reports.listRestricted(safety);
        assertTrue(seededRestricted.stream().anyMatch(a -> a.getUser().getUsername().equals("student_omar")));
    }
}
