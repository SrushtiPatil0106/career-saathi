package in.preptoplaced.coach;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.PosixFilePermissions;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;

/** Ciphertext is bound to the account, content type and specific record. */
@Component
class PrivateText {
    private final SecureRandom random = new SecureRandom();
    private final SecretKeySpec key;
    private final ObjectMapper json;

    PrivateText(@Value("${COACH_HISTORY_KEY:}") String configured, ObjectMapper json) throws IOException {
        this.json = json;
        byte[] bytes = configured.isBlank() ? localKey(Path.of("data/history.key"))
                : Base64.getDecoder().decode(configured.strip());
        if (bytes.length != 32) throw new IllegalStateException("The history key must contain 32 bytes");
        key = new SecretKeySpec(bytes, "AES");
    }

    private byte[] localKey(Path path) throws IOException {
        Files.createDirectories(path.getParent());
        if (!Files.exists(path)) {
            byte[] secret = new byte[32];
            random.nextBytes(secret);
            if (path.getFileSystem().supportedFileAttributeViews().contains("posix")) {
                Files.createFile(path, PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rw-------")));
                Files.write(path, secret, StandardOpenOption.WRITE);
            } else {
                Files.write(path, secret, StandardOpenOption.CREATE_NEW);
            }
        }
        return Files.readAllBytes(path);
    }

    String seal(String context, Object value) {
        byte[] nonce = new byte[12];
        random.nextBytes(nonce);
        try {
            byte[] ciphertext = cipher(context, nonce, Cipher.ENCRYPT_MODE).doFinal(json.writeValueAsBytes(value));
            return Base64.getEncoder().encodeToString(ByteBuffer.allocate(nonce.length + ciphertext.length)
                    .put(nonce).put(ciphertext).array());
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("Could not save the private record", ex);
        }
    }

    <T> T open(String context, String encoded, Class<T> type) {
        try {
            ByteBuffer buffer = ByteBuffer.wrap(Base64.getDecoder().decode(encoded));
            byte[] nonce = new byte[12];
            buffer.get(nonce);
            byte[] ciphertext = new byte[buffer.remaining()];
            buffer.get(ciphertext);
            return json.readValue(cipher(context, nonce, Cipher.DECRYPT_MODE).doFinal(ciphertext), type);
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("Could not read the private record with this history key", ex);
        }
    }

    private Cipher cipher(String context, byte[] nonce, int mode) throws GeneralSecurityException {
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(mode, key, new GCMParameterSpec(128, nonce));
        cipher.updateAAD(context.getBytes(StandardCharsets.UTF_8));
        return cipher;
    }
}
