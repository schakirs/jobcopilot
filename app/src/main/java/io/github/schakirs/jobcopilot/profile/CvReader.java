package io.github.schakirs.jobcopilot.profile;

import java.io.IOException;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Component;

/**
 * Reads the text of a PDF resume. Plain parsing, no model: a scanned page has no text to give.
 *
 * <p>Apache PDFBox is used directly instead of Spring AI's {@code PagePdfDocumentReader}, which relies on it but
 * reproduces the page layout with spaces. On our fictional resume it gave 5,460 characters instead of 1,210 and cut
 * words ("T estcontainers"): more tokens to pay for, and skills the model could misread.
 */
@Component
class CvReader {

    /** About 4,000 tokens. With the prompt and the answer, it fits the context window set by {@link ProfileExtractor}. */
    static final int MAX_TEXT_LENGTH = 14_000;

    String read(byte[] pdf) {
        String text;
        try (PDDocument document = Loader.loadPDF(pdf)) {
            text = new PDFTextStripper().getText(document).strip();
        } catch (IOException e) {
            throw new InvalidCvException("Ce fichier n'est pas un PDF lisible.");
        }
        if (text.isEmpty()) {
            throw new InvalidCvException("Ce PDF ne contient pas de texte : c'est sans doute un scan.");
        }
        if (text.length() > MAX_TEXT_LENGTH) {
            throw new InvalidCvException("Ce CV est trop long : %d caractères, %d au maximum."
                    .formatted(text.length(), MAX_TEXT_LENGTH));
        }
        return text;
    }
}
