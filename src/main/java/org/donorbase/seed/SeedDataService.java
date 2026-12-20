package org.donorbase.seed;

import org.donorbase.domain.Campaign;
import org.donorbase.domain.CampaignStatus;
import org.donorbase.domain.Donation;
import org.donorbase.domain.DonationMethod;
import org.donorbase.domain.Donor;
import org.donorbase.domain.InstallmentStatus;
import org.donorbase.domain.Pledge;
import org.donorbase.domain.PledgeFrequency;
import org.donorbase.domain.PledgeInstallment;
import org.donorbase.domain.PledgeStatus;
import org.donorbase.domain.User;
import org.donorbase.repo.CampaignRepository;
import org.donorbase.repo.DonationRepository;
import org.donorbase.repo.DonorRepository;
import org.donorbase.repo.PledgeRepository;
import org.donorbase.repo.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Seeds a demonstrable book of business the first time the app boots: the demo operator,
 * twelve donors with postal addresses, four campaigns with gifts spread across two calendar
 * years, and three pledges with real dated schedules. Every guard is a check-before-insert,
 * so a restart never duplicates anything.
 */
@Service
public class SeedDataService {

    private static final String DEMO_EMAIL = "cenius@cenius.ai";
    private static final String DEMO_PASSWORD = "cenius";
    private static final String DEMO_NAME = "Casey Rivera";

    private final UserRepository users;
    private final DonorRepository donors;
    private final CampaignRepository campaigns;
    private final DonationRepository donations;
    private final PledgeRepository pledges;
    private final PasswordEncoder passwordEncoder;

