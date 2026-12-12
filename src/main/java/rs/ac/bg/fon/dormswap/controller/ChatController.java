package rs.ac.bg.fon.dormswap.controller;

import jakarta.validation.Valid;
import org.springframework.data.domain.Slice;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import rs.ac.bg.fon.dormswap.domain.Student;
import rs.ac.bg.fon.dormswap.dto.PorukaRequest;
import rs.ac.bg.fon.dormswap.dto.PorukaResponse;
import rs.ac.bg.fon.dormswap.mapper.PorukaMapper;
import rs.ac.bg.fon.dormswap.repository.StudentRepository;
import rs.ac.bg.fon.dormswap.service.ChatService;
import rs.ac.bg.fon.dormswap.service.impl.ChatServiceImpl;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/v1/chatovi/{chatId}/poruke")
public class ChatController {

    private ChatService chatService;
    private StudentRepository studentRepository;
    private PorukaMapper porukaMapper;

    public ChatController(ChatService chatService, PorukaMapper porukaMapper, StudentRepository studentRepository) {
        this.chatService = chatService;
        this.porukaMapper = porukaMapper;
        this.studentRepository = studentRepository;
    }

    @GetMapping
    public StranicaPorukaResponse ucitajPoruke(
            @PathVariable Long chatId,
            @PageableDefault(size = 20) Pageable pageable,
            Principal principal
    ){
        Long studentId = pronadjiPrijavljenogStudenta(principal);

        Slice<PorukaResponse> rezultat= chatService.ucitajPoruke(chatId, studentId, pageable).map(porukaMapper::toResponse);

        return new StranicaPorukaResponse(
                rezultat.getContent(), rezultat.hasNext() );

    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PorukaResponse posaljiPoruku(
            @PathVariable Long chatId,
            @Valid @RequestBody PorukaRequest zahtev,
            Principal principal
    ){
        Long studentId = pronadjiPrijavljenogStudenta(principal);

        return porukaMapper.toResponse(
                chatService.posaljiPoruku(chatId, studentId, zahtev.tekst()));
    }

    @ExceptionHandler(ChatServiceImpl.ClanstvoPotrebnoException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public void obradiNedostatakClanstva() {
    }

    private Long pronadjiPrijavljenogStudenta(Principal principal) {
        if (principal == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED, "Potrebno je da se prijaviš.");
        }

        return studentRepository.findByEmail(principal.getName())
                .map(Student::getId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN, "Nalog nije povezan sa studentom."));
    }

    public record StranicaPorukaResponse(
            List<PorukaResponse> poruke,
            boolean imaStarijih
    ) {
    }
}
