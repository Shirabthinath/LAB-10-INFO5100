package proof.ui;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import proof.model.RequestStatus;
import proof.model.User;
import proof.model.WorkRequest;
import proof.service.PitchService;

/**
 * Student: track your pitches and answer hire offers from business owners.
 * Variable names follow the build guide (tblMyPitches, tblOffers, btnAccept, btnDecline).
 */
class PitchesOffersPanel extends Page {

    private static final long serialVersionUID = 1L;

    private final User student;
    private final PitchService service = new PitchService();
    private final JTable tblMyPitches = Ui.table("Project", "Owner", "Link", "Sent", "Status");
    private final JTable tblOffers = Ui.table("Project", "Owner", "Amount", "Rating", "Status");
    private final JButton btnAccept = new JButton("Accept offer");
    private final JButton btnDecline = new JButton("Decline");
    private final JLabel lblRating = Ui.hint("");
    private List<WorkRequest> offers = new ArrayList<>();

    PitchesOffersPanel(User student) {
        super("My Pitches and Offers", "Track your pitches and answer hire offers from business owners.");
        this.student = student;

        Theme.primary(btnAccept);
        Theme.danger(btnDecline);
        Ui.widths(tblMyPitches, 300, 160, 300, 120, 110);
        Ui.widths(tblOffers, 300, 160, 120, 100, 130);

        JPanel pitches = Ui.card(18);
        pitches.add(Ui.cardTitle("My pitches"), BorderLayout.NORTH);
        pitches.add(Ui.scroll(tblMyPitches), BorderLayout.CENTER);

        JPanel offersCard = Ui.card(18);
        offersCard.add(Ui.row(10, Ui.cardTitle("Hire offers"), Ui.spacer(), lblRating), BorderLayout.NORTH);
        offersCard.add(Ui.scroll(tblOffers), BorderLayout.CENTER);
        offersCard.add(Ui.row(10, btnAccept, btnDecline, Ui.spacer(),
                Ui.hint("Accepting closes the owner's other pitches. Declining reopens the project.")), BorderLayout.SOUTH);

        JPanel content = new JPanel(new GridLayout(2, 1, 0, 16));
        content.setOpaque(false);
        content.add(pitches);
        content.add(offersCard);
        setContent(content);

        tblOffers.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                updateButtons();
            }
        });
        btnAccept.addActionListener(e -> answer(true));
        btnDecline.addActionListener(e -> answer(false));
        Theme.apply(this);
        updateButtons();
    }

    @Override
    protected void reload() {
        List<Object[]> pitchData = new ArrayList<>();
        for (WorkRequest r : service.listMyPitches(student)) {
            pitchData.add(new Object[] {r.getProjectTitle(), r.getReceiverName(), r.getLink(), Ui.date(r.getCreatedAt()),
                r.getStatus().name()});
        }
        Ui.fill(tblMyPitches, pitchData);

        offers = service.listOffers(student);
        List<Object[]> offerData = new ArrayList<>();
        int rated = 0;
        int total = 0;
        for (WorkRequest r : offers) {
            offerData.add(new Object[] {r.getProjectTitle(), r.getSenderName(), Ui.money(r.getAmount()),
                r.getRating() == null ? "" : r.getRating() + " / 5", r.getStatus().name()});
            if (r.getStatus() == RequestStatus.COMPLETED && r.getRating() != null) {
                rated++;
                total += r.getRating();
            }
        }
        Ui.fill(tblOffers, offerData);
        lblRating.setText(rated == 0 ? "No ratings yet. Finish a job to earn one."
                : String.format("Your rating: %.1f / 5 from %d completed %s", total / (double) rated, rated,
                        rated == 1 ? "job" : "jobs"));
        updateButtons();
    }

    private WorkRequest selected() {
        int i = tblOffers.getSelectedRow();
        return i >= 0 && i < offers.size() ? offers.get(i) : null;
    }

    private void updateButtons() {
        WorkRequest r = selected();
        boolean pending = r != null && r.getStatus() == RequestStatus.PENDING;
        btnAccept.setEnabled(pending);
        btnDecline.setEnabled(pending);
    }

    private void answer(boolean accept) {
        WorkRequest r = selected();
        if (r == null) {
            return;
        }
        boolean ok = attempt(() -> {
            if (accept) {
                service.acceptOffer(student, r.getId());
            } else {
                service.declineOffer(student, r.getId());
            }
        });
        refresh();
        if (ok) {
            success(accept ? "You accepted the offer for \"" + r.getProjectTitle() + "\". Good luck!"
                    : "You declined the offer for \"" + r.getProjectTitle() + "\".");
        }
    }
}
