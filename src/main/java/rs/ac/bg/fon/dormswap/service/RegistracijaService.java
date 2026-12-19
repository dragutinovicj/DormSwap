package rs.ac.bg.fon.dormswap.service;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import rs.ac.bg.fon.dormswap.domain.Student;
import rs.ac.bg.fon.dormswap.dto.RegistracijaRequest;
import rs.ac.bg.fon.dormswap.dto.RegistracijaResponse;
import rs.ac.bg.fon.dormswap.repository.StudentRepository;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

@Service
public class RegistracijaService {

    private final StudentRepository studentRepository;
    private final PasswordEncoder passwordEncoder;

    public RegistracijaService(StudentRepository studentRepository, PasswordEncoder passwordEncoder) {
        this.studentRepository = studentRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public RegistracijaResponse registruj(RegistracijaRequest podaci){
        if (podaci.lozinka().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Lozinka je predugačka.");
        }

        String email = podaci.email().strip().toLowerCase(Locale.ROOT);

        Student student = new Student(
                podaci.ime().strip(),
                podaci.prezime().strip(),
                podaci.brojIndeksa().strip(),
                email
        );

        student.postaviHashLozinke(passwordEncoder.encode(podaci.lozinka()));

        try {
            Student sacuvan = studentRepository.saveAndFlush(student);
            return new RegistracijaResponse(sacuvan.getId(), email);
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Nalog nije moguce registrovati. Proveri da li je mejl već zauzet.",
                    e);
        }

    }
}