    public SeedDataService(UserRepository users, DonorRepository donors, CampaignRepository campaigns,
                           DonationRepository donations, PledgeRepository pledges, PasswordEncoder passwordEncoder) {
        this.users = users;
        this.donors = donors;
        this.campaigns = campaigns;
        this.donations = donations;
        this.pledges = pledges;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public void seedIfEmpty() {
        seedDemoUser();
        if (donors.count() == 0 && campaigns.count() == 0) {
            seedBookOfBusiness();
        }
    }

    private void seedDemoUser() {
        if (users.existsByEmailIgnoreCase(DEMO_EMAIL)) {
            return;
        }
        User demo = new User();
        demo.setEmail(DEMO_EMAIL);
        demo.setDisplayName(DEMO_NAME);
        demo.setPasswordHash(passwordEncoder.encode(DEMO_PASSWORD));
        demo.setRole("USER");
        users.save(demo);
    }

    private void seedBookOfBusiness() {
        LocalDate today = LocalDate.now();

        List<Donor> donorList = new ArrayList<>();
        donorList.add(donor("Amara", "Okafor", "amara.okafor@example.com", "(415) 555-0142",
                "218 Larkspur Lane", "Oakland", "CA", "94611",
                "Board member since 2019. Prefers a printed acknowledgement by post."));
        donorList.add(donor("Daniel", "Whitfield", "d.whitfield@example.com", "(617) 555-0198",
                "44 Harbor Street, Apt 3B", "Boston", "MA", "02110",
                "Matching gift through Whitfield Insurance — claims form filed each March."));
        donorList.add(donor("Priya", "Raghunathan", "priya.r@example.org", "(312) 555-0177",
                "902 West Armitage Avenue", "Chicago", "IL", "60614",
                "Pledged the library campaign over four monthly installments."));
        donorList.add(donor("Marcus", "Bell", "marcus.bell@example.com", "(404) 555-0110",
                "75 Peachtree Walk NE", "Atlanta", "GA", "30309",
                "Runs the Thursday volunteer kitchen shift."));
        donorList.add(donor("Elena", "Vasquez", "elena.vasquez@example.org", "(505) 555-0155",
                "12 Camino del Sol", "Santa Fe", "NM", "87501",
                "Prefers email receipts. Interested in the scholarship programme."));
        donorList.add(donor("Thomas", "Nguyen", "t.nguyen@example.com", "(206) 555-0163",
                "3401 Fremont Avenue North", "Seattle", "WA", "98103",
                "Corporate matching via Northline Systems, doubled every December."));
        donorList.add(donor("Ruth", "Abramowitz", "ruth.abramowitz@example.com", "(215) 555-0129",
                "5811 Pine Street", "Philadelphia", "PA", "19143",
                "Major donor for the scholarship fund; quarterly stewardship call."));
        donorList.add(donor("Kwame", "Mensah", "kwame.mensah@example.org", "(773) 555-0184",
                "1420 East 53rd Street", "Chicago", "IL", "60615",
                "First gift was a memorial tribute for his mother."));
        donorList.add(donor("Sofia", "Lindgren", "sofia.lindgren@example.com", "(503) 555-0136",
                "2277 NE Alberta Street", "Portland", "OR", "97211",
                "Volunteers at the winter drive; asked about legacy giving."));
        donorList.add(donor("Hiroshi", "Tanaka", "h.tanaka@example.org", "(808) 555-0171",
                "88 Front Street", "Lahaina", "HI", "96761",
                "Gives annually in memory of the 2023 fire relief effort."));
        donorList.add(donor("Grace", "Mbeki", "grace.mbeki@example.com", "(919) 555-0148",
                "619 West Hargett Street", "Raleigh", "NC", "27603",
                "New donor from the spring open house — send a welcome packet."));
        donorList.add(donor("Oliver", "Brennan", "oliver.brennan@example.org", null,
                null, "West Linn", "OR", null,
                "Signed up at the community fair. No gift yet — follow up this quarter."));
        donors.saveAll(donorList);

        Campaign winterWarmth = campaign("Winter Warmth Fund",
                "Emergency heating grants of $250 for 120 households across the county, delivered with the "
                        + "local energy assistance office.",
                new BigDecimal("25000.00"), today.minusMonths(4), today.plusMonths(1), CampaignStatus.ACTIVE);
        Campaign library = campaign("Library Renovation",
                "Rebuilding the children's wing with an accessible entrance, two quiet study rooms and "
                        + "a new story-time corner.",
                new BigDecimal("75000.00"), today.minusMonths(2), today.plusMonths(9), CampaignStatus.ACTIVE);
        Campaign scholarship = campaign("Scholarship Circle 2025",
                "Twelve tuition scholarships of $3,200 for first-generation students entering a two-year "
                        + "programme.",
                new BigDecimal("40000.00"), today.minusMonths(14), today.minusMonths(5), CampaignStatus.COMPLETED);
        Campaign kitchen = campaign("Community Kitchen",
                "A commercial kitchen so partner groups can cook 900 hot meals a week instead of 200.",
                new BigDecimal("18000.00"), today.minusMonths(3), today.plusMonths(6), CampaignStatus.ACTIVE);
        campaigns.saveAll(List.of(winterWarmth, library, scholarship, kitchen));

        List<Donation> gifts = new ArrayList<>();
        gifts.add(gift(donorList.get(0), winterWarmth, "2500.00", today.minusDays(9), DonationMethod.CHECK, "Founding gift for the 2026 drive"));
        gifts.add(gift(donorList.get(0), scholarship, "1200.00", today.minusDays(320), DonationMethod.CARD, null));
        gifts.add(gift(donorList.get(1), winterWarmth, "500.00", today.minusDays(14), DonationMethod.TRANSFER, "Employer match included"));
        gifts.add(gift(donorList.get(1), kitchen, "250.00", today.minusDays(46), DonationMethod.CARD, null));
        gifts.add(gift(donorList.get(2), library, "600.00", today.minusDays(21), DonationMethod.CARD, "Installment 1 of pledge"));
        gifts.add(gift(donorList.get(2), library, "600.00", today.minusDays(358), DonationMethod.CARD, "Gift from the 2025 appeal"));
        gifts.add(gift(donorList.get(3), kitchen, "750.00", today.minusDays(6), DonationMethod.CASH, "Collected at the Thursday shift"));
        gifts.add(gift(donorList.get(3), winterWarmth, "300.00", today.minusDays(120), DonationMethod.CASH, null));
        gifts.add(gift(donorList.get(4), scholarship, "2000.00", today.minusDays(300), DonationMethod.CHECK, "Scholarship naming gift"));
        gifts.add(gift(donorList.get(4), library, "400.00", today.minusDays(33), DonationMethod.CARD, null));
        gifts.add(gift(donorList.get(5), winterWarmth, "1500.00", today.minusDays(2), DonationMethod.TRANSFER, "Corporate match doubled"));
        gifts.add(gift(donorList.get(5), kitchen, "500.00", today.minusDays(61), DonationMethod.TRANSFER, null));
        gifts.add(gift(donorList.get(5), scholarship, "1000.00", today.minusDays(410), DonationMethod.TRANSFER, null));
        gifts.add(gift(donorList.get(6), scholarship, "2500.00", today.minusDays(280), DonationMethod.CHECK, "Covered two full scholarships"));
        gifts.add(gift(donorList.get(6), library, "2500.00", today.minusDays(17), DonationMethod.CHECK, "Challenge gift for the reading room"));
        gifts.add(gift(donorList.get(7), kitchen, "125.00", today.minusDays(11), DonationMethod.CARD, "In memory of Adwoa Mensah"));
        gifts.add(gift(donorList.get(7), winterWarmth, "175.00", today.minusDays(180), DonationMethod.CARD, null));
        gifts.add(gift(donorList.get(8), winterWarmth, "900.00", today.minusDays(27), DonationMethod.CARD, "Winter drive volunteer gift"));
        gifts.add(gift(donorList.get(8), library, "300.00", today.minusDays(250), DonationMethod.CASH, null));
        gifts.add(gift(donorList.get(9), winterWarmth, "750.00", today.minusDays(38), DonationMethod.TRANSFER, "Annual memorial gift"));
        gifts.add(gift(donorList.get(9), scholarship, "750.00", today.minusDays(365), DonationMethod.TRANSFER, null));
        gifts.add(gift(donorList.get(10), kitchen, "200.00", today.minusDays(4), DonationMethod.CARD, "First gift — welcome packet sent"));
        gifts.add(gift(donorList.get(10), library, "150.00", today.minusDays(95), DonationMethod.CARD, null));
        gifts.add(gift(donorList.get(2), winterWarmth, "325.00", today.minusDays(70), DonationMethod.CHECK, null));
        gifts.add(gift(donorList.get(4), kitchen, "450.00", today.minusDays(52), DonationMethod.CARD, null));
        gifts.add(gift(donorList.get(0), kitchen, "1000.00", today.minusDays(400), DonationMethod.CHECK, "Kitchen launch pledge"));
        gifts.add(gift(donorList.get(6), winterWarmth, "1800.00", today.minusDays(430), DonationMethod.CHECK, null));
        gifts.add(gift(donorList.get(3), library, "275.00", today.minusDays(210), DonationMethod.CARD, null));
        donations.saveAll(gifts);

        List<Pledge> pledgeList = new ArrayList<>();

        Pledge libraryPledge = new Pledge();
        libraryPledge.setDonor(donorList.get(2));
        libraryPledge.setCampaign(library);
        libraryPledge.setTotalAmount(new BigDecimal("1200.00"));
        libraryPledge.setInstallmentCount(4);
        libraryPledge.setFrequency(PledgeFrequency.MONTHLY);
        libraryPledge.setStartDate(today.minusMonths(3).withDayOfMonth(15));
        libraryPledge.setStatus(PledgeStatus.ACTIVE);
        addSchedule(libraryPledge, 4, 1, 2);
        pledgeList.add(libraryPledge);

        Pledge kitchenPledge = new Pledge();
        kitchenPledge.setDonor(donorList.get(3));
        kitchenPledge.setCampaign(kitchen);
        kitchenPledge.setTotalAmount(new BigDecimal("600.00"));
        kitchenPledge.setInstallmentCount(6);
        kitchenPledge.setFrequency(PledgeFrequency.MONTHLY);
        kitchenPledge.setStartDate(today.minusMonths(2).withDayOfMonth(5));
        kitchenPledge.setStatus(PledgeStatus.ACTIVE);
        addSchedule(kitchenPledge, 6, 1, 1);
        pledgeList.add(kitchenPledge);

        Pledge scholarshipPledge = new Pledge();
        scholarshipPledge.setDonor(donorList.get(6));
        scholarshipPledge.setCampaign(scholarship);
        scholarshipPledge.setTotalAmount(new BigDecimal("2500.00"));
        scholarshipPledge.setInstallmentCount(5);
        scholarshipPledge.setFrequency(PledgeFrequency.QUARTERLY);
        scholarshipPledge.setStartDate(today.minusMonths(18).withDayOfMonth(1));
        scholarshipPledge.setStatus(PledgeStatus.FULFILLED);
        addSchedule(scholarshipPledge, 5, 3, 5);
        pledgeList.add(scholarshipPledge);

        pledges.saveAll(pledgeList);
    }

    /** Builds the dated schedule; the first {@code paidCount} installments are already settled. */
    private void addSchedule(Pledge pledge, int installmentCount, int monthsPerStep, int paidCount) {
        BigDecimal perInstallment = pledge.getTotalAmount()
                .divide(BigDecimal.valueOf(installmentCount), 2, java.math.RoundingMode.DOWN);
        BigDecimal remainder = pledge.getTotalAmount()
                .subtract(perInstallment.multiply(BigDecimal.valueOf(installmentCount)));

        for (int sequence = 1; sequence <= installmentCount; sequence++) {
            PledgeInstallment installment = new PledgeInstallment();
            installment.setSequence(sequence);
            installment.setDueDate(pledge.getStartDate().plusMonths((long) (sequence - 1) * monthsPerStep));
            installment.setAmount(sequence == installmentCount ? perInstallment.add(remainder) : perInstallment);
            if (sequence <= paidCount) {
                installment.setStatus(InstallmentStatus.PAID);
                installment.setPaidDate(installment.getDueDate().plusDays(1));
            } else {
                installment.setStatus(InstallmentStatus.DUE);
            }
            pledge.addInstallment(installment);
        }
    }

    private Donor donor(String firstName, String lastName, String email, String phone, String street,
                        String city, String state, String postalCode, String notes) {
        Donor donor = new Donor();
        donor.setFirstName(firstName);
        donor.setLastName(lastName);
        donor.setEmail(email);
        donor.setPhone(phone);
        donor.setStreet(street);
        donor.setCity(city);
        donor.setState(state);
        donor.setPostalCode(postalCode);
        donor.setNotes(notes);
        return donor;
    }

    private Campaign campaign(String name, String description, BigDecimal goal, LocalDate start, LocalDate end,
                              CampaignStatus status) {
        Campaign campaign = new Campaign();
        campaign.setName(name);
        campaign.setDescription(description);
        campaign.setGoalAmount(goal);
        campaign.setStartDate(start);
        campaign.setEndDate(end);
        campaign.setStatus(status);
        return campaign;
    }

    private Donation gift(Donor donor, Campaign campaign, String amount, LocalDate date,
                          DonationMethod method, String note) {
        Donation donation = new Donation();
        donation.setDonor(donor);
        donation.setCampaign(campaign);
        donation.setAmount(new BigDecimal(amount));
        donation.setDonatedAt(date);
        donation.setMethod(method);
        donation.setNote(note);
        return donation;
    }
}
