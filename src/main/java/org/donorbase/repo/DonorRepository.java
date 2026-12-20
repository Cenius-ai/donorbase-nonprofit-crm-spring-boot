package org.donorbase.repo;

import org.donorbase.domain.Donor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface DonorRepository extends JpaRepository<Donor, Long> {

    List<Donor> findAllByOrderByLastNameAscFirstNameAsc();

    @Query("""
            select d from Donor d
            where lower(d.firstName) like lower(concat('%', :q, '%'))
               or lower(d.lastName) like lower(concat('%', :q, '%'))
               or lower(concat(d.firstName, ' ', d.lastName)) like lower(concat('%', :q, '%'))
               or lower(coalesce(d.email, '')) like lower(concat('%', :q, '%'))
            order by d.lastName asc, d.firstName asc
            """)
    List<Donor> search(@Param("q") String query);
}
