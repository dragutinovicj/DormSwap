package rs.ac.bg.fon.dormswap.service.impl;

import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Service;
import rs.ac.bg.fon.dormswap.domain.GrupniChat;
import rs.ac.bg.fon.dormswap.domain.Poruka;
import rs.ac.bg.fon.dormswap.domain.Student;
import rs.ac.bg.fon.dormswap.repository.GrupniChatRepository;
import rs.ac.bg.fon.dormswap.repository.PorukaRepository;
import rs.ac.bg.fon.dormswap.repository.StudentRepository;
import rs.ac.bg.fon.dormswap.service.ChatService;

@Service
public class ChatServiceImpl implements ChatService {

    private GrupniChatRepository chatRepository;
    private PorukaRepository porukaRepository;
    private StudentRepository studentRepository;

    public ChatServiceImpl(GrupniChatRepository chatRepository, PorukaRepository porukaRepository, StudentRepository studentRepository) {
        this.chatRepository = chatRepository;
        this.porukaRepository = porukaRepository;
        this.studentRepository = studentRepository;
    }


    @Override
    @Transactional(readOnly = true)
    public Slice<Poruka> ucitajPoruke(Long chatId, Long studentId, Pageable pageable) {
        proveriClanstvo(chatId, studentId);
        return porukaRepository.findByChat_IdOrderByVremeSlanjaDescIdDesc(chatId, pageable);
    }

    @Override
    public Poruka posaljiPoruku(Long chatId, Long studentId, String tekst) {
        proveriClanstvo(chatId, studentId);

        if(tekst==null || tekst.isBlank() || tekst.length()>2000){
            throw new IllegalArgumentException(
                    "Poruka mora imati između 1 i 2000 znakova.");
        }

        GrupniChat chat = chatRepository.getReferenceById(chatId);
        Student posiljalac = studentRepository.getReferenceById(studentId);

        return porukaRepository.save(new Poruka(chat, posiljalac, tekst.strip()));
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
