package io.github.schakirs.jobcopilot.profile;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import java.io.IOException;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;

class CvReaderTest {

    private final CvReader reader = new CvReader();

    @Test
    void reads_the_text_of_a_pdf_with_its_accents() throws IOException {
        assertThat(reader.read(pdf("cv-fictif.pdf")))
                .contains("Développeur backend Java / Spring senior", "Septembre 2018", "Testcontainers");
    }

    @Test
    void explains_that_a_scan_has_no_text() throws IOException {
        byte[] scan = pdf("cv-scan-sans-texte.pdf");
        assertThatExceptionOfType(InvalidCvException.class).isThrownBy(() -> reader.read(scan)).withMessageContaining("scan");
    }

    @Test
    void refuses_a_file_that_is_not_a_pdf() {
        assertThatExceptionOfType(InvalidCvException.class).isThrownBy(() -> reader.read("bonjour".getBytes()))
                .withMessageContaining("PDF lisible");
    }

    static byte[] pdf(String name) throws IOException {
        return new ClassPathResource("profile/" + name).getContentAsByteArray();
    }
}
