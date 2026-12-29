package rs.ac.bg.fon.dormswap.controller;

import jakarta.persistence.EntityNotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.data.domain.Slice;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import rs.ac.bg.fon.dormswap.domain.Student;
import rs.ac.bg.fon.dormswap.dto.PorukaRequest;
import rs.ac.bg.fon.dormswap.dto.PorukaResponse;
import org.springframework.data.domain.Pageable;
import rs.ac.bg.fon.dormswap.mapper.PorukaMapper;
import rs.ac.bg.fon.dormswap.repository.StudentRepository;
import rs.ac.bg.fon.dormswap.service.ChatService;
import rs.ac.bg.fon.dormswap.service.ChatServiceImpl;
import rs.ac.bg.fon.dormswap.service.ChatDogadjajiService;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class ChatController {

    private final ChatService chatService;
    private final StudentRepository studentRepository;
    private final PorukaMapper porukaMapper;
    private final ChatDogadjajiService chatDogadjaji;

    public ChatController(ChatService chatService, PorukaMapper porukaMapper, StudentRepository studentRepository,
                          ChatDogadjajiService chatDogadjaji) {
        this.chatService = chatService;
        this.porukaMapper = porukaMapper;
        this.studentRepository = studentRepository;
        this.chatDogadjaji = chatDogadjaji;
    }

    @GetMapping(path = "/chatovi/dogadjaji", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public ResponseEntity<SseEmitter> pratiPoruke(Principal principal, HttpServletRequest zahtev) {
        Long studentId = pronadjiPrijavljenogStudenta(principal);
        var sesija = zahtev.getSession(false);
        if (sesija == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .header("X-Accel-Buffering", "no")
                .body(chatDogadjaji.otvori(studentId, principal.getName(), sesija));
    }

    @GetMapping("/chatovi/{chatId}/poruke")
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

    @PostMapping("/chatovi/{chatId}/poruke")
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

    @PostMapping("/ponude/{ponudaId}/chat")
    public OtvorenChatResponse otvoriChat(
            @PathVariable Long ponudaId,
            Principal principal
    ){
        Long studentId = pronadjiPrijavljenogStudenta(principal);

        try{
            Long chatId = chatService.otvoriChat(ponudaId, studentId);
            return new OtvorenChatResponse(chatId);
        }catch (EntityNotFoundException e){
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Ponuda ne posotji", e);
        }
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

    public record OtvorenChatResponse(Long chatId) {
    }

}
