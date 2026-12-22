package com.sp.render.hud;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class FunCoinHudTest {

    @Test
    @DisplayName("The coin counter reads coins out of the goal")
    void label() {
        assertEquals("3 / 10", FunCoinHud.label(3, 10));
        assertEquals("0 / 5", FunCoinHud.label(0, 5));
    }
}
