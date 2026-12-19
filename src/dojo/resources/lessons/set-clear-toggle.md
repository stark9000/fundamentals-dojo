# Set, clear and toggle a bit
Eight pins share one register. If you want to change one pin, you must leave the other seven alone.

### Make a mask
A **mask** is a number with a 1 only where you want to work. To get a 1 at bit 3, push a 1 three places to the left:
```
1 << 3        // 0b00001000
```

### Then combine it with the register
| Job | Code | Why it works |
|---|---|---|
| Set (turn on) | `PORTB \|= (1 << 3);` | OR with 1 gives 1. OR with 0 changes nothing. |
| Clear (turn off) | `PORTB &= ~(1 << 3);` | AND with 0 gives 0. AND with 1 changes nothing. |
| Toggle (flip) | `PORTB ^= (1 << 3);` | XOR with 1 flips. XOR with 0 changes nothing. |

For clearing, `~` flips the mask, so it becomes 0 at bit 3 and 1 everywhere else.

### Several bits at once
```
PORTC |= (1 << 2) | (1 << 4);     // set both
PORTC &= ~((1 << 2) | (1 << 4));  // clear both
```

### The classic mistake
`PORTB = (1 << 3);` with a plain `=` also turns bit 3 on, but it switches **every other pin off**.

@@GO bit:1|Practise: levels 1 to 5
