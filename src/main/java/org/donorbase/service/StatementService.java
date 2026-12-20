package org.donorbase.service;

import org.donorbase.domain.Donation;
import org.donorbase.domain.Donor;
import org.donorbase.repo.DonationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/**
 * Giving statements are derived on request from the gift ledger, so they can never drift
 * out of sync with the donations and any calendar year can be produced.
 */
@Service
@Transactional(readOnly = true)
public class StatementService {

    private final DonationRepository donations;

    public StatementService(DonationRepository donations) {
        this.donations = donations;
    }

    public StatementView statement(Donor donor, Integer requestedYear) {
        int currentYear = LocalDate.now(ZoneOffset.UTC).getYear();
        int year = requestedYear == null ? currentYear : requestedYear;

        LocalDate from = LocalDate.of(year, 1, 1);
        LocalDate to = LocalDate.of(year, 12, 31);
        List<Donation> gifts = donations.findForDonorBetween(donor.getId(), from, to);

        BigDecimal total = gifts.stream()
                .map(Donation::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        return new StatementView(donor, year, gifts, total, gifts.size(), availableYears(donor, currentYear, year));
    }

    /** The current year plus every year this donor actually gave in, newest first. */
    private List<Integer> availableYears(Donor donor, int currentYear, int selectedYear) {
        Set<Integer> years = new TreeSet<>((a, b) -> Integer.compare(b, a));
        years.add(currentYear);
        for (LocalDate date : donations.donationDatesForDonor(donor.getId())) {
            years.add(date.getYear());
        }
        years.add(selectedYear);
        return new ArrayList<>(years);
    }

    public record StatementView(Donor donor, int year, List<Donation> gifts, BigDecimal total,
                                long giftCount, List<Integer> years) {
    }
}
