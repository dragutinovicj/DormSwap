package rs.ac.bg.fon.dormswap.domain;


import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name="poruka")
public class Poruka {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 2000)
    private String tekst;

    @Column(nullable = false)
    private LocalDateTime vremeSlanja = LocalDateTime.now();

    @ManyToOne(fetch =  FetchType.LAZY, optional = false)
    @JoinColumn(name= "chat_id", nullable = false)
    private GrupniChat chat;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "posiljalac_id", nullable = false)
    private Student posiljalac;

    protected Poruka(){

    }

    public Poruka(GrupniChat chat, Student posiljalac, String tekst) {
        this.chat = chat;
        this.posiljalac = posiljalac;
        this.tekst = tekst;
    }

    public Long getId() {
        return id;
    }

    public Student getPosiljalac() {
        return posiljalac;
    }

    public String getTekst() {
        return tekst;
    }

    public LocalDateTime getVremeSlanja() {
        return vremeSlanja;
    }
}
