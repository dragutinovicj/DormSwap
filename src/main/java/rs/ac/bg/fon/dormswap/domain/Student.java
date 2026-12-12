package rs.ac.bg.fon.dormswap.domain;

import jakarta.persistence.*;

@Entity
@Table(name= "student")
public class Student {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String ime;

    @Column(nullable = false)
    private String prezime;

    @Column(name="broj_indeksa", nullable = false)
    private String brojIndeksa;

    @Column(nullable = false, unique = true)
    private String email;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "trenutna_soba_id")
    private Soba trenutnaSoba;

    protected Student() {
    }

    public Student(String ime, String prezime, String brojIndeksa, String email) {
        this.ime = ime;
        this.prezime = prezime;
        this.brojIndeksa = brojIndeksa;
        this.email = email;
    }

    public Soba getTrenutnaSoba() {
        return trenutnaSoba;
    }

    public void evidentirajSobu(Soba soba){
        this.trenutnaSoba = soba;
    }

    public Long getId() {
        return id;
    }
}
