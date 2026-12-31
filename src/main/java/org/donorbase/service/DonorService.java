package org.donorbase.service;

import org.donorbase.domain.Donation;
import org.donorbase.domain.Donor;
import org.donorbase.repo.DonationRepository;
import org.donorbase.repo.DonorRepository;
import org.donorbase.repo.PledgeRepository;
import org.donorbase.web.DonorForm;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class DonorService {

    private final DonorRepository donors;
    private final DonationRepository donations;
    private final PledgeRepository pledges;

    public DonorService(DonorRepository donors, DonationRepository donations, PledgeRepository pledges) {
        this.donors = donors;
        this.donations = donations;
        this.pledges = pledges;
    }

    /** Donor directory, optionally filtered by a name/email search term. */
    public List<DonorRow> directory(String query) {
        List<Donor> matches = (query == null || query.isBlank())
                ? donors.findAllByOrderByLastNameAscFirstNameAsc()
                : donors.search(query.trim());

        Map<Long, Object[]> totals = donations.sumsByDonor().stream()
                .collect(Collectors.toMap(row -> (Long) row[0], Function.identity()));

        return matches.stream().map(donor -> {
            Object[] total = totals.get(donor.getId());
            BigDecimal lifetime = total == null
                    ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
                    : ((BigDecimal) total[1]).setScale(2, RoundingMode.HALF_UP);
            long count = total == null ? 0L : ((Number) total[2]).longValue();
            return new DonorRow(donor, lifetime, count);
        }).toList();
    }

    /** Every donor, alphabetically — used to populate the gift and pledge selects. */
    public List<Donor> allDonors() {
        return donors.findAllByOrderByLastNameAscFirstNameAsc();
    }

    public long count() {
        return donors.count();
    }

    public Donor find(Long id) {
        return donors.findById(id).orElseThrow(() -> new NotFoundException(
                "Donor not found. It may have been deleted.", "/donors", "Back to donors"));
    }

    public DonorDetail detail(Long id) {
        Donor donor = find(id);
        List<Donation> gifts = donations.findByDonorFetchingCampaign(id);
        BigDecimal lifetime = gifts.stream()
                .map(Donation::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
        return new DonorDetail(donor, gifts, lifetime, gifts.size());
    }

    @Transactional
    public Donor create(DonorForm form) {
        Donor donor = new Donor();
        apply(form, donor);
        return donors.save(donor);
    }

    @Transactional
    public void importDonors(List<DonorForm> forms) {
        forms.forEach(this::create);
    }

    @Transactional
    public Donor update(Long id, DonorForm form) {
        Donor donor = find(id);
        apply(form, donor);
        return donors.save(donor);
    }

    /** Removes the donor together with their gifts, pledges and pledge installments. */
    @Transactional
    public void delete(Long id) {
        Donor donor = find(id);
        for (var pledge : pledges.findByDonorId(id)) {
            pledges.delete(pledge);
        }
        donations.deleteByDonorId(id);
        donors.delete(donor);
    }

    private void apply(DonorForm form, Donor donor) {
        donor.setFirstName(trim(form.getFirstName()));
        donor.setLastName(trim(form.getLastName()));
        donor.setEmail(blankToNull(form.getEmail()));
        donor.setPhone(blankToNull(form.getPhone()));
        donor.setStreet(blankToNull(form.getStreet()));
        donor.setCity(blankToNull(form.getCity()));
        donor.setState(blankToNull(form.getState()));
        donor.setPostalCode(blankToNull(form.getPostalCode()));
        donor.setNotes(blankToNull(form.getNotes()));
    }

    private static String trim(String value) {
        return value == null ? null : value.trim();
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    public record DonorDetail(Donor donor, List<Donation> gifts, BigDecimal lifetimeTotal, long giftCount) {
    }
}
