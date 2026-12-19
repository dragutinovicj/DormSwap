package rs.ac.bg.fon.dormswap.domain;

import jakarta.persistence.*;

@Entity
@Table(
        name = "ucesce_u_ponudi",
        uniqueConstraints = @UniqueConstraint(
                columnNames = {"ponuda_id", "zahtev_id"}
        )
)
public class UcesceUPonudi {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ponuda_id", nullable = false)
    private PonudaRazmene ponuda;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "zahtev_id", nullable = false)
    private ZahtevZaZamenu zahtev;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "polazna_soba_id", nullable = false)
    private Soba polaznaSoba;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "odredisna_soba_id", nullable = false)
    private Soba odredisnaSoba;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OdgovorNaPonudu odgovor = OdgovorNaPonudu.CEKA_ODGOVOR;

    private Long potvrdjenaDoplata;

    protected UcesceUPonudi() {
    }

    public UcesceUPonudi(
            ZahtevZaZamenu zahtev,
            Soba polaznaSoba,
            Soba odredisnaSoba) {
        this.zahtev = zahtev;
        this.polaznaSoba = polaznaSoba;
        this.odredisnaSoba = odredisnaSoba;
    }

    void poveziSaPonudom(PonudaRazmene ponuda) {
        if (this.ponuda != null) {
            throw new IllegalStateException("Učešće već pripada ponudi.");
        }

        this.ponuda = ponuda;
    }

    public Soba getOdredisnaSoba() {
        return odredisnaSoba;
    }

    public Soba getPolaznaSoba() {
        return polaznaSoba;
    }

    public ZahtevZaZamenu getZahtev() {
        return zahtev;
    }

    public OdgovorNaPonudu getOdgovor() {
        return odgovor;
    }

    public Long getPotvrdjenaDoplata() {
        return potvrdjenaDoplata;
    }

    public void prihvati(long iznosDoplate) {
        this.odgovor = OdgovorNaPonudu.PRIHVACENO;
        this.potvrdjenaDoplata = iznosDoplate;
    }

    public void odbij() {
        this.odgovor = OdgovorNaPonudu.ODBIJENO;
        this.potvrdjenaDoplata = null;
    }
}
