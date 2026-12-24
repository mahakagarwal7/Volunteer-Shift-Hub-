package edu.sst.volunteershifthub.repository;

import edu.sst.volunteershifthub.entity.VolunteerShift;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface VolunteerShiftRepository extends JpaRepository<VolunteerShift, Long> {

    @Query("SELECT DISTINCT v FROM VolunteerShift v JOIN v.causeTags t WHERE LOWER(t) = LOWER(:tag)")
    List<VolunteerShift> findDistinctByTag(@Param("tag") String tag);

    List<VolunteerShift> findByOwner_Id(Long ownerId);
}
