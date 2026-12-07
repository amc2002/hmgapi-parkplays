package dev.amc2002.plexprobe.play;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Picks decoders for a MIME type one at a time, skipping any whose capabilities query throws. Media3 1.4.1 gives up
 * the whole lookup when the FIRST matching decoder throws on API <= 23 (MediaCodecUtil.getDecoderInfosInternal);
 * this keeps going instead. Android types stay out of this class so it can be tested on the PC.
 */
public final class SafeCodecs {
    /** One MediaCodecList entry. capabilities() returns the platform CodecCapabilities, or throws. */
    public abstract static class Entry {
        public final String name;
        public final boolean encoder;
        public final String[] types;

        public Entry(String name, boolean encoder, String... types) {
            this.name = name;
            this.encoder = encoder;
            this.types = types;
        }

        public abstract Object capabilities(String type) throws Exception;
    }

    public static final class Usable {
        public final String name;
        public final String codecType; // the type as the codec spells it
        public final Object capabilities;

        Usable(String name, String codecType, Object capabilities) {
            this.name = name;
            this.codecType = codecType;
            this.capabilities = capabilities;
        }
    }

    public static final class Result {
        public final List<Usable> usable;
        public final List<String> skipped; // "<name>: <Exception>: <message>"

        Result(List<Usable> usable, List<String> skipped) {
            this.usable = Collections.unmodifiableList(usable);
            this.skipped = Collections.unmodifiableList(skipped);
        }
    }

    private SafeCodecs() {}

    public static Result pick(List<? extends Entry> entries, String mime) {
        List<Usable> usable = new ArrayList<>();
        List<String> skipped = new ArrayList<>();
        for (Entry e : entries) {
            if (e.encoder) continue;
            String type = null;
            for (String t : e.types) if (t.equalsIgnoreCase(mime)) { type = t; break; }
            if (type == null) continue;
            try {
                usable.add(new Usable(e.name, type, e.capabilities(type)));
            } catch (Throwable t) {
                skipped.add(e.name + ": " + t.getClass().getSimpleName() + ": " + t.getMessage());
            }
        }
        return new Result(usable, skipped);
    }
}
