package rs.ac.bg.fon.dormswap.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import rs.ac.bg.fon.dormswap.domain.*;
import rs.ac.bg.fon.dormswap.repository.FotografijaSobeRepository;
import rs.ac.bg.fon.dormswap.repository.StudentRepository;
import com.cloudinary.Cloudinary;
import java.time.Instant;
import java.util.List;

import rs.ac.bg.fon.dormswap.dto.FotografijaPrikazResponse;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.MemoryCacheImageInputStream;

@Service
public class FotografijaSobeService {

    private static  final Logger log = LoggerFactory.getLogger(FotografijaSobeService.class);

    private final Cloudinary cloudinary;

    private static final long MAKSIMALNO_BAJTOVA = 2 * 1024 * 1024;
    private static final long MAKSIMALNO_PIKSELA = 50_000_000;
    private static final int MAKSIMALNA_STRANICA = 2400;

    private final StudentRepository studentRepository;
    private final FotografijaSobeRepository fotografijaRepository;



    public FotografijaSobeService(Cloudinary cloudinary, StudentRepository studentRepository, FotografijaSobeRepository fotografijaRepository) {
        this.cloudinary = cloudinary;
        this.studentRepository = studentRepository;
        this.fotografijaRepository = fotografijaRepository;

    }

    @Transactional
    public Long dodajFotografiju(String email, MultipartFile fajl) {
        Slika slika = ucitajSliku(fajl);
        Soba soba = zakljucajStudentaIProcitajSobu(email);

        String publicId = "dormswap/" + UUID.randomUUID();

        obrisiIzCloudaAkoSeUpisPonisti(publicId);

        Map<?, ?> odgovor;
        try {
            odgovor = cloudinary.uploader().upload(slika.sadrzaj(), Map.of(
                    "public_id", publicId,
                    "resource_type", "image",
                    "type", "authenticated",
                    "return_error", true,
                    "overwrite", false));
        } catch (IOException | RuntimeException e) {
            log.warn("Cloudinary otpremanje nije uspelo. Vrsta greške: {}.", e.getClass().getSimpleName());
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Fotografija trenutno ne može da se pošalje.",
                    e);
        }
        if (odgovor == null || odgovor.containsKey("error")) {
            Object problem = odgovor == null ? null : odgovor.get("error");
            Object vrednost = problem instanceof Map<?, ?> detalji ? detalji.get("http_code") : null;
            String status = vrednost instanceof Number broj ? String.valueOf(broj.intValue()) : "nepoznat";
            log.warn("Cloudinary je odbio otpremanje fotografije. HTTP status: {}.", status);
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Servis za fotografije je odbio otpremanje.");
        }

        FotografijaSobe fotografija =
                new FotografijaSobe(soba, slika.tipSadrzaja(), publicId);

