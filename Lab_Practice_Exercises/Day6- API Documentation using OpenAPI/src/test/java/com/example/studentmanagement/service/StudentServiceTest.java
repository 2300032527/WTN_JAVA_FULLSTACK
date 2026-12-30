package com.example.studentmanagement.service;

import com.example.studentmanagement.entity.Student;
import com.example.studentmanagement.exception.DuplicateStudentException;
import com.example.studentmanagement.exception.InvalidMarksException;
import com.example.studentmanagement.exception.StudentNotFoundException;
import com.example.studentmanagement.repository.CourseRepository;
import com.example.studentmanagement.repository.DepartmentRepository;
import com.example.studentmanagement.repository.StudentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StudentServiceTest {

    @Mock
    private StudentRepository studentRepository;

    @Mock
    private DepartmentRepository departmentRepository;

    @Mock
    private CourseRepository courseRepository;

    @InjectMocks
    private StudentService studentService;

    private Student sampleStudent;

    @BeforeEach
    void setUp() {
        sampleStudent = new Student("Alice", "CSE", "alice@example.com", 88.5);
        sampleStudent.setStudentId(1L);
    }

    @Test
    void createStudent_shouldSaveAndReturnStudent() {
        when(studentRepository.existsByEmail("alice@example.com")).thenReturn(false);
        when(studentRepository.save(any(Student.class))).thenReturn(sampleStudent);

        Student saved = studentService.createStudent(sampleStudent);

        assertNotNull(saved);
        assertEquals(1L, saved.getStudentId());
        assertEquals("Alice", saved.getStudentName());
        assertEquals("alice@example.com", saved.getEmail());
        assertEquals(88.5, saved.getMarks());
        verify(studentRepository).existsByEmail("alice@example.com");
        verify(studentRepository).save(sampleStudent);
    }

    @Test
    void createStudent_whenDuplicateEmail_shouldThrowDuplicateStudentException() {
        when(studentRepository.existsByEmail("alice@example.com")).thenReturn(true);

        assertThrows(DuplicateStudentException.class, () -> studentService.createStudent(sampleStudent));

        verify(studentRepository).existsByEmail("alice@example.com");
        verify(studentRepository, never()).save(any(Student.class));
    }

    @Test
    void createStudent_whenMarksOutOfRange_shouldThrowInvalidMarksException() {
        Student invalid = new Student("Bob", "ECE", "bob@example.com", 105.0);

        assertThrows(InvalidMarksException.class, () -> studentService.createStudent(invalid));

        verify(studentRepository, never()).existsByEmail(any());
        verify(studentRepository, never()).save(any(Student.class));
    }

    @Test
    void getStudentById_whenFound_shouldReturnStudent() {
        when(studentRepository.findById(1L)).thenReturn(Optional.of(sampleStudent));

        Student found = studentService.getStudentById(1L);

        assertNotNull(found);
        assertEquals("Alice", found.getStudentName());
        assertEquals("alice@example.com", found.getEmail());
        assertEquals(88.5, found.getMarks());
        verify(studentRepository).findById(1L);
    }

    @Test
    void getStudentById_whenNotFound_shouldThrowStudentNotFoundException() {
        when(studentRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(StudentNotFoundException.class, () -> studentService.getStudentById(99L));

        verify(studentRepository).findById(99L);
        verify(studentRepository, never()).deleteById(anyLong());
    }

    @Test
    void getAllStudents_shouldReturnAllStudents() {
        Student second = new Student("Bob", "ECE", "bob@example.com", 79.0);
        second.setStudentId(2L);
        when(studentRepository.findAll()).thenReturn(List.of(sampleStudent, second));

        List<Student> students = studentService.getAllStudents();

        assertEquals(2, students.size());
        assertEquals("Alice", students.get(0).getStudentName());
        assertEquals("Bob", students.get(1).getStudentName());
        verify(studentRepository).findAll();
    }

    @Test
    void deleteStudent_whenExists_shouldDeleteStudent() {
        when(studentRepository.existsById(1L)).thenReturn(true);

        studentService.deleteStudent(1L);

        verify(studentRepository).existsById(1L);
        verify(studentRepository).deleteById(1L);
    }

    @Test
    void deleteStudent_whenNotFound_shouldThrowStudentNotFoundException() {
        when(studentRepository.existsById(99L)).thenReturn(false);

        assertThrows(StudentNotFoundException.class, () -> studentService.deleteStudent(99L));

        verify(studentRepository).existsById(99L);
        verify(studentRepository, never()).deleteById(anyLong());
    }
}
