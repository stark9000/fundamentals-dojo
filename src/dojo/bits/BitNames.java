/*
 * Fundamentals Dojo - learn bits, fixed-point numbers, struct layout and C traps, hands on.
 * Copyright 2026 Saliya Ruchiranga. Sponsored by digimetz (https://digimetz.com).
 * Licensed under the Apache License, Version 2.0; see the LICENSE and NOTICE files.
 */
package dojo.bits;

import java.util.HashMap;
import java.util.Map;

/** avr-libc bit-name constants for the ATmega328P registers the dojo knows (iom328p.h). */
final class BitNames {

    private static final Map<String, Integer> BITS = new HashMap<>();

    static {
        for (char p : new char[]{'B', 'C', 'D'}) {
            for (int n = 0; n < 8; n++) {
                if (p == 'C' && n == 7) continue;   // the ATmega328P has no PC7
                BITS.put("DD" + p + n, n);
                BITS.put("PORT" + p + n, n);
                BITS.put("PIN" + p + n, n);
                BITS.put("P" + p + n, n);
            }
        }
        // Timers 0 / 2 (same layout)
        for (int t : new int[]{0, 2}) {
            put("COM" + t + "A1", 7, "COM" + t + "A0", 6, "COM" + t + "B1", 5, "COM" + t + "B0", 4,
                    "WGM" + t + "1", 1, "WGM" + t + "0", 0);
            put("FOC" + t + "A", 7, "FOC" + t + "B", 6, "WGM" + t + "2", 3,
                    "CS" + t + "2", 2, "CS" + t + "1", 1, "CS" + t + "0", 0);
            put("OCIE" + t + "B", 2, "OCIE" + t + "A", 1, "TOIE" + t, 0,
                    "OCF" + t + "B", 2, "OCF" + t + "A", 1, "TOV" + t, 0);
        }
        // Timer1
        put("COM1A1", 7, "COM1A0", 6, "COM1B1", 5, "COM1B0", 4, "WGM11", 1, "WGM10", 0);
        put("ICNC1", 7, "ICES1", 6, "WGM13", 4, "WGM12", 3, "CS12", 2, "CS11", 1, "CS10", 0);
        put("ICIE1", 5, "OCIE1B", 2, "OCIE1A", 1, "TOIE1", 0, "ICF1", 5, "OCF1B", 2, "OCF1A", 1, "TOV1", 0);
        // External / pin-change interrupts
        put("ISC11", 3, "ISC10", 2, "ISC01", 1, "ISC00", 0, "INT1", 1, "INT0", 0, "INTF1", 1, "INTF0", 0);
        put("PCIE2", 2, "PCIE1", 1, "PCIE0", 0, "PCIF2", 2, "PCIF1", 1, "PCIF0", 0);
        for (int n = 0; n <= 23; n++) {
            BITS.put("PCINT" + n, n % 8);
        }
        // ADC
        put("REFS1", 7, "REFS0", 6, "ADLAR", 5, "MUX3", 3, "MUX2", 2, "MUX1", 1, "MUX0", 0);
        put("ADEN", 7, "ADSC", 6, "ADATE", 5, "ADIF", 4, "ADIE", 3, "ADPS2", 2, "ADPS1", 1, "ADPS0", 0);
        put("ACME", 6, "ADTS2", 2, "ADTS1", 1, "ADTS0", 0);
        for (int n = 0; n <= 5; n++) {
            BITS.put("ADC" + n + "D", n);
        }
        // USART0
        put("RXC0", 7, "TXC0", 6, "UDRE0", 5, "FE0", 4, "DOR0", 3, "UPE0", 2, "U2X0", 1, "MPCM0", 0);
        put("RXCIE0", 7, "TXCIE0", 6, "UDRIE0", 5, "RXEN0", 4, "TXEN0", 3, "UCSZ02", 2, "RXB80", 1, "TXB80", 0);
        put("UMSEL01", 7, "UMSEL00", 6, "UPM01", 5, "UPM00", 4, "USBS0", 3, "UCSZ01", 2, "UCSZ00", 1, "UCPOL0", 0);
        // Sleep
        put("SM2", 3, "SM1", 2, "SM0", 1, "SE", 0);
        // SREG
        put("SREG_I", 7);
    }

    private static void put(Object... kv) {
        for (int i = 0; i < kv.length; i += 2) {
            BITS.put((String) kv[i], (Integer) kv[i + 1]);
        }
    }

    private BitNames() { }

    /** Bit number for a name, or null. */
    static Integer get(String name) {
        return BITS.get(name);
    }
}
