package dev.amc2002.plexprobe.log;

/** One-line, redacted description of an exception: the cause chain, then the root cause's top three frames. */
public final class Errors {
    private Errors() {}

    public static String describe(Throwable t) {
        StringBuilder sb = new StringBuilder();
        Throwable root = t;
        for (Throwable c = t; c != null; c = c.getCause() == c ? null : c.getCause()) {
            if (sb.length() > 0) sb.append(" <- ");
            sb.append(c.getClass().getSimpleName()).append(": ").append(c.getMessage());
            root = c;
        }
        StackTraceElement[] st = root.getStackTrace();
        for (int i = 0; i < st.length && i < 3; i++) {
            sb.append(i == 0 ? " @ " : " | ").append(st[i].getClassName()).append('.').append(st[i].getMethodName())
                .append(':').append(st[i].getLineNumber());
        }
        return Redact.text(sb.toString());
    }
}
