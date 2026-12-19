# Fundamentals Dojo

**Sponsored by [digimetz](https://digimetz.com)**

![A solved level in the Bit Dojo, with every step shown in bits](screenshots/bit-dojo.png)

Eleven short lessons and four hands-on labs for people learning how microcontrollers really handle numbers:

1. **Bit Dojo** - 16 levels of C bit manipulation (set/clear/toggle, fields, nibble and byte swaps, lowest-set-bit tricks).
   Type real C: `DDRB |= (1 << PB3);`, `bitSet(PORTB, 3);`, `TCCR1B &= ~7; TCCR1B |= 3;`, `result = (PIND & 8) != 0;`.
   Your code is tested against every value the register can hold (256, or 65,536 for 16 bits). Click the top row of
   bits to try other values. **Step by step** shows every operation of your code with its bits, as C works it out.
   The numbered tiles pick a level: green is solved, half green is solved with a hint.
2. **Fixed-point lab** - Qm.n calculator vs float32/double, a "pick the smallest format" game, and a drift/absorption demo.
   The calculator shows how long each operation takes on a Nano, measured for every format.
3. **Bytes & structs** - little- vs big-endian explorer, struct padding workbench (AVR vs 32-bit MCU vs packed;
   arrays, bitfields, nested structs, 64-bit types) and a quiz.
4. **C traps** - 15 pieces of code that look right but give a wrong answer. Guess the result, see why step by step on a Nano
   and on an ESP32, then repair the code. Your repair is tested on both boards.

## Screenshots
| | |
|---|---|
| ![A mistake, shown bit by bit](screenshots/mistake.png)<br>A mistake, shown bit by bit | ![C traps: right on an ESP32, wrong on a Nano](screenshots/c-traps.png)<br>C traps: right on an ESP32, wrong on a Nano |
| ![Struct packing: nested structs and padding](screenshots/struct-packing.png)<br>Struct packing: nested structs and padding | ![Bitfields, down to the single bit](screenshots/bitfields.png)<br>Bitfields, down to the single bit |
| ![Fixed-point calculator with measured times](screenshots/fixed-point.png)<br>Fixed-point calculator with measured times | ![Why floats lose small steps](screenshots/float-drift.png)<br>Why floats lose small steps |
| ![Little-endian and big-endian side by side](screenshots/byte-order.png)<br>Little-endian and big-endian side by side | ![Short lessons, linked to the labs](screenshots/lessons.png)<br>Short lessons, linked to the labs |

## Open in NetBeans 8.2
File > Open Project > select the `FundamentalsDojo` folder. Press F6 to run (main class `dojo.Main`). Java 8, Swing only, no libraries.

Text size: `A-` / `A+`, Ctrl + plus / minus / 0, or Ctrl + mouse wheel.
Settings (text size, divider position) are saved in `FundamentalsDojo.properties` in the folder the app runs from.
Delete that file to go back to the defaults.
Your score, solved levels and quiz results are in `FundamentalsDojo-progress.properties`, in the same folder.
The **Progress** button shows them and can start over.

## Recording videos
The app can play itself, full screen, while you record the screen. It shows a start window first; Esc stops it.
Your own progress is never touched.

* **AutoPlay**: goes through the levels you choose, with the lessons and a tour of the other labs.
* **PromoPlay**: a promo video with captions. Tick the scenes, or pick the full or short version.
  The words are in `test/dojo/ui/promo.txt`.

In NetBeans: Test Packages > `dojo.ui`, right-click `AutoPlay.java` or `PromoPlay.java` > Run File. These classes are not in the built jar.

## Copy as sketch
The **Copy as sketch** button in the Bit Dojo copies a complete sketch for an Arduino Nano or Uno. It runs your code for every
possible value, compares it with the reference solution and prints the real number of clock cycles. It works on a copy of
the register, so it can't disturb the board. In the C traps tab the button copies a sketch that shows the trap on any board.

## Version 1.4.0
* Struct packing: arrays, bitfields, nested structs, `uint64_t`, `int64_t` and `double`. Also in the quiz and the lesson.
  The layout rules were compared with avr-gcc, ARM gcc and the ESP8266 compiler on 1,500 random structs.
* Fixed-point calculator: real cycle counts instead of estimates, measured on a simulated ATmega328P for every format.
* Apache License 2.0, About window, app icon.
* No more `.bat` files: everything runs from NetBeans.

## Version 1.3
* New lab: C traps, with a lesson. The C engine now knows ESP32 rules and `float` as well.
* Copy as sketch.
* AutoPlay and PromoPlay moved to Test Packages, so they are no longer part of the jar.

## Version 1.2
* Step-by-step view of every operation in your code, with 8, 16 or 32 bits as C really uses.
* Progress is saved, with a level picker and a Progress window. The app continues at the first open level.
* Short lessons, linked to the levels and labs.
* AutoPlay and PromoPlay for recording videos.

## Version 1.1
* Dark theme, coloured C code and adjustable text size, taken from BitBench.
* New C engine with real AVR integer rules. Accepts comparisons, `!`, `&&`, `||`, `?:`, casts, octal, comments, several
  statements, bit names and the Arduino bit helpers; rejects broken brackets and shifts that are too far for a 16-bit `int`.
* Puzzles use only pins and register fields that exist on the ATmega328P, and never start already solved.
* Register puzzles must really store the result; PIN registers may only be read.
* Typos no longer reset the streak. "Show solution" now does, like "Skip".
* A wrong answer sets the input bits to the value that breaks it.
* "Pick the format" no longer shows the verdict before Check. The quiz reads `0x` answers as hex.
* Byte order tab warns when a value does not fit its type, and shows the right fix for each type.
* Drift demo: presets no longer crash, and each one picks a suitable fixed-point format.

## Licence
Copyright 2026 Saliya Ruchiranga. Development sponsored by **digimetz** (https://digimetz.com).

Licensed under the Apache License, Version 2.0. You may use, change and share it, also in your own products. Anything you
distribute that is based on it must include the LICENSE, keep the NOTICE text including the line "Sponsored by digimetz"
(in a NOTICE file, the documentation, or the About / credits screen), keep the header at the top of each source file, and
say in the files you changed that you changed them.

"digimetz" is a trade name of its owner. The licence gives no right to use it beyond saying where the work comes from;
modified versions must not suggest that digimetz made or endorses them.
