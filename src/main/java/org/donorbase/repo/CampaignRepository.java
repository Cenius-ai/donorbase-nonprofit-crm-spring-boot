package org.donorbase.repo;

import org.donorbase.domain.Campaign;
import org.donorbase.domain.CampaignStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CampaignRepository extends JpaRepository<Campaign, Long> {

    List<Campaign> findAllByOrderByCreatedAtDesc();

    long countByStatus(CampaignStatus status);
}
