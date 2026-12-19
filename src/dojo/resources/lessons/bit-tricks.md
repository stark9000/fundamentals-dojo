# Useful bit tricks
### Swap two halves
Move each half to the other side, then join them:
```
((val & 0x0F) << 4) | (val >> 4)     // 0xA5 becomes 0x5A
```

### What minus 1 does
Subtracting 1 turns the lowest 1 into 0, and every 0 below it into 1:
```
val       0b01101000
val - 1   0b01100111
```
So `val & (val - 1)` **removes the lowest 1**. If the result is 0, then `val` had only one bit set (or none), which is a quick test for powers of two.

### What a minus sign does
Computers store `-val` as "flip every bit, then add 1". Everything above the lowest 1 ends up flipped, and that 1 itself stays:
```
 val      0b01101000
-val      0b10011000
```
So `val & -val` **keeps only the lowest 1**.

### A row of ones
```
(1 << 5) - 1     // 0b00011111: five ones
```
This is the easy way to build a mask when you know how many bits you need.

@@GO bit:11|Practise: levels 11 to 14
