/*
 * Copyright (c) 2026 Karagatan LLC.
 * SPDX-License-Identifier: Apache-2.0
 */

package com.arpabet.value;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * How {@code jsonify} quotes text, against what the Go implementation writes
 * (conformance/print.go): which characters are printable, for every character
 * of Unicode, and the quoting of texts drawn from every plane, as a value and
 * as a map key. Unlike the rest of the corpus this text is not limited to
 * characters that every Unicode version classifies alike: the table is Go's,
 * whatever the JDK knows.
 */
class QuoteGoldenTest {

    @Test
    void everyCharacterIsPrintableAsInGo() throws IOException {
        final List<String[]> lines = GoldenTest.load("isprint.tsv");
        assertEquals("unicode", lines.get(0)[0]);
        assertEquals(lines.get(0)[1], GoPrint.UNICODE,
                "GoPrint.java is of another Unicode version than the corpus: in conformance/, "
                        + "go run . -java-table ../src/main/java/com/arpabet/value/GoPrint.java");
        final boolean[] printable = new boolean[Character.MAX_CODE_POINT + 1];
        for (String[] f : lines.subList(1, lines.size())) {
            final int first = Integer.parseInt(f[0], 16);
            final int last = Integer.parseInt(f[1], 16);
            for (int r = first; r <= last; r++) {
                printable[r] = true;
            }
        }
        int wrong = 0;
        int firstWrong = -1;
        for (int r = 0; r <= Character.MAX_CODE_POINT; r++) {
            if (GoQuote.isPrint(r) != printable[r]) {
                wrong++;
                if (firstWrong < 0) {
                    firstWrong = r;
                }
            }
        }
        assertEquals(0, wrong, wrong + " characters are printable where Go says otherwise, the first U+"
                + Integer.toHexString(Math.max(firstWrong, 0)));
    }

    @Test
    void textIsQuotedAsInGo() throws IOException {
        final GoldenTest.Report r = new GoldenTest.Report("quote.tsv");
        for (String[] f : GoldenTest.load("quote.tsv")) {
            r.lines++;
            final String text = GoldenTest.text(f[0]);
            final String shown = f[0];
            r.same("jsonify of text", shown, GoldenTest.text(f[1]), Value.utf8(text).jsonify());
            r.same("jsonify of a key", shown, GoldenTest.text(f[2]),
                    MapValue.builder().put(text, BoolValue.TRUE).build().jsonify());
        }
        r.done();
    }

    @Test
    void charactersNewerThanTheJdkArePrintable() {
        // Assigned in Unicode 14 to 17, after the tables of JDK 17: written as
        // they are, as Go writes them, on every JDK.
        for (int r : new int[] {0x1FAE0, 0x1FAE8, 0x0870, 0x1E030, 0x31350}) {
            assertTrue(GoQuote.isPrint(r), "U+" + Integer.toHexString(r));
            final String text = new String(Character.toChars(r));
            assertEquals('"' + text + '"', Value.utf8(text).jsonify());
        }
    }
}
