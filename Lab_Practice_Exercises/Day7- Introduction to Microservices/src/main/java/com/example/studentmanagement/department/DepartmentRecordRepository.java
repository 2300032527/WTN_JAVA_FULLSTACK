package com.example.studentmanagement.department;

import org.springframework.data.jpa.repository.JpaRepository;

public interface DepartmentRecordRepository extends JpaRepository<DepartmentRecord, Long> {

    boolean existsByName(String name);

    boolean existsByCode(String code);
}
