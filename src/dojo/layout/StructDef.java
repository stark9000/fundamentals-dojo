/*
 * Fundamentals Dojo - learn bits, fixed-point numbers, struct layout and C traps, hands on.
 * Copyright 2026 Saliya Ruchiranga. Sponsored by digimetz (https://digimetz.com).
 * Licensed under the Apache License, Version 2.0; see the LICENSE and NOTICE files.
 */
package dojo.layout;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** A named struct that can be used inside another one. */
public class StructDef {
    public final String name;
    public final List<Field> fields;

    public StructDef(String name, List<Field> fields) {
        this.name = name;
        this.fields = Collections.unmodifiableList(new ArrayList<Field>(fields));
    }
}
