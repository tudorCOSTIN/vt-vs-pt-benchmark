package ro.unitbv.loom;

import java.lang.management.ManagementFactory;
import java.lang.management.OperatingSystemMXBean;

/** Descrierea mediului de rulare, pentru secțiunea de metodologie a lucrării. */
public final class Environment {

    private Environment() {}

    public static String describe() {
        Runtime rt = Runtime.getRuntime();
        StringBuilder out = new StringBuilder();
        line(out, "java.version", System.getProperty("java.version"));
        line(out, "java.vendor", System.getProperty("java.vendor"));
        line(out, "java.vm.name", System.getProperty("java.vm.name"));
        line(out, "os", System.getProperty("os.name") + " " + System.getProperty("os.version"));
        line(out, "os.arch", System.getProperty("os.arch"));
        line(out, "available processors", Integer.toString(rt.availableProcessors()));
        line(out, "max heap (MB)", Long.toString(rt.maxMemory() / (1024 * 1024)));
        OperatingSystemMXBean os = ManagementFactory.getOperatingSystemMXBean();
        if (os instanceof com.sun.management.OperatingSystemMXBean sun) {
            line(out, "physical memory (MB)", Long.toString(sun.getTotalMemorySize() / (1024 * 1024)));
        }
        line(out, "jvm arguments", String.valueOf(ManagementFactory.getRuntimeMXBean().getInputArguments()));
        return out.toString();
    }

    private static void line(StringBuilder out, String key, String value) {
        out.append(key).append(": ").append(value).append('\n');
    }
}
