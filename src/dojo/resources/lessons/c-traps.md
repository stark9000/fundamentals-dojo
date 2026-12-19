# Stay out of C's traps
C trusts you. It gives no error when a number overflows, a type changes or a test makes no sense. These habits catch most of the trouble.

### Before you calculate
- **Ask how big the result can get.** On a Nano an `int` ends at 32767. Make one number long: `300L * 300`, or `(long)w * w`.
- **Convert first, not last.** `float f = 5 / 2;` is 2.0, because the division is done before the `float`. Write `5 / 2.0`.
- **Multiply before you divide** with whole numbers: `done * 100 / 10`, not `done / 10 * 100`.

### When you compare
- **Two signs to compare, one to store:** `if (x == 5)`, not `if (x = 5)`.
- **Put brackets around `&` and `|`:** `(pins & 8) == 8`.
- **Don't mix signed and unsigned.** Next to an `unsigned int`, -1 becomes a huge number.
- **Never use `==` on floats.** Ask whether they are close: `fabs(a - b) < 0.001`.

### When you choose a type
- **Counting down?** Use a signed type. `uint8_t i` is never below 0.
- **Use `uint8_t`, `int16_t`, `uint32_t`** when the size matters. They are the same on every board; `int` is not.
- **Keep times from `millis()` in an `unsigned long`.**

### Let the compiler help
In the Arduino IDE, open *File > Preferences* and set *Compiler warnings* to **All**. It will point at several of these traps for you.

@@GO traps|Practise: the C traps
