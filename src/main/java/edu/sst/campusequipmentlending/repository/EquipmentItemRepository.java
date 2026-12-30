package edu.sst.campusequipmentlending.repository;

import edu.sst.campusequipmentlending.entity.EquipmentItem;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EquipmentItemRepository extends JpaRepository<EquipmentItem, Long> {

    @Query(value = """
            select distinct i from EquipmentItem i
            join i.categories c
            where lower(c) = lower(:tag)
            """,
            countQuery = """
            select count(distinct i) from EquipmentItem i
            join i.categories c
            where lower(c) = lower(:tag)
            """)
    Page<EquipmentItem> findDistinctByTag(@Param("tag") String tag, Pageable pageable);

    Page<EquipmentItem> findByOwner_Id(Long ownerId, Pageable pageable);
}
