package com.dbu.opportunityseeker.domain.repository;

import com.dbu.opportunityseeker.domain.model.UserSkill;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface UserSkillRepository extends JpaRepository<UserSkill, UserSkill.UserSkillId> {

    @Query("select us from UserSkill us join fetch us.skill where us.user.id = :userId")
    List<UserSkill> findByUserId(@Param("userId") Long userId);

    @Modifying
    @Query("delete from UserSkill us where us.user.id = :userId")
    void deleteByUserId(@Param("userId") Long userId);
}
