# Fixed-point numbers
An ATmega328P has no hardware for decimal numbers. Every `float` calculation runs a small library routine, which is slow and takes flash. **Fixed-point** does the job with whole numbers.

### The idea
Store the temperature 23.5 as 235 and remember "this is in tenths". Fixed-point is the same trick, but with a power of two instead of ten, because the chip can shift quickly.

**Q8.8** means 8 integer bits and 8 fraction bits. The stored number is the real value times 256:
```
int16_t t = 23.5 * 256;      // 6016, worked out by the compiler
```

### Calculating
| Job | Code for Q8.8 |
|---|---|
| Add | `a + b` |
| Multiply | `((int32_t)a * b) >> 8` |
| Divide | `((int32_t)a << 8) / b` |
| Whole part | `a >> 8` |

After multiplying, the result is 256 times too big, so shift it back. Use `int32_t` in between, or it overflows.

### How much faster is it?
Measured in clock cycles on an ATmega328P, without rounding or saturating:

| Job | Q8.8 | `float` |
|---|---|---|
| Add | 2 | 111 |
| Multiply | 50 | 134 |
| Divide | 640 | 472 |

Adding is where fixed-point shines. But look at the last row: the chip has no divide instruction, and dividing a 32-bit number is slower than a float division. If you can, multiply by the inverse instead: `x * 0.1` rather than `x / 10`.

### Choosing a format
- **Integer bits** set the range. Signed Q8.8 goes from -128 to just under 128. In this app the integer bits include the sign bit.
- **Fraction bits** set the step size. 8 fraction bits give steps of 1/256, about 0.004. Rounding is wrong by at most **half a step**.

Every bit you give to one side is taken from the other.

@@GO calc|Try it: the calculator

@@GO format|Play: pick the format
