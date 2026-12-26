/*
 * The MIT License
 *
 * Copyright (c) 2004-2009, Sun Microsystems, Inc., Kohsuke Kawaguchi, Daniel Dyer, Seiji Sogabe, Tom Huybrechts, Yahoo!, Inc.
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in
 * all copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN
 * THE SOFTWARE.
 */

package hudson.tasks.junit;

import java.text.DecimalFormat;
import java.text.ParseException;

/**
 * Parse a given time string into float.
 *
 * @author mfriedenhagen
 */
class TimeToFloat {
    private final String time;

    public TimeToFloat(String time) {
        this.time = time;
    }

    public float parse() {
        if (time == null) {
            return 0.0f;
        }
        String value = normalizeSeparators(time.trim());
        if (value.isEmpty()) {
            return 0.0f;
        }
        try {
            return Float.parseFloat(value);
        } catch (NumberFormatException e) {
            try {
                return new DecimalFormat().parse(value).floatValue();
            } catch (ParseException x) {
                // hmm, don't know what this format is.
            }
        }
        return 0.0f;
    }

    /**
     * Durations are written with a dot or with a comma as the decimal separator, depending on the
     * locale of whoever produced the report, and a comma is also used as the grouping separator. A
     * grouping separator always separates groups of exactly three digits, so a single comma that is
     * followed by one or two digits ("1,5") or by any number of digits after a leading zero ("0,123")
     * is a decimal comma. Every other comma is treated as a grouping separator and removed.
     */
    private static String normalizeSeparators(String value) {
        if (value.indexOf('.') >= 0) {
            return value.replace(",", "");
        }
        int comma = value.indexOf(',');
        if (comma < 0 || value.indexOf(',', comma + 1) >= 0) {
            return value.replace(",", "");
        }
        String integerPart = value.substring(0, comma);
        String fractionPart = value.substring(comma + 1);
        boolean fractionIsDigits = !fractionPart.isEmpty() && fractionPart.chars().allMatch(Character::isDigit);
        boolean integerIsZero = integerPart.equals("0") || integerPart.equals("+0") || integerPart.equals("-0");
        if (fractionIsDigits && (fractionPart.length() <= 2 || integerIsZero)) {
            return integerPart + "." + fractionPart;
        }
        return value.replace(",", "");
    }
}
