package com.mowtiie.writa.feature.about

import org.junit.Assert.assertEquals
import org.junit.Test

class ReflowLicenseTest {
    @Test
    fun joinsTheLinesOfEachParagraphAndDropsTheCentringSpaces() {
        val text =
            "                    GNU GENERAL PUBLIC LICENSE\r\n" +
                "                       Version 3, 29 June 2007\r\n" +
                "\r\n" +
                " Copyright (C) 2007 Free Software Foundation, Inc.\r\n" +
                " Everyone is permitted to copy and distribute\r\n" +
                "  \r\n" +
                "\r\n" +
                "  0. Definitions.\n"

        assertEquals(
            "GNU GENERAL PUBLIC LICENSE Version 3, 29 June 2007\n\n" +
                "Copyright (C) 2007 Free Software Foundation, Inc. Everyone is permitted to copy and distribute\n\n" +
                "0. Definitions.",
            reflowLicense(text),
        )
    }
}
