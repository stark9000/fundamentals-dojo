# 16 bits and C's int
On an Arduino Nano (AVR), an `int` has **16 bits**. On an ESP32 or ESP8266 it has 32. The same code can behave differently.

| Type on AVR | Bits | Range |
|---|---|---|
| `uint8_t` | 8 | 0 to 255 |
| `int` | 16 | -32768 to 32767 |
| `unsigned int` | 16 | 0 to 65535 |
| `long` | 32 | about -2.1 to 2.1 billion |

### Small types grow first
C never calculates in 8 bits. A `uint8_t` is turned into an `int` before anything happens to it. That is why `~` of a byte has 16 bits: `~0x08` is `0xFFF7`. Storing it back in a byte keeps only the low 8 bits, `0xF7`.

### Shifting too far
`1` is an `int`, so on an AVR `1 << 20` pushes the 1 out of the number. Start with a 32-bit 1 instead:
```
1UL << 20        // unsigned long: correct
```

### Multiplying too much
`300 * 300` is 90000, which does not fit in a 16-bit `int`. Make one side long:
```
300L * 300       // 90000
```
Putting the result in a `long` is **not** enough: the multiplication has already overflowed by then.

### Two bytes into one number
```
uint16_t value = ((uint16_t)high << 8) | low;
```

@@GO bit:15|Practise: levels 15 and 16
