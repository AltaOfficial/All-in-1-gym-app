package com.strive.app.search;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class BarcodesTest {

    @Test
    void padsFullLengthCodes() {
        assertThat(Barcodes.candidates("049000028911")).containsExactly("00049000028911");
        assertThat(Barcodes.candidates("0049000028911")).containsExactly("00049000028911");
    }

    @Test
    void expandsUpcEBeforeTryingEan8() {
        assertThat(Barcodes.candidates("04963406")).containsExactly("00049000006346", "00000004963406");
    }

    @Test
    void keepsEan8AsItIs() {
        assertThat(Barcodes.candidates("96385074")).containsExactly("00000096385074");
    }

    @Test
    void rejectsCodesThatAreNotProductBarcodes() {
        assertThat(Barcodes.candidates("https://example.com")).isEmpty();
        assertThat(Barcodes.candidates("12345")).isEmpty();
        assertThat(Barcodes.candidates("")).isEmpty();
    }
}
