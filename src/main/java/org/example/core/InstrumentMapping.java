package org.example.core;

import java.nio.charset.StandardCharsets;
import java.util.List;


public class InstrumentMapping {
    private static final int MAX_INSTRUMENT_LENGTH = 7;
    private static final int MAX_INSTRUMENT_COUNT = 128;
    private static final int NOT_FOUND = -1;

    private final String[] instruments = new String[MAX_INSTRUMENT_COUNT];
    private final byte[][] instrumentBytes = new byte[MAX_INSTRUMENT_COUNT][MAX_INSTRUMENT_LENGTH];

    public InstrumentMapping(final List<String> instruments) {
        alignInstruments(instruments);
    }

    private void alignInstruments(List<String> instruments) {
        for (int i = 0; i < instruments.size(); i++) {
            this.instruments[i] = instruments.get(i);
            this.instrumentBytes[i] = instruments.get(i).getBytes(StandardCharsets.UTF_8);
        }
    }

    public byte[] getInstrumentBytes(final int instrumentIndex) {
        return instrumentBytes[instrumentIndex];
    }

    public int getInstrumentIndex(final String instrument) {
        for (int i = 0; i < instruments.length; i++) {
            if (instrument.equals(instruments[i])) {
                return i;
            }
        }
        return NOT_FOUND;
    }
}
