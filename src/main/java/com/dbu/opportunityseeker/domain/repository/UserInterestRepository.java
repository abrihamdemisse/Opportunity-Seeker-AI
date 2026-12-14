package com.dbu.opportunityseeker.domain.repository;

import com.dbu.opportunityseeker.domain.model.UserInterest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface UserInterestRepository extends JpaRepository<UserInterest, UserInterest.UserInterestId> {

    @Query("select ui from UserInterest ui join fetch ui.interest where ui.user.id = :userId")
    List<UserInterest> findByUserId(@Param("userId") Long userId);

    @Modifying
    @Query("delete from UserInterest ui where ui.user.id = :userId")
    void deleteByUserId(@Param("userId") Long userId);
}
