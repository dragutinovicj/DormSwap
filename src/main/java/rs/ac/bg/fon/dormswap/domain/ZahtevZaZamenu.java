package rs.ac.bg.fon.dormswap.domain;

import jakarta.persistence.*;

@Entity
@Table(name= "zahtev_za_zamenu")
public class ZahtevZaZamenu {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch= FetchType.LAZY, optional = false)
    @JoinColumn(name="student_id", nullable = false)
    private Student student;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "zeljeni_dom_id", nullable = false)
    private Dom zeljeniDom;

    @Column(nullable = false)
    private int zeljeniBrojKreveta;

    @Column(nullable = false)
    private boolean spremanDaDoplati;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatusZahteva status= StatusZahteva.AKTIVAN;


    protected ZahtevZaZamenu() {
    }

    public ZahtevZaZamenu(Dom zeljeniDom, Student student, int zeljeniBrojKreveta, boolean spremanDaDoplati) {
        this.zeljeniDom = zeljeniDom;
        this.student = student;
        this.zeljeniBrojKreveta = zeljeniBrojKreveta;
        this.spremanDaDoplati = spremanDaDoplati;
    }

    public Student getStudent() {
        return student;
    }

    public Dom getZeljeniDom() {
        return zeljeniDom;
    }

    public int getZeljeniBrojKreveta() {
        return zeljeniBrojKreveta;
    }

    public boolean isSpremanDaDoplati() {
        return spremanDaDoplati;
    }

    public StatusZahteva getStatus() {
        return status;
    }

    public void zatvori() {
        this.status = StatusZahteva.ZATVOREN;
    }

    public Long getId() {
        return id;
    }


}
