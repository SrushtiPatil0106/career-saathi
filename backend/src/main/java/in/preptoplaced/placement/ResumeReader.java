package in.preptoplaced.placement;

import java.io.IOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.concurrent.Semaphore;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.http.HttpStatus;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

final class ResumeReader {
    private static final Semaphore CAPACITY = new Semaphore(2);

    static String extract(MultipartFile file) {
        if (file.isEmpty() || file.getSize() > 2 * 1024 * 1024) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose a non-empty PDF up to 2 MB.");
        }
        if (file.getOriginalFilename() == null || !file.getOriginalFilename().toLowerCase(Locale.ROOT).endsWith(".pdf")
                || !"application/pdf".equalsIgnoreCase(file.getContentType())) {
            throw invalid();
        }
        if (!CAPACITY.tryAcquire()) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Another PDF is being read. Try again shortly.");
        }
        try {
            byte[] bytes = file.getBytes();
            if (bytes.length < 5 || !"%PDF-".equals(new String(bytes, 0, 5, StandardCharsets.US_ASCII))) {
                throw invalid();
            }
            try (var document = Loader.loadPDF(bytes)) {
                if (document.isEncrypted() || document.getNumberOfPages() < 1 || document.getNumberOfPages() > 5) {
                    throw invalid();
                }
                var output = new BoundedWriter();
                new PDFTextStripper().writeText(document, output);
                String text = output.buffer.toString().strip();
                if (text.length() < 30) {
                    throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_CONTENT,
                            "Too little readable text. Export a PDF with selectable text instead of a scan.");
                }
                return text;
            }
        } catch (ResponseStatusException error) {
            throw error;
        } catch (IOException | RuntimeException error) {
            throw invalid();
        } finally {
            CAPACITY.release();
        }
    }

    private static ResponseStatusException invalid() {
        return new ResponseStatusException(HttpStatus.UNPROCESSABLE_CONTENT,
                "Use an unlocked text PDF of up to five pages and 40,000 characters.");
    }

    private static class BoundedWriter extends Writer {
        private final StringBuilder buffer = new StringBuilder();

        @Override public void write(char[] chars, int start, int length) throws IOException {
            if (buffer.length() + length > 40_000) throw new IOException("Text limit reached");
            buffer.append(chars, start, length);
        }
        @Override public void flush() {}
        @Override public void close() {}
    }
}
