# Write a field
Bits 2..0 of `TCCR1B` select the Timer1 clock. To choose clk/64 you must write 3 (`011`) there and leave the other bits alone.

### Why OR is not enough
OR can only turn bits **on**. If the field already holds 4 (`100`), then OR with 3 gives `111`, which is 7. That is a completely different setting.

### Clear first, then set
```
TCCR1B = (TCCR1B & ~(7 << 0)) | (3 << 0);
```

1. `7 << 0` is a mask with three 1s, as wide as the field.
2. `& ~mask` makes the field 000 and keeps everything else.
3. `| (3 << 0)` drops the new value into the empty place.

For a field that starts at a higher bit, use that bit number in both shifts. The ADC reference is 2 bits wide and starts at bit 6:
```
ADMUX = (ADMUX & ~(3 << 6)) | (1 << 6);
```

### Two statements also work
```
TCCR1B &= ~7;
TCCR1B |= 3;
```
This is easy to read, but the register holds 000 for a moment, which stops the timer briefly. The one-line version writes the register only once.

@@GO bit:10|Practise: level 10
