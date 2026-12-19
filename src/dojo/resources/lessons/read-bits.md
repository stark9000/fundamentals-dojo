# Read bits and fields
Reading `PIND` gives you all eight pins of port D at once. You usually want only some of them.

### Test one bit
AND with a mask keeps that bit and makes all others 0:
```
PIND & (1 << 3)        // 0 or 8
```
When the pin is HIGH the answer is **8**, not 1. That is fine inside an `if`, because anything that is not 0 counts as true. If you need exactly 0 or 1, use one of these:
```
(PIND >> 3) & 1
(PIND & (1 << 3)) != 0
```

### Read a group of bits
Several neighbouring bits often hold one number, called a **field**. Two steps:

1. **Shift** the field down to bit 0.
2. **Mask** it, to remove whatever was above it.

```
(SMCR >> 1) & 0x07     // 3 bits, starting at bit 1
```

| Field width | 1 bit | 2 bits | 3 bits | 4 bits |
|---|---|---|---|---|
| Mask | `0x01` | `0x03` | `0x07` | `0x0F` |

### Mind the brackets
C does `==` before `&`. So `PIND & 8 == 8` means `PIND & (8 == 8)`, which is `PIND & 1`: the wrong pin! Always write `(PIND & 8) == 8`.

**Never write to a PIN register by accident:** on the ATmega328P, writing a 1 to a `PINx` bit toggles that output pin.

@@GO bit:6|Practise: levels 6 to 9
