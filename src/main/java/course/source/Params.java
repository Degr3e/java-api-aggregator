package course.source;

import java.util.Arrays;
import java.util.Map;

class Params {
    static void checkNames(Map<String, String> params, String... allowed) {
        for (String name : params.keySet()) {
            if (!Arrays.asList(allowed).contains(name)) {
                throw new IllegalArgumentException("Unknown parameter: " + name);
            }
            if (params.get(name) == null) {
                throw new IllegalArgumentException("Empty parameter: " + name);
            }
        }
    }

    static void checkNumber(Map<String, String> params, String name, double min, double max) {
        if (!params.containsKey(name)) {
            return;
        }
        String message = name + " must be a number from " + min + " to " + max;
        double value;
        try {
            value = Double.parseDouble(params.get(name));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(message);
        }
        if (!(value >= min && value <= max)) {
            throw new IllegalArgumentException(message);
        }
    }
}
