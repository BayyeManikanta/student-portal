package com.vicky.studentportal.repo;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import com.vicky.studentportal.model.ApplicationRemark;

public interface ApplicationRemarkRepo extends JpaRepository<ApplicationRemark, Long> {

    List<ApplicationRemark> findByApplication_IdOrderByIdDesc(Long applicationId);
}