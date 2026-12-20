package org.donorbase.repo;

import org.donorbase.domain.InstallmentStatus;
import org.donorbase.domain.PledgeInstallment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;

public interface PledgeInstallmentRepository extends JpaRepository<PledgeInstallment, Long> {

    @Query("select coalesce(sum(i.amount), 0) from PledgeInstallment i where i.status = :status")
    BigDecimal totalForStatus(@Param("status") InstallmentStatus status);

}
