# Bits, bytes and hex
A microcontroller register is a row of 8 switches. Each switch is a **bit**: 1 is on, 0 is off. Bits are numbered from the right, starting at **0**.

| Bit | b7 | b6 | b5 | b4 | b3 | b2 | b1 | b0 |
|---|---|---|---|---|---|---|---|---|
| Worth | 128 | 64 | 32 | 16 | 8 | 4 | 2 | 1 |
| Example | 0 | 0 | 1 | 0 | 1 | 0 | 0 | 1 |

The example is 32 + 8 + 1 = **41**.

### Three ways to write the same number
```
41            // decimal
0b00101001    // binary: shows the switches
0x29          // hex: short, and easy to turn into bits
```

Hex is popular because **one hex digit is exactly 4 bits** (a *nibble*). Split the byte in the middle: `0010` is 2 and `1001` is 9, so `0x29`.

| Hex | 0 | 1 | 2 | 4 | 8 | 9 | A | C | F |
|---|---|---|---|---|---|---|---|---|---|
| Bits | 0000 | 0001 | 0010 | 0100 | 1000 | 1001 | 1010 | 1100 | 1111 |

### Why it matters
On an Arduino Nano, `PORTB` bit 5 **is** pin D13. Write a 1 there and the LED on the board lights up. Controlling hardware means changing the right bit.

**Watch out:** a number that starts with 0, like `010`, is *octal* in C. It means 8, not 10.
