package com.sp.world.fun;

import com.sp.block.custom.fun.SnackPlateBlock;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class SnackPlateTest {

    @Test
    @DisplayName("The food of the safe rooms gives Speed II for 8 seconds")
    void snackGivesSpeed() {
        assertEquals(160, SnackPlateBlock.SPEED_TICKS);
        assertEquals(1, SnackPlateBlock.SPEED_AMPLIFIER);
    }
}
