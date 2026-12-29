package rs.ac.bg.fon.dormswap.service;

import jakarta.persistence.EntityNotFoundException;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Service;
import rs.ac.bg.fon.dormswap.domain.GrupniChat;
import rs.ac.bg.fon.dormswap.domain.PonudaRazmene;
import rs.ac.bg.fon.dormswap.domain.Poruka;
import rs.ac.bg.fon.dormswap.domain.Student;
import rs.ac.bg.fon.dormswap.dto.ChatDogadjaj;
import rs.ac.bg.fon.dormswap.mapper.PorukaMapper;
import rs.ac.bg.fon.dormswap.repository.GrupniChatRepository;
import rs.ac.bg.fon.dormswap.repository.PonudaRazmeneRepository;
import rs.ac.bg.fon.dormswap.repository.PorukaRepository;

import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class ChatServiceImpl implements ChatService {

    private final PonudaRazmeneRepository ponudaRazmeneRepository;
    private final GrupniChatRepository chatRepository;
    private final PorukaRepository porukaRepository;
    private final PorukaMapper porukaMapper;
    private final ApplicationEventPublisher dogadjaji;

    public ChatServiceImpl(GrupniChatRepository chatRepository, PorukaRepository porukaRepository,
                           PonudaRazmeneRepository ponudaRazmeneRepository, PorukaMapper porukaMapper,
                           ApplicationEventPublisher dogadjaji) {
        this.chatRepository = chatRepository;
        this.porukaRepository = porukaRepository;
        this.ponudaRazmeneRepository = ponudaRazmeneRepository;
        this.porukaMapper = porukaMapper;
        this.dogadjaji = dogadjaji;
    }


    @Override
    @Transactional(readOnly = true)
    public Slice<Poruka> ucitajPoruke(Long chatId, Long studentId, Pageable pageable) {
        proveriClanstvo(chatId, studentId);
        return porukaRepository.findByChat_IdOrderByVremeSlanjaDescIdDesc(chatId, pageable);
    }

    @Override
    @Transactional
    public Poruka posaljiPoruku(Long chatId, Long studentId, String tekst) {
        GrupniChat chat = chatRepository.findZaSlanje(chatId)
                .orElseThrow(ClanstvoPotrebnoException::new);
        Set<Student> clanovi = chat.getClanovi();
        Student posiljalac = clanovi.stream()
                .filter(student -> studentId.equals(student.getId()))
                .findFirst()
                .orElseThrow(ClanstvoPotrebnoException::new);

        if(tekst==null || tekst.isBlank() || tekst.length()>2000){
            throw new IllegalArgumentException(
                    "Poruka mora imati između 1 i 2000 znakova.");
        }

        Poruka poruka = porukaRepository.save(new Poruka(chat, posiljalac, tekst.strip()));
        var ucesnici = clanovi.stream()
                .sorted(Comparator.comparing(Student::getId))
                .map(student -> new ChatDogadjaj.Clan(student.getId(), student.getIme(), student.getPrezime()))
                .toList();
        dogadjaji.publishEvent(new ChatDogadjaj(chatId, chat.getPonuda().getId(), ucesnici,
                porukaMapper.toResponse(poruka)));
        return poruka;
    }

    @Override
    @Transactional
    public Long otvoriChat(Long ponudaId, Long studentId) {
        PonudaRazmene ponuda= ponudaRazmeneRepository.findByIdForUpdate(ponudaId)
                .orElseThrow(() -> new EntityNotFoundException("Ponuda ne postoji"));

        Set<Student> clanovi = ponuda.getUcesca().stream()
                .map(ucesce -> ucesce.getZahtev().getStudent())
                .collect(Collectors.toCollection(LinkedHashSet::new));

        boolean studentJeClan = clanovi.stream().anyMatch(student -> student.getId().equals(studentId));

        if(!studentJeClan){
            throw new ClanstvoPotrebnoException();
        }

        GrupniChat chat= chatRepository.findByPonuda_Id(ponudaId)
                .orElseGet(() -> chatRepository.save(
                        new GrupniChat("Razmena #" + ponudaId, ponuda, clanovi)
                ));

        return  chat.getId();
    }

    private void proveriClanstvo(Long chatId, Long studentId){
        if(!chatRepository.existsByIdAndClanovi_Id(chatId, studentId))
            throw new ClanstvoPotrebnoException();
    }

    public static class ClanstvoPotrebnoException extends  RuntimeException{

        public ClanstvoPotrebnoException(){
            super("Student nema pristup ovom cetu.");
        }
    }

}
