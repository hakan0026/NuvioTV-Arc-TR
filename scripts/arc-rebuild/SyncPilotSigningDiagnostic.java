import java.io.*;
import java.nio.file.*;
import java.security.*;
import java.security.cert.X509Certificate;
import java.util.*;

// Diagnostic only. No raw exception, secret, key bytes, signature or alias is printed.
public final class SyncPilotSigningDiagnostic {
    private static final String[] STAGES = {
        "SECRET_PRESENCE", "BASE64", "PKCS12_STRUCTURE", "JAVA17_PROVIDER",
        "STORE_PASSWORD_AND_MAC", "ALIAS", "PRIVATE_KEY_PASSWORD",
        "MEMORY_SIGN_VERIFY", "CERTIFICATE_SHA256"
    };
    private static final Map<String, String> results = new LinkedHashMap<>();
    static { for (String stage : STAGES) results.put(stage, "SKIP DEPENDENCY"); }
    static void pass(String stage) { results.put(stage, "PASS"); }
    static void fail(String stage, String code) { results.put(stage, "FAIL " + code); }

    // Minimal, definite-length DER framing check; MAC integrity is tested by KeyStore.load.
    record Tlv(int tag, int start, int end) {}
    static Tlv tlv(byte[] b, int offset, int limit) {
        if (offset < 0 || limit > b.length || offset > limit - 2) throw new IllegalArgumentException();
        int tag = b[offset++] & 255;
        int n = b[offset++] & 255;
        if (n >= 128) {
            int count = n & 127;
            if (count == 0 || count > 4 || offset > limit - count || b[offset] == 0)
                throw new IllegalArgumentException();
            long length = 0;
            for (int i = 0; i < count; i++) length = (length << 8) | (b[offset++] & 255);
            if (length < 128 || length > Integer.MAX_VALUE) throw new IllegalArgumentException();
            n = (int) length;
        }
        if (n > limit - offset) throw new IllegalArgumentException();
        return new Tlv(tag, offset, offset + n);
    }
    static boolean pfxWithMac(byte[] b) {
        try {
            Tlv root = tlv(b, 0, b.length);
            if (root.tag != 0x30 || root.end != b.length) return false;
            Tlv version = tlv(b, root.start, root.end);
            if (version.tag != 2 || version.end - version.start != 1 || b[version.start] != 3) return false;
            Tlv content = tlv(b, version.end, root.end);
            if (content.tag != 0x30) return false;
            Tlv oid = tlv(b, content.start, content.end);
            // authSafe ContentInfo must have id-data for password-integrity PFX.
            byte[] dataOid = {0x2a,(byte)0x86,0x48,(byte)0x86,(byte)0xf7,0x0d,1,7,1};
            if (oid.tag != 6 || !Arrays.equals(b, oid.start, oid.end, dataOid, 0, dataOid.length)) return false;
            Tlv explicit = tlv(b, oid.end, content.end);
            if (explicit.tag != 0xa0 || explicit.end != content.end) return false;
            Tlv octets = tlv(b, explicit.start, explicit.end);
            if (octets.tag != 4 || octets.end != explicit.end || octets.start == octets.end) return false;
            Tlv mac = tlv(b, content.end, root.end);
            return mac.tag == 0x30 && mac.start < mac.end && mac.end == root.end;
        } catch (IllegalArgumentException ex) { return false; }
    }
    static boolean causedBy(Throwable ex, Class<?> type) {
        for (int i = 0; ex != null && i < 32; i++, ex = ex.getCause())
            if (type.isInstance(ex)) return true;
        return false;
    }
    static String loadCode(Exception ex) {
        if (causedBy(ex, NoSuchAlgorithmException.class) || causedBy(ex, NoSuchProviderException.class))
            return "UNSUPPORTED_ALGORITHM";
        if (causedBy(ex, UnrecoverableKeyException.class) ||
            causedBy(ex, javax.crypto.BadPaddingException.class) ||
            causedBy(ex, javax.crypto.AEADBadTagException.class))
            return "PASSWORD_OR_INTEGRITY_REJECTED";
        // Only fixed categories, never exception text.
        // JDK reports a MAC failure as an IOException with this constant phrase.
        for (Throwable t = ex; t != null;) {
            String msg = t.getMessage();
            if (msg != null && (msg.contains("Integrity check failed") || msg.contains("keystore password was incorrect")))
                return "PASSWORD_OR_INTEGRITY_REJECTED";
            Throwable next = t.getCause();
            if (next == t) break;
            t = next;
        }
        return ex instanceof IOException ? "PKCS12_READ_OR_INTEGRITY_REJECTED" : "PKCS12_LOAD_REJECTED";
    }
    static KeyStore load(byte[] bytes, char[] password) throws Exception {
        KeyStore ks = KeyStore.getInstance("PKCS12", "SUN");
        try (ByteArrayInputStream in = new ByteArrayInputStream(bytes)) { ks.load(in, password); }
        return ks;
    }
    static void diagnose(Path pinPath) throws Exception {
        String b64 = System.getenv("ARC_TV_KEYSTORE_BASE64");
        String alias = System.getenv("ARC_TV_KEY_ALIAS");
        String store = System.getenv("ARC_TV_STORE_PASSWORD");
        String key = System.getenv("ARC_TV_KEY_PASSWORD");
        if (b64 == null || b64.isEmpty() || alias == null || alias.isEmpty() ||
            store == null || store.isEmpty() || key == null || key.isEmpty()) {
            fail("SECRET_PRESENCE", "REQUIRED_VALUE_MISSING"); return;
        }
        pass("SECRET_PRESENCE");
        byte[] bytes = null, signature = null;
        char[] storePassword = store.toCharArray(), keyPassword = key.toCharArray();
        try {
            try {
                // GNU base64 accepts LF, not arbitrary whitespace. Require canonical padded encoding.
                String normalized = b64.replace("\n", "");
                bytes = Base64.getDecoder().decode(normalized);
                if (bytes.length == 0 || !Base64.getEncoder().encodeToString(bytes).equals(normalized))
                    throw new IllegalArgumentException();
                pass("BASE64");
            } catch (IllegalArgumentException ex) { fail("BASE64", "INVALID_BASE64"); return; }
            if (!pfxWithMac(bytes)) { fail("PKCS12_STRUCTURE", "NOT_DER_PFX_V3_WITH_MAC"); return; }
            pass("PKCS12_STRUCTURE");
            try {
                if (Runtime.version().feature() != 17) { fail("JAVA17_PROVIDER", "WRONG_JAVA_VERSION"); return; }
                Security.setProperty("keystore.type.compat", "false");
                KeyStore.getInstance("PKCS12", "SUN");
                pass("JAVA17_PROVIDER");
            } catch (GeneralSecurityException ex) { fail("JAVA17_PROVIDER", "PKCS12_PROVIDER_UNAVAILABLE"); return; }
            KeyStore ks;
            try {
                ks = load(bytes, storePassword);
                pass("STORE_PASSWORD_AND_MAC");
            } catch (Exception ex) {
                String code = loadCode(ex);
                // Read-only diagnostic cross-check of the second configured credential.
                // Never accept it as a fallback for a failed configured store password.
                if (!Arrays.equals(storePassword, keyPassword)) {
                    try {
                        load(bytes, keyPassword);
                        code = "STORE_PASSWORD_REJECTED_KEY_PASSWORD_OPENS_FILE";
                    } catch (Exception ignored) {
                        // Both configured values rejected; no secret or message is emitted.
                    }
                }
                fail("STORE_PASSWORD_AND_MAC", code);
                return;
            }
            if (!ks.containsAlias(alias)) {
                String stripped = alias.strip();
                fail("ALIAS", !alias.equals(stripped) && ks.containsAlias(stripped)
                    ? "ALIAS_WHITESPACE_MISMATCH" : "ALIAS_NOT_FOUND");
                return;
            }
            if (!ks.isKeyEntry(alias)) { fail("ALIAS", "NOT_A_KEY_ENTRY"); return; }
            pass("ALIAS");
            java.security.cert.Certificate cert = ks.getCertificate(alias);
            if (!(cert instanceof X509Certificate x509)) {
                fail("CERTIFICATE_SHA256", "X509_CERTIFICATE_MISSING");
                return;
            }
            // Pin checked even if the private-key password is wrong.
            try {
                String expected = Files.readString(pinPath).strip().toLowerCase(Locale.ROOT);
                if (!expected.matches("[0-9a-f]{64}")) fail("CERTIFICATE_SHA256", "INVALID_ENROLLED_PIN");
                else {
                    byte[] digest = MessageDigest.getInstance("SHA-256").digest(x509.getEncoded());
                    if (MessageDigest.isEqual(digest, HexFormat.of().parseHex(expected))) pass("CERTIFICATE_SHA256");
                    else fail("CERTIFICATE_SHA256", "PIN_MISMATCH");
                    Arrays.fill(digest, (byte) 0);
                }
            } catch (IOException | GeneralSecurityException | IllegalArgumentException ex) {
                fail("CERTIFICATE_SHA256", "PIN_OR_CERTIFICATE_READ_ERROR");
            }
            PrivateKey privateKey = null;
            try {
                Key recovered = ks.getKey(alias, keyPassword);
                if (!(recovered instanceof PrivateKey pk)) { fail("PRIVATE_KEY_PASSWORD", "NOT_A_PRIVATE_KEY"); return; }
                privateKey = pk;
                pass("PRIVATE_KEY_PASSWORD");
            } catch (UnrecoverableKeyException ex) { fail("PRIVATE_KEY_PASSWORD", "PRIVATE_KEY_PASSWORD_REJECTED"); return; }
              catch (GeneralSecurityException ex) { fail("PRIVATE_KEY_PASSWORD", "PRIVATE_KEY_RECOVERY_FAILED"); return; }
            try {
                if (!"RSA".equalsIgnoreCase(privateKey.getAlgorithm())) {
                    fail("MEMORY_SIGN_VERIFY", "UNEXPECTED_KEY_ALGORITHM"); return;
                }
                byte[] challenge = new byte[32];
                new SecureRandom().nextBytes(challenge);
                Signature signer = Signature.getInstance("SHA256withRSA");
                signer.initSign(privateKey);
                signer.update(challenge);
                signature = signer.sign();
                Signature verifier = Signature.getInstance("SHA256withRSA");
                verifier.initVerify(x509.getPublicKey());
                verifier.update(challenge);
                if (verifier.verify(signature)) pass("MEMORY_SIGN_VERIFY");
                else fail("MEMORY_SIGN_VERIFY", "SIGNATURE_VERIFICATION_FAILED");
                Arrays.fill(challenge, (byte) 0);
            } catch (GeneralSecurityException ex) {
                fail("MEMORY_SIGN_VERIFY", "SIGNING_OR_VERIFICATION_ERROR");
            } finally {
                try { privateKey.destroy(); } catch (Exception ignored) {}
            }
        } finally {
            if (bytes != null) Arrays.fill(bytes, (byte) 0);
            if (signature != null) Arrays.fill(signature, (byte) 0);
            Arrays.fill(storePassword, '\0');
            Arrays.fill(keyPassword, '\0');
        }
    }
    public static void main(String[] args) {
        boolean unexpected = false;
        try { diagnose(Path.of(args[0])); }
        catch (Exception ex) { unexpected = true; }
        boolean success = !unexpected;
        for (var entry : results.entrySet()) {
            System.out.println("SIGNING_DIAG " + entry.getKey() + " " + entry.getValue());
            success &= entry.getValue().equals("PASS");
        }
        if (unexpected) System.out.println("SIGNING_DIAG INTERNAL FAIL UNEXPECTED_DIAGNOSTIC_ERROR");
        System.out.println("SIGNING_DIAG RESULT " + (success ? "PASS" : "FAIL"));
        if (!success) System.exit(1);
    }
}
