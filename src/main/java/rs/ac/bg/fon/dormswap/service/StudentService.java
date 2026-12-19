package rs.ac.bg.fon.dormswap.service;

import rs.ac.bg.fon.dormswap.domain.Student;

import java.util.Optional;

public interface StudentService {
    Optional<Student> pronadjiPoEmailu(String email);
}
