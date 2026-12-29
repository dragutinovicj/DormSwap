package rs.ac.bg.fon.dormswap.repository;

import jakarta.persistence.LockModeType;
import org.hibernate.sql.ast.tree.expression.JdbcParameter;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import rs.ac.bg.fon.dormswap.domain.StatusZahteva;
import rs.ac.bg.fon.dormswap.domain.ZahtevZaZamenu;


import java.util.List;
import java.util.Optional;

public interface ZahtevZaZamenuRepository extends JpaRepository<ZahtevZaZamenu, Long> {
    @EntityGraph(attributePaths = {
            "student",
            "student.trenutnaSoba",
            "student.trenutnaSoba.dom",
            "zeljeniDom"
    })
    List<ZahtevZaZamenu> findByStatusOrderByIdAsc(StatusZahteva status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
       select z from ZahtevZaZamenu z
       where z.status = :status
       order by z.id
       """)
    List<ZahtevZaZamenu> zakljucajPoStatusu(@Param("status") StatusZahteva status);

    List<ZahtevZaZamenu> findByStudent_IdOrderByIdDesc(Long studentId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<ZahtevZaZamenu> findByIdAndStudent_Id(Long id, Long studentId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
       select z
       from ZahtevZaZamenu z
       where exists (
           select u.id
           from UcesceUPonudi u
           where u.zahtev = z
             and u.ponuda.id = :ponudaId
       )
       order by z.id
       """)
    List<ZahtevZaZamenu> zakljucajZahtevePonude(@Param("ponudaId") Long ponudaId);

    boolean existsByStudent_IdAndStatus(Long studentId, StatusZahteva status);

}

