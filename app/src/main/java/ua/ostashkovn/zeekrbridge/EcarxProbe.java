package ua.ostashkovn.zeekrbridge;

import android.content.Context;
import java.lang.reflect.Method;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Modifier;
import java.util.Locale;

/** Explicit read-only allowlist; interface names and identifiers documented by Zeekr Shortcut. */
final class EcarxProbe {
    private EcarxProbe() {}

    private static final class Reading {
        final String name, unit;
        final int id;
        final double min, max;
        Reading(String name, int id, String unit, double min, double max) {
            this.name = name; this.id = id; this.unit = unit; this.min = min; this.max = max;
        }
    }

    private static final Reading[] READINGS = {
        new Reading("Battery SOC", 0x00404000, "%", 0, 100),
        new Reading("Range", 0x00100800, "km", 0, 2000),
        new Reading("Odometer", 0x00100700, "km", 0, 3000000),
        new Reading("Outside temperature", 0x00100B00, "C", -80, 100),
        new Reading("Cabin temperature", 0x00100C00, "C", -80, 100),
        new Reading("Battery temperature", 0x00102A00, "C", -80, 120)
    };

    static String read(Context context) {
        StringBuilder out = new StringBuilder("ECARX API\n");
        Object car;
        try {
            Class<?> type = Class.forName("com.ecarx.xui.adaptapi.car.Car");
            car = type.getMethod("create", Context.class).invoke(null, context);
            if (car == null) return out.append("Car.create returned null\n").toString();
            out.append("Car.create: OK\n");
        } catch (Exception | LinkageError e) {
            return out.append("Unavailable: ").append(describe(e)).append("\n").toString();
        }
        try {
            Object sensors = invoke(car, "getSensorManager", new Class<?>[0]);
            if (sensors == null) throw new IllegalStateException("null sensor manager");
            out.append("Sensor manager: OK\n");
            for (Reading reading : READINGS) {
                out.append(reading.name).append(" [").append(String.format(Locale.US, "0x%08X", reading.id)).append("]: ");
                try {
                    Object raw = invoke(sensors, "getSensorLatestValue", new Class<?>[]{int.class}, reading.id);
                    if (raw instanceof Number) {
                        double n = ((Number) raw).doubleValue();
                        out.append(n);
                        if (!Double.isNaN(n) && !Double.isInfinite(n) && n >= reading.min && n <= reading.max) {
                            out.append(" ").append(reading.unit).append(" (candidate; verify)");
                        } else out.append(" (invalid / unsupported)");
                    } else out.append(raw == null ? "null" : "unexpected type: " + raw.getClass().getSimpleName());
                } catch (Exception | LinkageError e) { out.append(describe(e)); }
                out.append("\n");
            }
        } catch (Exception | LinkageError e) { out.append("Sensor manager: ").append(describe(e)).append("\n"); }
        try {
            Object functions = invoke(car, "getICarFunction", new Class<?>[0]);
            out.append("\nFunction manager: ").append(functions == null ? "null" : "available").append("\n");
            if (functions != null) {
                rawFunction(out, functions, "Charge-port raw status", 0x21020500);
                rawFunction(out, functions, "Ignition raw status", 0x20259000);
            }
        } catch (Exception | LinkageError e) { out.append("Function manager: ").append(describe(e)).append("\n"); }
        return out.toString();
    }

    private static void rawFunction(StringBuilder out, Object target, String label, int id) {
        out.append(label).append(": ");
        try {
            Object raw = invoke(target, "getFunctionValue", new Class<?>[]{int.class}, id);
            out.append(raw instanceof Number ? raw.toString() : "unavailable");
        } catch (Exception | LinkageError e) { out.append(describe(e)); }
        out.append("\n");
    }

    private static Object invoke(Object target, String name, Class<?>[] signature, Object... args) throws Exception {
        Method method = publicMethod(target.getClass(), name, signature);
        return method.invoke(target, args);
    }

    private static Method publicMethod(Class<?> type, String name, Class<?>[] signature) throws NoSuchMethodException {
        if (Modifier.isPublic(type.getModifiers())) {
            try {
                Method m = type.getMethod(name, signature);
                if (Modifier.isPublic(m.getDeclaringClass().getModifiers())) return m;
            } catch (NoSuchMethodException ignored) { }
        }
        for (Class<?> iface : type.getInterfaces()) {
            try { return publicMethod(iface, name, signature); } catch (NoSuchMethodException ignored) { }
        }
        Class<?> parent = type.getSuperclass();
        if (parent != null) return publicMethod(parent, name, signature);
        throw new NoSuchMethodException(name);
    }

    private static String describe(Throwable error) {
        Throwable cause = error instanceof InvocationTargetException && error.getCause() != null ? error.getCause() : error;
        return cause.getClass().getSimpleName() + (cause.getMessage() == null ? "" : ": " + cause.getMessage());
    }
}
