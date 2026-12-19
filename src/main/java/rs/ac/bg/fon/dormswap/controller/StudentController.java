package rs.ac.bg.fon.dormswap.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import rs.ac.bg.fon.dormswap.dto.StudentResponse;
import rs.ac.bg.fon.dormswap.mapper.StudentMapper;
import rs.ac.bg.fon.dormswap.service.StudentService;

import java.security.Principal;

@RestController
@RequestMapping("/api/v1/studenti")
public class StudentController {

    private final StudentService studentService;
    private final StudentMapper studentMapper;

    public StudentController(StudentService studentService, StudentMapper studentMapper) {
        this.studentService = studentService;
        this.studentMapper = studentMapper;
    }

    @GetMapping("/me")
    public ResponseEntity<StudentResponse> ucitajMojProfil(Principal principal) {
        return studentService.pronadjiPoEmailu(principal.getName())
                .map(studentMapper::toResponse)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}
