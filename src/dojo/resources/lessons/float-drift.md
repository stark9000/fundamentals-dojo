# Why floats drift
A `float` has 32 bits: 1 for the sign, 8 for the size and 23 for the digits. That gives about **7 decimal digits**, no matter how big the number is. On an AVR, `double` is the same 32-bit type.

### Problem 1: 0.1 does not exist
In binary, 0.1 goes on forever, like 1/3 in decimal. The float stores the nearest value it has. One addition is off by almost nothing, but a million additions are not.

### Problem 2: small steps get lost
The bigger a float is, the bigger the gap to the next one. At 16,777,216 the gap is 2, so:
```
float f = 16777216;
f = f + 1;            // still 16777216!
```
The 1 is simply swallowed. The same happens when you add a tiny sensor change to a large total.

### What to do
- **Count in whole numbers.** Add 1 to a `long` and multiply by 0.1 only when you show it.
- **Use fixed-point.** It rounds the step once, so the error grows slowly and evenly, and a step that fits is never lost.
- **Never compare floats with `==`.** Check that the difference is small instead.
- **Use `millis()` for time**, not a float that you keep adding to.

@@GO drift|Try it: the drift demo
