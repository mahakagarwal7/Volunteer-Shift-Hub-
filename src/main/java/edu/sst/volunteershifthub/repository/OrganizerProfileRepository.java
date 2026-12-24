package edu.sst.volunteershifthub.repository;

import edu.sst.volunteershifthub.entity.OrganizerProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface OrganizerProfileRepository extends JpaRepository<OrganizerProfile, Long> {

    Optional<OrganizerProfile> findByEmailIgnoreCase(String email);

    @Query("SELECT DISTINCT o FROM OrganizerProfile o JOIN o.causes c WHERE LOWER(c) = LOWER(:tag)")
    List<OrganizerProfile> findDistinctByTag(@Param("tag") String tag);
}
