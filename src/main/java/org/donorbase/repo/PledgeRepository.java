package org.donorbase.repo;

import org.donorbase.domain.Pledge;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PledgeRepository extends JpaRepository<Pledge, Long> {

    @Query("""
            select distinct p from Pledge p
            join fetch p.donor
            left join fetch p.campaign
            left join fetch p.installments
            order by p.createdAt desc, p.id desc
            """)
    List<Pledge> findAllWithInstallments();

    List<Pledge> findByDonorId(Long donorId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update Pledge p set p.campaign = null where p.campaign.id = :campaignId")
    int detachFromCampaign(@Param("campaignId") Long campaignId);

    @Query("""
            select distinct p from Pledge p
            join fetch p.donor
            left join fetch p.campaign
            left join fetch p.installments
            where p.id = :id
            """)
    Optional<Pledge> findByIdWithInstallments(@Param("id") Long id);
}
