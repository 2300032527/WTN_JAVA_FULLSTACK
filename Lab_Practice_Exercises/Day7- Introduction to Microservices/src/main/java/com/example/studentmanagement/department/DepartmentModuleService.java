package com.example.studentmanagement.department;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class DepartmentModuleService {

    private final DepartmentRecordRepository repository;

    public DepartmentModuleService(DepartmentRecordRepository repository) {
        this.repository = repository;
    }

    public List<DepartmentRecord> getAllDepartments() {
        return repository.findAll();
    }

    public DepartmentRecord getDepartmentById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Department not found with id: " + id
                ));
    }

    public boolean existsById(Long id) {
        return repository.existsById(id);
    }

    public DepartmentRecord createDepartment(DepartmentRecord department) {
        if (repository.existsByName(department.getName())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Department already exists with name: " + department.getName()
            );
        }
        if (repository.existsByCode(department.getCode())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Department already exists with code: " + department.getCode()
            );
        }
        return repository.save(department);
    }
}
