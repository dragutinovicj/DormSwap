package rs.ac.bg.fon.dormswap.controller;

import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import rs.ac.bg.fon.dormswap.domain.Student;
import rs.ac.bg.fon.dormswap.mapper.StudentMapper;
import rs.ac.bg.fon.dormswap.service.StudentService;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class StudentControllerTest {

    private static final String EMAIL = "student@example.com";

    private StudentService studentService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        studentService = mock(StudentService.class);

        StudentController controller =
                new StudentController(studentService, new StudentMapper());

        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @Test
    void vracaProfilPrijavljenogStudenta() throws Exception {
        Student student = mock(Student.class);
        when(student.getId()).thenReturn(1L);
        when(student.getIme()).thenReturn("Ana");
        when(student.getPrezime()).thenReturn("Petrović");
        when(student.getBrojIndeksa()).thenReturn("123/2026");
        when(student.getEmail()).thenReturn(EMAIL);
        when(studentService.pronadjiPoEmailu(EMAIL)).thenReturn(Optional.of(student));

        mockMvc.perform(get("/api/v1/studenti/me").principal(() -> EMAIL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.ime").value("Ana"))
                .andExpect(jsonPath("$.prezime").value("Petrović"))
                .andExpect(jsonPath("$.brojIndeksa").value("123/2026"))
                .andExpect(jsonPath("$.email").value(EMAIL))
                .andExpect(jsonPath("$.lozinkaHash").doesNotHaveJsonPath());
    }

    @Test
    void vraca404KadaNemaStudentaZaPrijavljeniMejl() throws Exception {
        when(studentService.pronadjiPoEmailu(EMAIL)).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/v1/studenti/me").principal(() -> EMAIL))
                .andExpect(status().isNotFound());
    }
}