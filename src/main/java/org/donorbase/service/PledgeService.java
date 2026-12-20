package org.donorbase.service;

import org.donorbase.domain.Campaign;
import org.donorbase.domain.Donor;
import org.donorbase.domain.InstallmentStatus;
import org.donorbase.domain.Pledge;
import org.donorbase.domain.PledgeFrequency;
import org.donorbase.domain.PledgeInstallment;
import org.donorbase.domain.PledgeStatus;
import org.donorbase.repo.CampaignRepository;
import org.donorbase.repo.DonorRepository;
import org.donorbase.repo.PledgeInstallmentRepository;
import org.donorbase.repo.PledgeRepository;
import org.donorbase.web.PledgeForm;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class PledgeService {

    private final PledgeRepository pledges;
    private final PledgeInstallmentRepository installments;
    private final DonorRepository donors;
    private final CampaignRepository campaigns;

    public PledgeService(PledgeRepository pledges, PledgeInstallmentRepository installments,
                         DonorRepository donors, CampaignRepository campaigns) {
        this.pledges = pledges;
        this.installments = installments;
        this.donors = donors;
        this.campaigns = campaigns;
    }

    public List<PledgeSummary> listAll() {
        return pledges.findAllWithInstallments().stream()
                .map(pledge -> PledgeSummary.of(pledge, pledge.getInstallments()))
                .toList();
    }

    public PledgeSummary summary(Long id) {
        Pledge pledge = find(id);
        return PledgeSummary.of(pledge, pledge.getInstallments());
    }

    public Pledge find(Long id) {
        return pledges.findByIdWithInstallments(id).orElseThrow(() -> new NotFoundException(
                "Pledge not found. It may have been deleted.", "/pledges", "Back to pledges"));
    }

    public BigDecimal outstandingTotal() {
        return installments.totalForStatus(InstallmentStatus.DUE).setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * Creates a pledge and materialises its dated installment schedule. The per-installment
     * amount is truncated to the cent and the rounding remainder is added to the final
     * installment, so the schedule always sums back to the pledged total.
     */
    @Transactional
    public Pledge create(PledgeForm form) {
        Donor donor = donors.findById(form.getDonorId()).orElseThrow(() -> new NotFoundException(
                "That donor no longer exists. Pick another donor.", "/pledges/new", "Back to the pledge form"));
        Campaign campaign = form.getCampaignId() == null ? null : campaigns.findById(form.getCampaignId()).orElse(null);

        BigDecimal total = form.getTotalAmount().setScale(2, RoundingMode.HALF_UP);
        int count = form.getInstallmentCount();

        Pledge pledge = new Pledge();
        pledge.setDonor(donor);
        pledge.setCampaign(campaign);
        pledge.setTotalAmount(total);
        pledge.setInstallmentCount(count);
        pledge.setFrequency(form.getFrequency());
        pledge.setStartDate(form.getStartDate());
        pledge.setStatus(PledgeStatus.ACTIVE);

        BigDecimal perInstallment = total.divide(BigDecimal.valueOf(count), 2, RoundingMode.DOWN);
        BigDecimal remainder = total.subtract(perInstallment.multiply(BigDecimal.valueOf(count)));
        int monthsPerStep = monthsPerStep(form.getFrequency());

        for (int sequence = 1; sequence <= count; sequence++) {
            PledgeInstallment installment = new PledgeInstallment();
            installment.setSequence(sequence);
            installment.setDueDate(form.getStartDate().plusMonths((long) (sequence - 1) * monthsPerStep));
            installment.setAmount(sequence == count ? perInstallment.add(remainder) : perInstallment);
            installment.setStatus(InstallmentStatus.DUE);
            pledge.addInstallment(installment);
        }

        return pledges.save(pledge);
    }

    /** Marks one installment paid and flips the pledge to FULFILLED once the schedule completes. */
    @Transactional
    public Pledge markInstallmentPaid(Long pledgeId, Long installmentId) {
        Pledge pledge = find(pledgeId);
        PledgeInstallment target = pledge.getInstallments().stream()
                .filter(installment -> installment.getId().equals(installmentId))
                .findFirst()
                .orElseThrow(() -> new NotFoundException(
                        "That installment is not part of this pledge.", "/pledges/" + pledgeId, "Back to pledge"));

        if (!target.isPaid()) {
            target.setStatus(InstallmentStatus.PAID);
            target.setPaidDate(LocalDate.now());
        }
        if (pledge.getInstallments().stream().allMatch(PledgeInstallment::isPaid)) {
            pledge.setStatus(PledgeStatus.FULFILLED);
        }
        return pledges.save(pledge);
    }

    private static int monthsPerStep(PledgeFrequency frequency) {
        return switch (frequency) {
            case MONTHLY -> 1;
            case QUARTERLY -> 3;
            case ANNUAL -> 12;
        };
    }
}
