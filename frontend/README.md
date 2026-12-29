# DormSwap frontend

Raspakuj ZIP tako da u projektu dobiješ `DormSwap/frontend/package.json`.
Pokreni Spring Boot aplikaciju u IntelliJ-u sa profilom `local`.
U PowerShell terminalu, iz glavnog DormSwap foldera, pokreni:

    cd frontend
    npm.cmd ci --include=dev
    npm.cmd run dev

Ako su zavisnosti već instalirane, dovoljno je ponovo pokrenuti `npm.cmd run dev`.
U pregledaču otvori adresu Local koju Vite ispiše, obično
http://localhost:5173/#prijava.

Za test sa dva naloga koristi običan i anoniman prozor. Obične kartice
dele sesiju za istu adresu i prikazuju poslednji prijavljeni nalog.

Prijavi se i na profilu otvori **Moja soba**. Ako je soba već evidentirana,
videćeš njene podatke. Ako nije, izaberi dom, unesi broj sobe i broj kreveta
i sačuvaj. Zatim možeš da dodaš JPG ili PNG fotografiju do 2 MB.

Vite prosleđuje zahteve Spring Boot aplikaciji na http://127.0.0.1:8080.
Ako backend koristi drugi port, promeni `target` u `vite.config.ts`.
Objavljeni pregled koristi probne podatke.

## Izmena sobe

Na ekranu **Moja soba** klikni **Izmeni sobu**, koriguj podatke i izaberi
**Sačuvaj izmene**. Opcija **Otkaži** vraća prikaz postojeće sobe.

Probni prikaz omogućava isprobavanje forme. Za upis izmena u MySQL servis
mora da podrži `PUT /api/v1/studenti/me/soba` i vrati osvežen `SobaResponse`.
Zahtev koristi istu sesiju, CSRF zaštitu i format podataka kao evidencija sobe.

## Moji zahtevi

Prijavi se, evidentiraj sobu i na profilu otvori **Moji zahtevi**.
Izaberi željeni dom i broj kreveta. Opciono označi da možeš da doplatiš.
Posle slanja zahtev se prikazuje na spisku. Aktivan zahtev možeš da povučeš. Za zatvoren zahtev izaberi **Ponovi zahtev** da popuniš formu
prethodnim podacima. Novi zahtev se kreira tek kada ga pošalješ.

Frontend koristi `GET /api/v1/zahtevi/moji`, `POST /api/v1/zahtevi` i
`DELETE /api/v1/zahtevi/{zahtevId}`. Probni prikaz čuva podatke dok je
je probni profil otvoren.

## Moje ponude

Na profilu otvori **Moje ponude**. U prikazu **Aktivne** predlozi su
poređani od kraćih ka dužim razmenama. Kad izabereš aktivnu ponudu,
vidiš ponuđenu sobu, učesnike i status. Status se automatski osvežava.
Dugme **Pronađi ponude** pokreće pretragu preko
`POST /api/v1/ponude/generisi` ako je ta ruta dostupna u bek-endu.
Dok ponuda čeka tvoj odgovor, možeš da je prihvatiš uz iznos doplate
(0 za razmenu bez doplate) ili odbiješ.

Prikaz **Istorija** sadrži realizovane, odbijene i otkazane ponude.
Kada je razmena realizovana, iz ponude možeš da otvoriš **Moja soba**.
Istorija koristi isti API za pregled ponuda i prikazuje njihov konačni status.

Frontend koristi `GET /api/v1/ponude/moje`,
`GET /api/v1/ponude/{ponudaId}/soba` i `POST /api/v1/ponude/{ponudaId}/odgovor`.
Ako odgovor sa sobe ne sadrži fotografije, frontend ih učitava sa
`GET /api/v1/ponude/{ponudaId}/fotografije`. Objavljeni pregled koristi probne ponude.

## Grupni čet

U **Moje ponude** izaberi ponudu, pa klikni **Otvori grupni čet**.
Četovi se otvaraju u donjem desnom uglu. Na širem ekranu više prozora
stoji jedan pored drugog. Na telefonu se otvara jedan po jedan.
Stranica **Razgovori** u navigaciji prikazuje grupne četove za tvoje ponude.
Dugme **Razgovori** u donjem uglu služi za prelazak između otvorenih i
umanjenih četova.
Svaki umanjeni čet zadržava svoj nacrt. Broj novih poruka prikazuje se
uz odgovarajuću ponudu i zbirno na dugmetu **Razgovori**.
Poruke se prikazuju hronološki. Dugme **Učitaj starije poruke** učitava
sledeću stranicu, a nove poruke se proveravaju dok je čet otvoren.
Svaki učesnik ima svoju oznaku i boju. Tvoje poruke su desno.
U objavljenom pregledu poruke su probne.

Frontend otvara čet preko `POST /api/v1/ponude/{ponudaId}/chat`.
Poruke se čitaju i šalju preko `GET` i `POST /api/v1/chatovi/{chatId}/poruke`.
Backend proverava prijavu i članstvo u grupi.

## Pregled na profilu

Kartice **Moja soba**, **Moji zahtevi** i **Moje ponude** prikazuju
trenutnu sobu, broj aktivnih zahteva i broj ponuda na čekanju.

## Proba sa dva naloga

1. U običnom prozoru prijavi Janu, a u anonimnom Martu. Koristi istu
   Vite adresu u oba prozora. Proveri ime na profilu posle prijave.
2. Evidentiraj dve različite slobodne sobe, na primer jednu u Studentskom
   gradu u Domu I i drugu u Domu II, obe sa po dva kreveta. Isprobaj izmenu
   i dodaj po jednu JPG ili PNG fotografiju do 2 MB.
3. Neka Jana traži Martin dom sa dva kreveta, a Marta Janin, takođe sa dva
   kreveta. U **Moje ponude** otvori ponuđenu sobu i njene fotografije.
4. Neka obe pošalju poruku u grupnom četu. Proveri pošiljaoce i raspored
   sopstvenih poruka u oba prozora.
5. Za test odbijanja jedna studentkinja može da odbije ponudu. Za test
   realizacije koristi novu ponudu koju obe prihvate. Posle poslednjeg
   prihvatanja otvori **Istorija** i **Moja soba** na oba naloga.
6. Na odvojenom zahtevu isprobaj **Povuci zahtev** i **Ponovi zahtev**.

Objavljeni probni profil prikazuje demonstracione podatke. Za proveru
stvarne prijave, MySQL upisa i slika koristi lokalni Spring Boot i Vite.
