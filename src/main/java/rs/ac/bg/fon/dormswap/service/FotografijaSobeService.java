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
    private static final long MAKSIMALNO_PIKSELA = 12_000_000;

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

        Student student = studentRepository.findByEmailForUpdate(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Nalog nije povezan sa studentom."));

        Soba soba = student.getTrenutnaSoba();

        if (soba == null) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Prvo evidentiraj trenutnu sobu.");
        }

        String publicId = "dormswap/" + UUID.randomUUID();

        obrisiIzCloudaAkoSeUpisPonisti(publicId);

        try {
            cloudinary.uploader().upload(slika.sadrzaj(), Map.of(
                    "public_id", publicId,
                    "resource_type", "image",
                    "type", "authenticated",
                    "overwrite", false));
        } catch (IOException | RuntimeException e) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Fotografija trenutno ne može da se pošalje.",
                    e);
        }

        FotografijaSobe fotografija =
                new FotografijaSobe(soba, slika.tipSadrzaja(), publicId);

        return fotografijaRepository.save(fotografija).getId();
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

                long brojPiksela =
                        (long) citac.getWidth(0) * citac.getHeight(0);

                if (brojPiksela > MAKSIMALNO_PIKSELA) {
                    throw new ResponseStatusException(
                            HttpStatus.PAYLOAD_TOO_LARGE,
                            "Fotografija može imati najviše 12 megapiksela.");
                }

                var izlaz = new ByteArrayOutputStream();
                boolean upisana = ImageIO.write(
                        citac.read(0), jpeg ? "jpeg" : "png", izlaz);

                if (!upisana) {
                    throw new ResponseStatusException(
                            HttpStatus.INTERNAL_SERVER_ERROR,
                            "Fotografija ne može da se obradi.");
                }

                if (izlaz.size() > MAKSIMALNO_BAJTOVA) {
                    throw new ResponseStatusException(
                            HttpStatus.PAYLOAD_TOO_LARGE,
                            "Obrađena fotografija prelazi 2 MB.");
                }

                return new Slika(
                        jpeg ? "image/jpeg" : "image/png",
                        izlaz.toByteArray());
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
