package proof.service;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.junit.Before;
import org.junit.Test;
import proof.model.Project;
import proof.model.ProjectStatus;
import proof.model.RequestStatus;
import proof.model.RequestType;
import proof.model.User;
import proof.model.WorkRequest;
import proof.role.RoleType;

/** The whole business flow: post, approve, pitch, hire, accept or decline, complete and rate. */
public class ProjectAndHiringFlowTest extends DatabaseTest {

    private final ProjectService projects = new ProjectService();
    private final PitchService pitches = new PitchService();

    private User admin;
    private User owner;
    private User student;

    @Before
    public void createPeople() {
        // runs after requireDatabase() in the base class, so the database is known to be up here
        admin = seeded("platform_admin");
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

    private Project postAndApprove() {
        Project p = projects.post(owner, "Test landing page", "A one page site for a small bakery.", "800");
        WorkRequest posting = postingFor(p.getId());
        projects.decide(admin, posting.getId(), true);
        return p;
    }

    private WorkRequest postingFor(int projectId) {
        for (WorkRequest r : projects.listPostings(admin)) {
            if (r.getProjectId() != null && r.getProjectId() == projectId) {
                return r;
            }
        }
        throw new AssertionError("The POSTING request for project " + projectId + " should be in the admin's queue");
    }

    private WorkRequest pitchOf(User s, int projectId) {
        for (WorkRequest r : pitches.listPitchesForProject(owner, projectId)) {
            if (r.getSenderId() == s.getId()) {
                return r;
            }
        }
        throw new AssertionError("No pitch from " + s.getUsername());
    }

    private ProjectStatus statusOf(int projectId) {
        for (Project p : projects.listMine(owner)) {
            if (p.getId() == projectId) {
                return p.getStatus();
            }
        }
        throw new AssertionError("Project not found");
    }

    // ---------- posting and approval ----------

    @Test
    public void postingCreatesAPendingProjectAndARequestInTheAdminsQueue() {
        Project p = projects.post(owner, "Test landing page", "A one page site for a small bakery.", "$800");
        assertEquals(ProjectStatus.PENDING, p.getStatus());
        assertEquals(0, new BigDecimal("800.00").compareTo(p.getBudget()));
        WorkRequest posting = postingFor(p.getId());
        assertEquals(RequestType.POSTING, posting.getType());
        assertEquals(RequestStatus.PENDING, posting.getStatus());
        assertEquals(owner.getId(), posting.getSenderId());
        assertEquals(admin.getId(), posting.getReceiverId());
    }

    @Test
    public void invalidProjectInputIsRejected() {
        assertRejected(() -> projects.post(owner, "ab", "A one page site for a small bakery.", "800"), "Title");
        assertRejected(() -> projects.post(owner, "Good title", "short", "800"), "Description");
        assertRejected(() -> projects.post(owner, "Good title", "A one page site for a small bakery.", "-1"), "Budget");
        assertEquals(0, projects.listMine(owner).size());
    }

    @Test
    public void onlyBusinessOwnersCanPost() {
        assertRejected(() -> projects.post(student, "Good title", "A one page site for a small bakery.", "800"), "not allowed");
        assertRejected(() -> projects.post(admin, "Good title", "A one page site for a small bakery.", "800"), "not allowed");
    }

    @Test
    public void approvingOpensTheProjectToStudents() {
        Project p = postAndApprove();
        assertEquals(ProjectStatus.APPROVED, statusOf(p.getId()));
        assertTrue(projects.listOpen().stream().anyMatch(o -> o.getId() == p.getId()));
        assertEquals(RequestStatus.APPROVED, postingFor(p.getId()).getStatus());
    }

    @Test
    public void rejectingClosesTheProjectAndItCanBeEditedAndResubmitted() {
        Project p = projects.post(owner, "Test landing page", "A one page site for a small bakery.", "800");
        projects.decide(admin, postingFor(p.getId()).getId(), false);
        assertEquals(ProjectStatus.REJECTED, statusOf(p.getId()));
        assertFalse(projects.listOpen().stream().anyMatch(o -> o.getId() == p.getId()));

        projects.update(owner, p.getId(), "Test landing page v2", "A clearer description of the bakery site.", "900");
        assertEquals(ProjectStatus.PENDING, statusOf(p.getId()));
        assertEquals(RequestStatus.PENDING, postingFor(p.getId()).getStatus());
    }

    @Test
    public void aDecisionCanOnlyBeMadeOnce() {
        Project p = projects.post(owner, "Test landing page", "A one page site for a small bakery.", "800");
        int requestId = postingFor(p.getId()).getId();
        projects.decide(admin, requestId, true);
        assertRejected(() -> projects.decide(admin, requestId, false), "already decided");
    }

    @Test
    public void onlyThePlatformAdminCanDecide() {
        Project p = projects.post(owner, "Test landing page", "A one page site for a small bakery.", "800");
        int requestId = postingFor(p.getId()).getId();
        assertRejected(() -> projects.decide(owner, requestId, true), "not allowed");
        assertRejected(() -> projects.decide(student, requestId, true), "not allowed");
        assertEquals(ProjectStatus.PENDING, statusOf(p.getId()));
    }

    @Test
    public void anApprovedProjectCannotBeEditedButCanBeDeleted() {
        Project p = postAndApprove();
        assertRejected(() -> projects.update(owner, p.getId(), "New title", "A new description for the project.", "100"),
                "waiting for approval or was rejected");
        projects.delete(owner, p.getId());
        assertEquals(0, projects.listMine(owner).size());
    }

    @Test
    public void ownersCannotTouchEachOthersProjects() {
        Project p = projects.post(owner, "Test landing page", "A one page site for a small bakery.", "800");
        User other = newUser("owner2", RoleType.BUSINESS_OWNER, true);
        assertRejected(() -> projects.update(other, p.getId(), "Stolen", "Trying to change someone else's project.", "1"), "not your project");
        assertRejected(() -> projects.delete(other, p.getId()), "not your project");
    }

    @Test
    public void chartCountsAddUpToAllProjects() {
        postAndApprove();
        Map<ProjectStatus, Integer> counts = projects.countByStatus();
        int total = 0;
        for (ProjectStatus s : ProjectStatus.values()) {
            assertNotNull(counts.get(s));
            total += counts.get(s);
        }
        assertTrue(total >= 1);
        assertTrue(counts.get(ProjectStatus.APPROVED) >= 1);
    }

    // ---------- pitching ----------

    @Test
    public void aVerifiedStudentCanPitchAnApprovedProjectOnce() {
        Project p = postAndApprove();
        int id = pitches.sendPitch(student, p.getId(), "I built a prototype of this page.", "https://example.com/proto");
        assertTrue(id > 0);
        WorkRequest pitch = pitchOf(student, p.getId());
        assertEquals(RequestStatus.PENDING, pitch.getStatus());
        assertEquals(owner.getId(), pitch.getReceiverId());
        assertEquals("https://example.com/proto", pitch.getLink());
        assertTrue(pitch.isSenderVerified());
        assertEquals(1, pitches.listMyPitches(student).size());
        assertRejected(() -> pitches.sendPitch(student, p.getId(), "Sending the same pitch again.", "https://example.com/x"),
                "already sent a pitch");
    }

    @Test
    public void pitchRulesAreEnforced() {
        Project pending = projects.post(owner, "Test landing page", "A one page site for a small bakery.", "800");
        Project open = postAndApprove();
        User unverified = newUser("unver", RoleType.STUDENT, false);
        assertRejected(() -> pitches.sendPitch(student, pending.getId(), "Pitching an unapproved project.", "https://example.com/x"),
                "not open");
        assertRejected(() -> pitches.sendPitch(unverified, open.getId(), "I am not verified, but pitching.", "https://example.com/x"),
                "verification was removed");
        assertRejected(() -> pitches.sendPitch(student, open.getId(), "short", "https://example.com/x"), "Message");
        assertRejected(() -> pitches.sendPitch(student, open.getId(), "A proper message for the owner.", "not-a-link"), "http://");
        assertRejected(() -> pitches.sendPitch(owner, open.getId(), "Owners cannot pitch projects.", "https://example.com/x"),
                "not allowed");
    }

    @Test
    public void aStudentWhoLosesVerificationAfterLoginCannotPitch() {
        Project p = postAndApprove();
        User stale = student; // the User object the screen still holds says verified = true
        db.read("unverify", conn -> {
            userDao.setVerified(conn, student.getId(), false);
            return null;
        });
        assertTrue(stale.isVerified());
        assertRejected(() -> pitches.sendPitch(stale, p.getId(), "Pitching with a stale session.", "https://example.com/x"),
                "verification was removed");
    }

    @Test
    public void ownerCanRejectAPitch() {
        Project p = postAndApprove();
        pitches.sendPitch(student, p.getId(), "I built a prototype of this page.", "https://example.com/proto");
        WorkRequest pitch = pitchOf(student, p.getId());
        pitches.rejectPitch(owner, pitch.getId());
        assertEquals(RequestStatus.REJECTED, pitchOf(student, p.getId()).getStatus());
        assertRejected(() -> pitches.hire(owner, pitch.getId(), "800"), "pending pitch");
    }

    // ---------- hiring ----------

    @Test
    public void hiringRunsTheWholeFlowInOneStep() {
        Project p = postAndApprove();
        User other = newUser("stud2", RoleType.STUDENT, true);
        pitches.sendPitch(student, p.getId(), "I built a prototype of this page.", "https://example.com/proto");
        pitches.sendPitch(other, p.getId(), "Here is my own take on the page.", "https://example.com/other");
        WorkRequest pitch = pitchOf(student, p.getId());

        int hireId = pitches.hire(owner, pitch.getId(), "750");

        assertEquals(ProjectStatus.HIRED, statusOf(p.getId()));
        assertEquals(RequestStatus.ACCEPTED, pitchOf(student, p.getId()).getStatus());
        assertEquals(RequestStatus.PENDING, pitchOf(other, p.getId()).getStatus()); // closed only when the student accepts
        WorkRequest offer = pitches.listOffers(student).get(0);
        assertEquals(hireId, offer.getId());
        assertEquals(RequestType.HIRE, offer.getType());
        assertEquals(RequestStatus.PENDING, offer.getStatus());
        assertEquals(0, new BigDecimal("750.00").compareTo(offer.getAmount()));
        assertEquals(owner.getId(), offer.getSenderId());
        assertEquals(0, pitches.listOffers(other).size());
    }

    @Test
    public void aSecondHireOnTheSameProjectIsRefused() {
        Project p = postAndApprove();
        User other = newUser("stud2", RoleType.STUDENT, true);
        pitches.sendPitch(student, p.getId(), "I built a prototype of this page.", "https://example.com/proto");
        pitches.sendPitch(other, p.getId(), "Here is my own take on the page.", "https://example.com/other");
        pitches.hire(owner, pitchOf(student, p.getId()).getId(), "750");
        assertRejected(() -> pitches.hire(owner, pitchOf(other, p.getId()).getId(), "700"), "not open for hiring");
    }

    @Test
    public void ownerCannotHireAStudentWhoLostVerification() {
        Project p = postAndApprove();
        pitches.sendPitch(student, p.getId(), "I built a prototype of this page.", "https://example.com/proto");
        db.read("unverify", conn -> {
            userDao.setVerified(conn, student.getId(), false);
            return null;
        });
        assertRejected(() -> pitches.hire(owner, pitchOf(student, p.getId()).getId(), "750"), "not verified");
        assertEquals(ProjectStatus.APPROVED, statusOf(p.getId()));
    }

    @Test
    public void aBadAmountLeavesEverythingUnchanged() {
        Project p = postAndApprove();
        pitches.sendPitch(student, p.getId(), "I built a prototype of this page.", "https://example.com/proto");
        int pitchId = pitchOf(student, p.getId()).getId();
        assertRejected(() -> pitches.hire(owner, pitchId, "free"), "Agreed amount");
        assertEquals(ProjectStatus.APPROVED, statusOf(p.getId()));
        assertEquals(RequestStatus.PENDING, pitchOf(student, p.getId()).getStatus());
    }

    @Test
    public void onlyTheProjectsOwnerCanHire() {
        Project p = postAndApprove();
        pitches.sendPitch(student, p.getId(), "I built a prototype of this page.", "https://example.com/proto");
        int pitchId = pitchOf(student, p.getId()).getId();
        User other = newUser("owner2", RoleType.BUSINESS_OWNER, true);
        assertRejected(() -> pitches.hire(other, pitchId, "700"), "not addressed to you");
        assertRejected(() -> pitches.rejectPitch(other, pitchId), "not addressed to you");
        assertRejected(() -> pitches.listPitchesForProject(other, p.getId()), "not your project");
    }

    @Test
    public void acceptingAnOfferClosesTheOtherPitches() {
        Project p = postAndApprove();
        User other = newUser("stud2", RoleType.STUDENT, true);
        pitches.sendPitch(student, p.getId(), "I built a prototype of this page.", "https://example.com/proto");
        pitches.sendPitch(other, p.getId(), "Here is my own take on the page.", "https://example.com/other");
        int hireId = pitches.hire(owner, pitchOf(student, p.getId()).getId(), "750");

        pitches.acceptOffer(student, hireId);

        assertEquals(RequestStatus.ACCEPTED, pitches.listOffers(student).get(0).getStatus());
        assertEquals(RequestStatus.REJECTED, pitchOf(other, p.getId()).getStatus());
        assertEquals(ProjectStatus.HIRED, statusOf(p.getId()));
        assertRejected(() -> pitches.acceptOffer(student, hireId), "already answered");
        assertRejected(() -> pitches.declineOffer(student, hireId), "already answered");
    }

    @Test
    public void decliningReopensTheProjectAndTheOwnerCanHireSomeoneElse() {
        Project p = postAndApprove();
        User other = newUser("stud2", RoleType.STUDENT, true);
        pitches.sendPitch(student, p.getId(), "I built a prototype of this page.", "https://example.com/proto");
        pitches.sendPitch(other, p.getId(), "Here is my own take on the page.", "https://example.com/other");
        int first = pitches.hire(owner, pitchOf(student, p.getId()).getId(), "750");

        pitches.declineOffer(student, first);

        assertEquals(ProjectStatus.APPROVED, statusOf(p.getId()));
        assertEquals(RequestStatus.REJECTED, pitches.listOffers(student).get(0).getStatus());
        assertEquals(RequestStatus.REJECTED, pitchOf(student, p.getId()).getStatus());
        assertEquals(RequestStatus.PENDING, pitchOf(other, p.getId()).getStatus());

        int second = pitches.hire(owner, pitchOf(other, p.getId()).getId(), "650");
        assertEquals(first, second); // the one HIRE row of the project is reused
        assertEquals(ProjectStatus.HIRED, statusOf(p.getId()));
        WorkRequest offer = pitches.listOffers(other).get(0);
        assertEquals(RequestStatus.PENDING, offer.getStatus());
        assertEquals(0, new BigDecimal("650.00").compareTo(offer.getAmount()));
        assertEquals(0, pitches.listOffers(student).size());
    }

    @Test
    public void onlyTheAddressedStudentCanAnswer() {
        Project p = postAndApprove();
        User other = newUser("stud2", RoleType.STUDENT, true);
        pitches.sendPitch(student, p.getId(), "I built a prototype of this page.", "https://example.com/proto");
        int hireId = pitches.hire(owner, pitchOf(student, p.getId()).getId(), "750");
        assertRejected(() -> pitches.acceptOffer(other, hireId), "not addressed to you");
        assertRejected(() -> pitches.declineOffer(other, hireId), "not addressed to you");
    }

    // ---------- completing and rating ----------

    @Test
    public void completingSavesTheRatingAndClosesTheProject() {
        Project p = postAndApprove();
        pitches.sendPitch(student, p.getId(), "I built a prototype of this page.", "https://example.com/proto");
        int hireId = pitches.hire(owner, pitchOf(student, p.getId()).getId(), "750");

        assertRejected(() -> pitches.complete(owner, hireId, 5, "Great"), "accepted");   // student has not accepted yet
        pitches.acceptOffer(student, hireId);
        assertRejected(() -> pitches.complete(owner, hireId, 0, "x"), "1 to 5");
        assertRejected(() -> pitches.complete(owner, hireId, 6, "x"), "1 to 5");

        pitches.complete(owner, hireId, 4, "Clean work, delivered on time.");

        assertEquals(ProjectStatus.COMPLETED, statusOf(p.getId()));
        WorkRequest done = pitches.listHires(owner).get(0);
        assertEquals(RequestStatus.COMPLETED, done.getStatus());
        assertEquals(Integer.valueOf(4), done.getRating());
        assertEquals("Clean work, delivered on time.", done.getResolution());
        assertRejected(() -> pitches.complete(owner, hireId, 5, "again"), "accepted");
    }

    @Test
    public void aCompletedJobShowsUpInTheStudentsAverageRating() {
        Project p = postAndApprove();
        pitches.sendPitch(student, p.getId(), "I built a prototype of this page.", "https://example.com/proto");
        int hireId = pitches.hire(owner, pitchOf(student, p.getId()).getId(), "750");
        pitches.acceptOffer(student, hireId);
        pitches.complete(owner, hireId, 4, "");

        Project second = postAndApprove2("Second test project");
        pitches.sendPitch(student, second.getId(), "Pitching the second project too.", "https://example.com/two");
        WorkRequest secondPitch = pitchOf(student, second.getId());
        assertNotNull(secondPitch.getSenderAverageRating());
        assertEquals(4.0, secondPitch.getSenderAverageRating(), 0.001);
    }

    private Project postAndApprove2(String title) {
        Project p = projects.post(owner, title, "Another project description here.", "300");
        projects.decide(admin, postingFor(p.getId()).getId(), true);
        return p;
    }

    @Test
    public void onlyTheOwnerOfTheJobCanComplete() {
        Project p = postAndApprove();
        pitches.sendPitch(student, p.getId(), "I built a prototype of this page.", "https://example.com/proto");
        int hireId = pitches.hire(owner, pitchOf(student, p.getId()).getId(), "750");
        pitches.acceptOffer(student, hireId);
        User other = newUser("owner2", RoleType.BUSINESS_OWNER, true);
        assertRejected(() -> pitches.complete(other, hireId, 5, "x"), "not one of your jobs");
        assertRejected(() -> pitches.complete(student, hireId, 5, "x"), "not allowed");
    }

    @Test
    public void aHiredProjectCannotBeDeleted() {
        Project p = postAndApprove();
        pitches.sendPitch(student, p.getId(), "I built a prototype of this page.", "https://example.com/proto");
        pitches.hire(owner, pitchOf(student, p.getId()).getId(), "750");
        assertRejected(() -> projects.delete(owner, p.getId()), "hired or completed");
    }

    @Test
    public void listingFunctionsReturnOnlyTheCallersOwnRows() {
        Project p = postAndApprove();
        pitches.sendPitch(student, p.getId(), "I built a prototype of this page.", "https://example.com/proto");
        User other = newUser("stud2", RoleType.STUDENT, true);
        List<WorkRequest> mine = pitches.listMyPitches(student);
        assertEquals(1, mine.size());
        assertEquals(0, pitches.listMyPitches(other).size());
        assertNull(mine.get(0).getSubjectUserId());
    }
}
