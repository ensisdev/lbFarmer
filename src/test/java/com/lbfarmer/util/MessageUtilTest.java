package com.lbfarmer.util;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MessageUtilTest {
    private static final PlainTextComponentSerializer PLAIN = PlainTextComponentSerializer.plainText();

    @Test
    void componentRendersPlainText() {
        assertEquals("Hello world", PLAIN.serialize(MessageUtil.component("Hello world")));
    }

    @Test
    void componentRendersMiniMessageTags() {
        Component component = MessageUtil.component("<red>Error");
        String legacy = MessageUtil.color("<red>Error");
        assertTrue(legacy.contains("§c"), "expected red legacy code, got: " + legacy);
        assertEquals("Error", PLAIN.serialize(component));
    }

    @Test
    void componentSubstitutesPlaceholders() {
        Component component = MessageUtil.component("Price: {price}", Map.of("price", 10.5));
        assertEquals("Price: 10.5", PLAIN.serialize(component));
    }

    @Test
    void placeholderValuesAreEscapedAgainstTagInjection() {
        Component component = MessageUtil.component("Value: {v}", Map.of("v", "<red>"));
        assertEquals("Value: <red>", PLAIN.serialize(component));
    }

    @Test
    void legacyAmpersandColorsAreSupported() {
        assertEquals("§aGreen", MessageUtil.color("&aGreen"));
    }

    @Test
    void prefixedPrependsBrandedPrefix() {
        Component component = MessageUtil.prefixed("done", Map.of());
        String text = PLAIN.serialize(component);
        assertTrue(text.startsWith("[lbFarmer]"), "expected prefix, got: " + text);
        assertTrue(text.endsWith("done"));
    }

    @Test
    void nullMessageRendersEmpty() {
        assertEquals("", PLAIN.serialize(MessageUtil.component(null)));
        assertFalse(MessageUtil.color(null).contains("null"));
    }
}
