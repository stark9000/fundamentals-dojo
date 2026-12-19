# Byte order (endianness)
Memory is a row of single bytes. A 32-bit number needs four of them, so somebody has to decide which byte comes first.

The number `0x12345678`, stored from address 0 upwards:

| Address | +0 | +1 | +2 | +3 |
|---|---|---|---|---|
| Little-endian | 78 | 56 | 34 | 12 |
| Big-endian | 12 | 34 | 56 | 78 |

- **Little-endian** puts the small end (least significant byte) first. AVR, ESP8266, ESP32, ARM Cortex-M boards and PCs work this way.
- **Big-endian** puts the big end first. Network protocols and many sensor chips send data this way.

### When it bites
Inside one chip you never notice. Trouble starts when bytes travel: over I2C, SPI, Serial, WiFi, or in a file. If both sides disagree, 1 (`0x0001`) arrives as 256 (`0x0100`).

### The fix
Don't copy the bytes straight into a variable. Read the datasheet, then build the number yourself:
```
// the sensor sends the high byte first
uint16_t value = ((uint16_t)buf[0] << 8) | buf[1];
```
This works on every chip, whatever its own byte order is.

**Quick check:** if your readings jump wildly when the real value changes a little, suspect swapped bytes.

@@GO order|Try it: the byte order explorer
