# Structs and padding
You might expect this struct to take 1 + 4 + 1 = 6 bytes:
```
struct Packet {
    uint8_t  id;
    uint32_t time;
    uint8_t  flags;
};
```
On an AVR it does. On an ESP32 it takes **12**.

### Why
A 32-bit CPU reads 4 bytes in one go, but it wants them at an address that divides by 4. So the compiler adds unused **padding** bytes:

- Each field starts at a multiple of its own size (1, 2, 4 or 8).
- The total is rounded up to a multiple of the largest field, so that arrays of the struct also line up.

Here that means 3 padding bytes after `id` and 3 more at the end. An AVR handles one byte at a time, so it never pads.

### Make it smaller
Put the **widest fields first**: `time`, `id`, `flags` takes 8 bytes instead of 12.

### Arrays and structs inside structs
An **array** is aligned like one of its elements: `uint8_t name[5]` can start anywhere, `int16_t samples[3]` needs an even address. A **nested struct** is aligned like its widest member, and it brings its own padding along.

### Bitfields
Small values can share a byte. The number after the colon is the width in bits:
```
struct Status {
    uint8_t on    : 1;
    uint8_t mode  : 3;
    uint8_t level : 4;
};
```
That is 8 bits, so one byte instead of three. On the chips here the first field gets the lowest bits. A field that doesn't fit into the rest of its `uint8_t` starts a new one on an ESP32, but is split over two bytes on an AVR. So use bitfields to save RAM, not to describe bytes that travel between devices.

### Watch the type sizes
`double` has 8 bytes on an ESP32 but only **4 on an AVR**, where it is the same as `float`. `uint64_t` has 8 bytes everywhere, and on a 32-bit chip it must start at a multiple of 8.

### Sending structs
Never send a raw struct from a Nano to an ESP32: the fields sit in different places. Either send each field as separate bytes, or use `__attribute__((packed))` on **both** sides to remove the padding. Packed fields can be slower to read, and both chips must also use the same byte order.

@@GO struct|Try it: the struct workbench

@@GO quiz|Play: the quiz
