package com.lbfarmer.hook;

import java.lang.reflect.Method;
import java.util.Optional;

/** Small fail-closed reflection boundary for optional plugin APIs. */
public final class ReflectiveAccess {
    private ReflectiveAccess() {}

    public static Optional<Class<?>> type(String name) {
        try { return Optional.of(Class.forName(name, false, ReflectiveAccess.class.getClassLoader())); }
        catch (LinkageError | ClassNotFoundException ignored) { return Optional.empty(); }
    }

    public static Optional<Object> call(Object target, String method, Object... args) {
        if (target == null) return Optional.empty();
        Class<?> type = target instanceof Class<?> c ? c : target.getClass();
        for (Method candidate : type.getMethods()) {
            if (!candidate.getName().equals(method) || candidate.getParameterCount() != args.length) continue;
            try {
                candidate.setAccessible(true);
                return Optional.ofNullable(candidate.invoke(target instanceof Class<?> ? null : target, args));
            } catch (ReflectiveOperationException | RuntimeException | LinkageError ignored) { }
        }
        return Optional.empty();
    }

    public static Optional<Object> callAny(Object target, String[] methods, Object... args) {
        for (String method : methods) {
            Optional<Object> result = call(target, method, args);
            if (result.isPresent()) return result;
        }
        return Optional.empty();
    }
}
