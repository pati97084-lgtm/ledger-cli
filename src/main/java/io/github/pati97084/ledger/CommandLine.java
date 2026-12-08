package io.github.pati97084.ledger;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Parsed command-line arguments: positional arguments plus {@code --name value}
 * (or {@code --name=value}) options.
 */
record CommandLine(List<String> positional, Map<String, String> options, boolean help) {

    private static final Set<String> KNOWN_OPTIONS = Set.of("rules", "month", "format", "delimiter");

    CommandLine {
        positional = List.copyOf(positional);
        options = Map.copyOf(options);
    }

    Optional<String> option(String name) {
        return Optional.ofNullable(options.get(name));
    }

    static CommandLine parse(String... args) {
        List<String> positional = new ArrayList<>();
        Map<String, String> options = new HashMap<>();
        boolean help = false;

        for (int i = 0; i < args.length; i++) {
            String arg = args[i];
            if (arg.equals("-h") || arg.equals("--help")) {
                help = true;
                continue;
            }
            if (!arg.startsWith("--")) {
                positional.add(arg);
                continue;
            }

            String name = arg.substring(2);
            String value;
            int equals = name.indexOf('=');
            if (equals >= 0) {
                value = name.substring(equals + 1);
                name = name.substring(0, equals);
            } else if (i + 1 < args.length && !args[i + 1].startsWith("--")) {
                value = args[++i];
            } else {
                throw new IllegalArgumentException("option --" + name + " requires a value");
            }

            if (!KNOWN_OPTIONS.contains(name)) {
                throw new IllegalArgumentException("unknown option --" + name);
            }
            if (options.put(name, value) != null) {
                throw new IllegalArgumentException("option --" + name + " given more than once");
            }
        }
        return new CommandLine(positional, options, help);
    }
}
