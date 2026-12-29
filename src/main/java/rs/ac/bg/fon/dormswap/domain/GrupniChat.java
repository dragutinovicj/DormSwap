package rs.ac.bg.fon.dormswap.domain;


import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.Set;

@Entity
@Table(name = "grupni_chat")
public class GrupniChat {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String naziv;

    @Column(nullable = false)
    private LocalDateTime datumKreiranja = LocalDateTime.now();

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ponuda_id", nullable = false, unique = true)
    private PonudaRazmene ponuda;

    @ManyToMany
    @JoinTable(
            name = "grupni_chat_clan",
            joinColumns = @JoinColumn(name = "chat_id"),
            inverseJoinColumns = @JoinColumn(name = "student_id")
    )
    private Set<Student> clanovi = new LinkedHashSet<>();

    protected GrupniChat() {
    }

    public Long getId() {
        return id;
    }

    public PonudaRazmene getPonuda() {
        return ponuda;
    }

    public Set<Student> getClanovi() {
        return Set.copyOf(clanovi);
    }

    public GrupniChat(String naziv, PonudaRazmene ponuda, Set<Student> clanovi) {
        if (clanovi.size() < 2) {
            throw new IllegalArgumentException(
                    "Grupni čet mora imati najmanje dva člana.");
        }

        this.naziv = naziv;
        this.ponuda = ponuda;
        this.clanovi.addAll(clanovi);
    }
}
