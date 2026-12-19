package rs.ac.bg.fon.dormswap.algorithm;

import rs.ac.bg.fon.dormswap.domain.Soba;
import rs.ac.bg.fon.dormswap.domain.ZahtevZaZamenu;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class GrafRazmene {

    private final Map<Long, List<Long>> susedi = new LinkedHashMap<>();
    private final Map<Long, Map<Long, ZahtevZaZamenu>> zahtevPoVezi = new LinkedHashMap<>();

    public GrafRazmene(List<ZahtevZaZamenu> aktivniZahtevi) {
        Map<Long, Soba> sobePoStudentu = new LinkedHashMap<>();

        for (ZahtevZaZamenu zahtev : aktivniZahtevi) {
            var student = zahtev.getStudent();
            if (student.getTrenutnaSoba() != null) {
                sobePoStudentu.put(student.getId(), student.getTrenutnaSoba());
                susedi.putIfAbsent(student.getId(), new ArrayList<>());
            }
        }

        for (ZahtevZaZamenu zahtev : aktivniZahtevi) {
            Long studentId = zahtev.getStudent().getId();
            Soba polaznaSoba = sobePoStudentu.get(studentId);

            if (polaznaSoba == null)
                continue;

            for (var kandidat : sobePoStudentu.entrySet()) {
                Long drugiStudentId = kandidat.getKey();
                Soba soba = kandidat.getValue();

                if (studentId.equals(drugiStudentId)
                        || polaznaSoba.getId().equals(soba.getId())
                        || !zahtev.getZeljeniDom().getId().equals(soba.getDom().getId())
                        || zahtev.getZeljeniBrojKreveta() != soba.getBrojKreveta()) {
                    continue;
                }

                Map<Long, ZahtevZaZamenu> vezeStudenta = zahtevPoVezi.computeIfAbsent(studentId, id -> new LinkedHashMap<>());

                if (vezeStudenta.putIfAbsent(drugiStudentId, zahtev) == null) {
                    susedi.get(studentId).add(drugiStudentId);
                }
            }
        }
    }

    public List<List<Long>> pronadjiRotacije(int maksimalanBrojUcesnika){
        return new AlgoritamRazmene().pronadjiSveRotacije(susedi, maksimalanBrojUcesnika);
    }

    public ZahtevZaZamenu zahtevZaPrelazak(Long studentId, Long drugiStudentId){
        return zahtevPoVezi.getOrDefault(studentId, Map.of()).get(drugiStudentId);
    }
}

