package rs.ac.bg.fon.dormswap.service;


import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import rs.ac.bg.fon.dormswap.domain.Student;
import rs.ac.bg.fon.dormswap.repository.StudentRepository;

import java.util.Locale;

@Service
public class StudentUserDetailsService implements UserDetailsService {

    private final StudentRepository studentRepository;

    public StudentUserDetailsService(StudentRepository studentRepository) {
        this.studentRepository = studentRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String username)  {
        String email = username.strip().toLowerCase(Locale.ROOT);

        Student student = studentRepository.findByEmail(email)
                .filter(s -> s.getLozinkaHash() != null
                && !s.getLozinkaHash().isBlank())
                .orElseThrow(() -> new UsernameNotFoundException(
                        "Studentski nalog nije pronadjen"
                ));

        return User.withUsername(student.getEmail())
                .password(student.getLozinkaHash())
                .roles("STUDENT")
                .build();
    }
}
