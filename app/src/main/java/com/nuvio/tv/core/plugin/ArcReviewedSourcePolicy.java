package com.nuvio.tv.core.plugin;

import java.util.*;
import java.io.*;
import java.security.*;

/** Admission for bulk consent. A manifest's own claims never establish authorization. */
public final class ArcReviewedSourcePolicy {
    public static final class Evidence {
        public final String repository, item, version, digest;
        public final boolean authorized, runtimeVerified, elevated;
        public Evidence(String repository, String item, String version, String digest,
                        boolean authorized, boolean runtimeVerified, boolean elevated) {
            this.repository=repository; this.item=item; this.version=version; this.digest=digest;
            this.authorized=authorized; this.runtimeVerified=runtimeVerified; this.elevated=elevated;
        }
    }
    // No third-party source has been authorized and reviewed in this build.
    // Enrollment requires separately reviewed rights, scope, runtime and exact content digest.
    private static final List<Evidence> ENROLLED = Collections.emptyList();
    public static String reviewedDigest(String repository, String item, String version, File code) {
        for (Evidence e : ENROLLED) {
            if (e.repository.equals(repository) && e.item.equals(item) && e.version.equals(version)) {
                String actual = digest(code);
                if (eligible(e, repository, item, version, actual, true)) return actual;
            }
        }
        return null;
    }
    public static boolean eligible(Evidence e, String repository, String item, String version,
                                   String digest, boolean manifestEnabled) {
        return e != null && manifestEnabled && e.authorized && e.runtimeVerified && !e.elevated
            && digest != null && digest.matches("[0-9a-f]{64}")
            && Objects.equals(e.repository, repository) && Objects.equals(e.item, item)
            && Objects.equals(e.version, version) && Objects.equals(e.digest, digest);
    }
    private static String digest(File file) {
        if (file == null || !file.isFile() || file.length() > 4L*1024*1024) return null;
        try (InputStream in = new FileInputStream(file)) {
            MessageDigest sha = MessageDigest.getInstance("SHA-256");
            byte[] buf = new byte[8192]; int n; long total=0;
            while ((n=in.read(buf))!=-1) {
                if ((total+=n)>4L*1024*1024) return null;
                sha.update(buf,0,n);
            }
            StringBuilder out=new StringBuilder();
            for(byte b:sha.digest()) out.append(String.format(Locale.ROOT,"%02x",b & 255));
            return out.toString();
        } catch (IOException | GeneralSecurityException | SecurityException ignored) { return null; }
    }
    /** Command row is not a provider. Toggles only eligible entries and never approves. */
    public static void toggleEligible(boolean[] eligible, boolean[] choices) {
        if (choices.length != eligible.length + 1) throw new IllegalArgumentException("Invalid selection shape");
        boolean select = false;
        for(int i=0;i<eligible.length;i++) if(eligible[i] && !choices[i+1]) select=true;
        for(int i=0;i<eligible.length;i++) if(eligible[i]) choices[i+1]=select;
        choices[0]=false;
    }
    /** Static shape only; never executes, fetches or authorizes a plugin. */
    public static boolean manifestEntry(String id,String version,String filename) {
        return id!=null && id.matches("[A-Za-z0-9][A-Za-z0-9._-]{0,127}")
            && version!=null && !version.trim().isEmpty() && version.length()<=80
            && filename!=null && filename.length()<=256
            && filename.matches("[A-Za-z0-9_.-]+(?:/[A-Za-z0-9_.-]+)*\\.js")
            && !Arrays.asList(filename.split("/")).contains("..")
            && !Arrays.asList(filename.split("/")).contains(".");
    }
}
