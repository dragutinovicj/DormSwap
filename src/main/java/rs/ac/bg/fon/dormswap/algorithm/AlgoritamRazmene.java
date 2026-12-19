package rs.ac.bg.fon.dormswap.algorithm;

import java.util.*;

public class AlgoritamRazmene {

    public List<List<Long>> pronadjiSveRotacije(Map<Long, List<Long>> graf, int maksimalanBrojUcesnika){

        if(maksimalanBrojUcesnika < 2){
            throw new IllegalArgumentException("Razmena mora imati minimum dva ucesnika");
        }

        List<List<Long>> rotacije = new ArrayList<>();

        for (Long pocetniStudent : graf.keySet()){
            List<Long> putanja = new ArrayList<>();
            Set<Long> studentiNaPutanji = new HashSet<>();

            putanja.add(pocetniStudent);
            studentiNaPutanji.add(pocetniStudent);

            istrazi(graf, pocetniStudent, maksimalanBrojUcesnika, putanja, studentiNaPutanji, rotacije);
        }

        rotacije.sort(Comparator.comparingInt(List::size));
        return rotacije;
    }

    private void istrazi(Map<Long, List<Long>> graf, Long pocetniStudent, int maks, List<Long> putanja, Set<Long> studentiNaPutanji, List<List<Long>> rotacije) {

        Long trenutniStudent = putanja.getLast();
        Set<Long> susedi = new HashSet<>(
                graf.getOrDefault(trenutniStudent, List.of()));

        for (Long sledeciStudent : susedi){
            if(sledeciStudent.equals(pocetniStudent)){
                if(putanja.size() >= 2){
                    rotacije.add(List.copyOf(putanja));
                }
                continue;
            }

            if(sledeciStudent < pocetniStudent ||
            putanja.size()>= maks || !studentiNaPutanji.add(sledeciStudent)){
                continue;
            }

            putanja.add(sledeciStudent);

            istrazi(graf, pocetniStudent, maks, putanja, studentiNaPutanji, rotacije);

            putanja.removeLast();
            studentiNaPutanji.remove(sledeciStudent);
        }
    }


}