        return fotografijaRepository.save(fotografija).getId();
    }

    @Transactional
    public void obrisiFotografiju(String email, Long fotografijaId) {
        Soba soba = zakljucajStudentaIProcitajSobu(email);
        FotografijaSobe fotografija = fotografijaRepository.findByIdAndSoba_Id(fotografijaId, soba.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Fotografija nije pronađena u trenutnoj sobi."));

        fotografijaRepository.delete(fotografija);
        fotografijaRepository.flush();
        if (fotografija.getCloudPublicId() != null) {
            obrisiSaCloudinaryja(fotografija.getCloudPublicId());
        }
    }

    private Soba zakljucajStudentaIProcitajSobu(String email) {
        Student student = studentRepository.findByEmailForUpdate(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN, "Nalog nije povezan sa studentom."));
        Soba soba = student.getTrenutnaSoba();
        if (soba == null) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Prvo evidentiraj trenutnu sobu.");
        }
        return soba;
    }

    private void obrisiSaCloudinaryja(String publicId) {
        Map<?, ?> odgovor;
        try {
            odgovor = cloudinary.uploader().destroy(publicId, Map.of(
                    "resource_type", "image",
                    "type", "authenticated",
                    "invalidate", true,
                    "return_error", true,
                    "timeout", 15));
        } catch (IOException | RuntimeException greska) {
            log.warn("Cloudinary brisanje nije uspelo. Vrsta greške: {}.",
                    greska.getClass().getSimpleName());
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "Fotografija trenutno ne može da se obriše.", greska);
        }
        Object rezultat = odgovor == null ? null : odgovor.get("result");
        if (!"ok".equals(rezultat) && !"not found".equals(rezultat)) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Servis za fotografije je odbio brisanje.");
        }
    }

    private Slika ucitajSliku(MultipartFile fajl) {
        if (fajl.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Izaberi fotografiju.");
        }

        if (fajl.getSize() > MAKSIMALNO_BAJTOVA) {
            throw new ResponseStatusException(
                    HttpStatus.PAYLOAD_TOO_LARGE,
                    "Fotografija može imati najviše 2 MB.");
        }

        try (InputStream ulaz = fajl.getInputStream();
             var slikaUlaz = new MemoryCacheImageInputStream(ulaz)) {

            var citaci = ImageIO.getImageReaders(slikaUlaz);

            if (!citaci.hasNext()) {
                throw new ResponseStatusException(
                        HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                        "Dozvoljeni su JPEG i PNG.");
            }

            ImageReader citac = citaci.next();

            try {
                String format = citac.getFormatName();
                boolean jpeg = "JPEG".equalsIgnoreCase(format);
                boolean png = "PNG".equalsIgnoreCase(format);

                if (!jpeg && !png) {
                    throw new ResponseStatusException(
                            HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                            "Dozvoljeni su JPEG i PNG.");
                }

                citac.setInput(slikaUlaz, true, true);

                int sirina = citac.getWidth(0);
                int visina = citac.getHeight(0);
                long brojPiksela = (long) sirina * visina;

                if (brojPiksela > MAKSIMALNO_PIKSELA) {
                    throw new ResponseStatusException(
                            HttpStatus.UNPROCESSABLE_ENTITY,
                            "Fotografija može imati najviše 50 megapiksela.");
                }

                int korak = Math.ceilDiv(Math.max(sirina, visina), MAKSIMALNA_STRANICA);
                var parametri = citac.getDefaultReadParam();
                parametri.setSourceSubsampling(korak, korak, 0, 0);
                return kodirajSliku(citac.read(0, parametri), jpeg);
            } finally {
                citac.dispose();
            }
        } catch (IOException e) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Fotografija ne može da se učita.",
                    e);
        }
    }

    private Slika kodirajSliku(BufferedImage slika, boolean jpeg) throws IOException {
        String format = jpeg ? "jpeg" : "png";
        while (true) {
            var izlaz = new ByteArrayOutputStream();
            if (!ImageIO.write(slika, format, izlaz)) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST, "Fotografija ne može da se obradi.");
            }
            if (izlaz.size() <= MAKSIMALNO_BAJTOVA) {
                return new Slika("image/" + format, izlaz.toByteArray());
            }
            int sirina = Math.max(1, slika.getWidth() * 3 / 4);
            int visina = Math.max(1, slika.getHeight() * 3 / 4);
            int tip = !jpeg && slika.getColorModel().hasAlpha()
                    ? BufferedImage.TYPE_INT_ARGB : BufferedImage.TYPE_INT_RGB;
            var manjaSlika = new BufferedImage(sirina, visina, tip);
            var grafika = manjaSlika.createGraphics();
            try {
                grafika.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                grafika.drawImage(slika, 0, 0, sirina, visina, null);
            } finally {
                grafika.dispose();
                slika.flush();
            }
            slika = manjaSlika;
        }
    }

    private void obrisiIzCloudaAkoSeUpisPonisti(String publicId) {
        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {
                    @Override
                    public void afterCompletion(int status) {
                        if (status == STATUS_ROLLED_BACK) {
                            try {
                                cloudinary.uploader().destroy(publicId, Map.of(
                                        "resource_type", "image",
                                        "type", "authenticated"));
                            } catch (IOException | RuntimeException e) {
                                log.warn("Brisanje fotografije {} nije uspelo.",
                                        publicId);
                            }
                        }
                    }
                });
    }

    @Transactional(readOnly = true)
    public List<FotografijaPrikazResponse> ucitajFotografijeMojeSobe(String email) {
        Student student = studentRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN, "Nalog nije povezan sa studentom."
                ));

        Soba soba = student.getTrenutnaSoba();

        if (soba == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Student nema evidentiranu sobu."
            );
        }

        return ucitajFotografijeSobe(soba.getId());
    }



     List<FotografijaPrikazResponse> ucitajFotografijeSobe(Long sobaId) {
        long isticeU = Instant.now().plusSeconds(300).getEpochSecond();

        return fotografijaRepository
                .findBySoba_IdAndCloudPublicIdIsNotNullOrderByIdAsc(sobaId)
                .stream()
                .map(fotografija -> new FotografijaPrikazResponse(
                        fotografija.getId(),
                        napraviPrivremeniLink(fotografija, isticeU)
                ))
                .toList();
    }

    private String napraviPrivremeniLink(FotografijaSobe fotografija, long isticeU) {
        String format = switch (fotografija.getTipSadrzaja()) {
            case "image/jpeg" -> "jpg";
            case "image/png" -> "png";
            default -> throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR, "Nepoznat format fotografije."
            );
        };

        try {
            return cloudinary.privateDownload(
                    fotografija.getCloudPublicId(),
                    format,
                    Map.of(
                            "resource_type", "image",
                            "type", "authenticated",
                            "expires_at", isticeU
                    )
            );
        } catch (Exception e) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Kreiranje linka za fotografiju nije uspelo.",
                    e
            );
        }
    }

    private record Slika(String tipSadrzaja, byte[] sadrzaj) {
    }
}
