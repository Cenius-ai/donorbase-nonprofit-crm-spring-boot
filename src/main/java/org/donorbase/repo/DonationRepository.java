package org.donorbase.repo;

import org.donorbase.domain.Donation;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public interface DonationRepository extends JpaRepository<Donation, Long> {

    @Query("""
            select d from Donation d
            join fetch d.donor
            left join fetch d.campaign
            order by d.donatedAt desc, d.id desc
            """)
    List<Donation> findRecent(Pageable pageable);

    @Query("""
            select d from Donation d
            left join fetch d.campaign
            where d.donor.id = :donorId
            order by d.donatedAt desc, d.id desc
            """)
    List<Donation> findByDonorFetchingCampaign(@Param("donorId") Long donorId);

    @Query("""
            select d from Donation d
            join fetch d.donor
            where d.campaign.id = :campaignId
            order by d.donatedAt desc, d.id desc
            """)
    List<Donation> findByCampaignFetchingDonor(@Param("campaignId") Long campaignId);

    @Query("""
            select d from Donation d
            left join fetch d.campaign
            where d.donor.id = :donorId and d.donatedAt between :from and :to
            order by d.donatedAt asc, d.id asc
            """)
    List<Donation> findForDonorBetween(@Param("donorId") Long donorId,
                                       @Param("from") LocalDate from,
                                       @Param("to") LocalDate to);

    @Query("select coalesce(sum(d.amount), 0) from Donation d where d.donor.id = :donorId")
    BigDecimal totalForDonor(@Param("donorId") Long donorId);

    @Query("select coalesce(sum(d.amount), 0) from Donation d where d.campaign.id = :campaignId")
    BigDecimal totalForCampaign(@Param("campaignId") Long campaignId);

    @Query("select coalesce(sum(d.amount), 0) from Donation d")
    BigDecimal totalRaised();

    @Query("""
            select coalesce(sum(d.amount), 0) from Donation d
            where d.donatedAt between :from and :to
            """)
    BigDecimal totalBetween(@Param("from") LocalDate from, @Param("to") LocalDate to);

    @Query("""
            select d.campaign.id, coalesce(sum(d.amount), 0) from Donation d
            where d.campaign is not null
            group by d.campaign.id
            """)
    List<Object[]> sumByCampaign();

    @Query("""
            select d.donor.id, coalesce(sum(d.amount), 0), count(d) from Donation d
            group by d.donor.id
            """)
    List<Object[]> sumsByDonor();

    @Query("select d.donatedAt from Donation d where d.donor.id = :donorId")
    List<LocalDate> donationDatesForDonor(@Param("donorId") Long donorId);

    long countByDonorId(Long donorId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update Donation d set d.campaign = null where d.campaign.id = :campaignId")
    int detachFromCampaign(@Param("campaignId") Long campaignId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("delete from Donation d where d.donor.id = :donorId")
    int deleteByDonorId(@Param("donorId") Long donorId);
}
