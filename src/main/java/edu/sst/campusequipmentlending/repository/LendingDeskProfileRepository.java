package edu.sst.campusequipmentlending.repository;

import edu.sst.campusequipmentlending.entity.LendingDeskProfile;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LendingDeskProfileRepository extends JpaRepository<LendingDeskProfile, Long> {

    Optional<LendingDeskProfile> findByEmailIgnoreCase(String email);

    @Query(value = """
            select distinct p from LendingDeskProfile p
            join p.categories c
            where lower(c) = lower(:tag)
            """,
            countQuery = """
            select count(distinct p) from LendingDeskProfile p
            join p.categories c
            where lower(c) = lower(:tag)
            """)
    Page<LendingDeskProfile> findDistinctByTag(@Param("tag") String tag, Pageable pageable);
}
